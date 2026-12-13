from pathlib import PurePosixPath
import posixpath
import sys
from typing import Optional

from app.modules.dependencies.models import (
    ResolvedDependencyEdge,
    UnresolvedDependencyRecord,
)
from app.modules.parsers.models import ExtractedImport, ParsedFileResult

JS_TS_EXTENSIONS: tuple[str, ...] = (
    ".ts",
    ".tsx",
    ".js",
    ".jsx",
    ".mjs",
    ".cjs",
    ".mts",
    ".cts",
)
JS_TS_SOURCE_REMAP: dict[str, tuple[str, ...]] = {
    ".js": (".ts", ".tsx", ".js", ".jsx"),
    ".mjs": (".mts", ".ts", ".mjs"),
    ".cjs": (".cts", ".ts", ".cjs"),
    ".jsx": (".tsx", ".jsx"),
}
PYTHON_STDLIB: frozenset[str] = getattr(sys, "stdlib_module_names", frozenset())
JAVA_EXTERNAL_PREFIXES: tuple[str, ...] = (
    "java.",
    "javax.",
    "jakarta.",
    "sun.",
    "com.sun.",
    "org.w3c.",
    "org.xml.",
    "org.ietf.",
)


class _RepositoryImportIndex:
    """Pre-indexed lookup structures across all parsed files in the repository."""

    def __init__(self, files: list[ParsedFileResult]) -> None:
        self.all_paths: set[str] = {f.file_path for f in files}
        self.python_modules: dict[str, str] = {}
        self.python_top_packages: set[str] = set()
        self.java_classes: dict[str, str] = {}
        self.java_packages: dict[str, list[str]] = {}
        self.java_root_prefixes: set[str] = set()

        for parsed in files:
            path = parsed.file_path
            if parsed.language == "Python":
                self._index_python_file(path)
            elif parsed.language == "Java":
                self._index_java_file(parsed)

    def _index_python_file(self, rel_path: str) -> None:
        p = PurePosixPath(rel_path)
        parts = list(p.parts)
        candidates: list[list[str]] = [parts]
        # Support src/ package layout (e.g., src/flask/app.py -> flask.app)
        if len(parts) > 1 and parts[0] in {"src", "lib", "app"}:
            candidates.append(parts[1:])

        for segs in candidates:
            if not segs:
                continue
            mod_segs = list(segs)
            if mod_segs[-1] == "__init__.py":
                mod_segs = mod_segs[:-1]
            elif mod_segs[-1].endswith(".py"):
                mod_segs[-1] = mod_segs[-1][:-3]
            if not mod_segs:
                continue
            dotted = ".".join(mod_segs)
            self.python_modules.setdefault(dotted, rel_path)
            self.python_top_packages.add(mod_segs[0])

    def _index_java_file(self, parsed: ParsedFileResult) -> None:
        pkg = parsed.package_name
        if not pkg:
            return
        self.java_packages.setdefault(pkg, []).append(parsed.file_path)
        pkg_parts = pkg.split(".")
        if len(pkg_parts) >= 2:
            self.java_root_prefixes.add(".".join(pkg_parts[:2]) + ".")
        else:
            self.java_root_prefixes.add(pkg + ".")

        stem = PurePosixPath(parsed.file_path).stem
        self.java_classes.setdefault(f"{pkg}.{stem}", parsed.file_path)
        for el in parsed.elements:
            if el.element_type in {"CLASS", "INTERFACE", "ENUM"} and "." not in el.qualified_name:
                self.java_classes.setdefault(f"{pkg}.{el.name}", parsed.file_path)


def _resolve_python_import(
    source_file: str,
    imp: ExtractedImport,
    index: _RepositoryImportIndex,
) -> tuple[Optional[str], str, str, float, str]:
    """Return (target_file, target_identifier, status, confidence, evidence)."""
    raw_mod = imp.source_module.strip()
    if raw_mod == "__future__":
        return None, "__future__", "EXTERNAL", 0.95, "Python __future__ directive"

    # Relative import (leading dots, e.g. '.', '..', '.utils', '..core.helpers')
    if raw_mod.startswith("."):
        dots = len(raw_mod) - len(raw_mod.lstrip("."))
        remainder = raw_mod[dots:].strip(".")
        source_dir = PurePosixPath(source_file).parent
        dir_parts = list(source_dir.parts)
        up_steps = dots - 1
        if up_steps > len(dir_parts):
            return (
                None,
                raw_mod,
                "UNRESOLVED",
                0.0,
                f"Relative import '{raw_mod}' escapes repository root",
            )
        base_parts = dir_parts[: len(dir_parts) - up_steps] if up_steps > 0 else dir_parts

        def _match_rel(parts: list[str]) -> Optional[str]:
            if not parts:
                return None
            mod_file = "/".join(parts) + ".py"
            if mod_file in index.all_paths:
                return mod_file
            pkg_init = "/".join(parts) + "/__init__.py"
            if pkg_init in index.all_paths:
                return pkg_init
            return None

        if remainder:
            target_parts = base_parts + remainder.split(".")
            matched = _match_rel(target_parts)
            if matched:
                return (
                    matched,
                    matched,
                    "INTERNAL",
                    0.96,
                    f"Resolved relative Python import '{raw_mod}' to {matched}",
                )
        else:
            # `from . import helper` -> check sibling helper.py or helper/__init__.py first
            symbols = [
                s.split(" as ")[0].strip()
                for s in imp.imported_symbols.split(",")
                if s.strip()
            ]
            for sym in symbols:
                if sym == "*":
                    continue
                matched = _match_rel(base_parts + [sym])
                if matched:
                    return (
                        matched,
                        matched,
                        "INTERNAL",
                        0.92,
                        f"Resolved relative Python symbol '{raw_mod} {sym}' to {matched}",
                    )
            pkg_init = "/".join(base_parts) + "/__init__.py" if base_parts else "__init__.py"
            if pkg_init in index.all_paths and pkg_init != source_file:
                return (
                    pkg_init,
                    pkg_init,
                    "INTERNAL",
                    0.88,
                    f"Resolved relative package import '{raw_mod}' to {pkg_init}",
                )

        return (
            None,
            raw_mod,
            "UNRESOLVED",
            0.0,
            f"Relative Python module '{raw_mod}' not found in workspace",
        )

    # Absolute Python import
    if raw_mod in index.python_modules:
        target = index.python_modules[raw_mod]
        return (
            target,
            target,
            "INTERNAL",
            0.95,
            f"Matched internal Python module '{raw_mod}' -> {target}",
        )

    # Try `from pkg.mod import submod` where submod is actually a submodule file
    if imp.imported_symbols:
        for sym in imp.imported_symbols.split(","):
            sym_name = sym.split(" as ")[0].strip()
            if not sym_name or sym_name == "*":
                continue
            candidate = f"{raw_mod}.{sym_name}"
            if candidate in index.python_modules:
                target = index.python_modules[candidate]
                return (
                    target,
                    target,
                    "INTERNAL",
                    0.90,
                    f"Matched internal Python submodule '{candidate}' -> {target}",
                )

    top_pkg = raw_mod.split(".", 1)[0]
    if top_pkg in PYTHON_STDLIB:
        return (
            None,
            raw_mod,
            "EXTERNAL",
            0.95,
            f"Python standard library module '{top_pkg}'",
        )

    if top_pkg in index.python_top_packages:
        return (
            None,
            raw_mod,
            "UNRESOLVED",
            0.0,
            f"Module '{raw_mod}' shares internal root package '{top_pkg}' but target file was not found",
        )

    return (
        None,
        raw_mod,
        "EXTERNAL",
        0.90,
        f"External third-party Python package '{top_pkg}'",
    )


def _resolve_js_ts_import(
    source_file: str,
    imp: ExtractedImport,
    index: _RepositoryImportIndex,
) -> tuple[Optional[str], str, str, float, str]:
    specifier = imp.source_module.strip()
    if specifier.startswith("node:"):
        return None, specifier, "EXTERNAL", 0.98, f"Node.js built-in module '{specifier}'"

    if specifier.startswith("./") or specifier.startswith("../"):
        source_dir = posixpath.dirname(source_file)
        joined = posixpath.normpath(posixpath.join(source_dir, specifier))
        if joined == ".." or joined.startswith("../"):
            return (
                None,
                specifier,
                "UNRESOLVED",
                0.0,
                f"Relative import '{specifier}' escapes repository root",
            )

        candidates: list[str] = [joined]
        ext = PurePosixPath(joined).suffix.lower()
        if ext in JS_TS_SOURCE_REMAP:
            stem = joined[: -len(ext)]
            for mapped_ext in JS_TS_SOURCE_REMAP[ext]:
                candidates.append(stem + mapped_ext)
        elif not ext:
            for e in JS_TS_EXTENSIONS:
                candidates.append(joined + e)
            for e in JS_TS_EXTENSIONS:
                candidates.append(f"{joined}/index{e}")

        for cand in candidates:
            if cand in index.all_paths:
                return (
                    cand,
                    cand,
                    "INTERNAL",
                    0.98,
                    f"Resolved relative JS/TS specifier '{specifier}' -> {cand}",
                )

        return (
            None,
            specifier,
            "UNRESOLVED",
            0.0,
            f"Relative JS/TS import target '{specifier}' not found in workspace",
        )

    # Non-relative package specifier (e.g. 'express', '@scope/pkg', 'fs')
    return (
        None,
        specifier,
        "EXTERNAL",
        0.95,
        f"External npm / runtime package specifier '{specifier}'",
    )


def _resolve_java_import(
    imp: ExtractedImport,
    index: _RepositoryImportIndex,
) -> tuple[Optional[str], str, str, float, str]:
    target_spec = imp.source_module.strip()
    if not target_spec:
        return None, "", "UNRESOLVED", 0.0, "Empty Java import statement"

    if target_spec.startswith(JAVA_EXTERNAL_PREFIXES):
        return None, target_spec, "EXTERNAL", 0.98, f"Standard Java library '{target_spec}'"

    # Exact class match
    if target_spec in index.java_classes:
        target = index.java_classes[target_spec]
        return (
            target,
            target,
            "INTERNAL",
            0.98,
            f"Matched Java class '{target_spec}' -> {target}",
        )

    # Static member import (e.g. import static com.pkg.Helper.methodName;)
    if imp.import_kind == "STATIC_IMPORT" and "." in target_spec:
        enclosing = target_spec.rsplit(".", 1)[0]
        if enclosing in index.java_classes:
            target = index.java_classes[enclosing]
            return (
                target,
                target,
                "INTERNAL",
                0.93,
                f"Matched Java static import '{target_spec}' -> {target}",
            )

    # Wildcard package import (e.g. import com.pkg.*;)
    if target_spec.endswith(".*"):
        pkg = target_spec[:-2]
        pkg_files = index.java_packages.get(pkg, [])
        if pkg_files:
            # Deterministically link first package representative or emit package note
            rep = sorted(pkg_files)[0]
            return (
                rep,
                rep,
                "INTERNAL",
                0.75,
                f"Matched internal Java wildcard package '{pkg}.*' ({len(pkg_files)} files in package)",
            )

    if any(target_spec.startswith(prefix) for prefix in index.java_root_prefixes):
        return (
            None,
            target_spec,
            "UNRESOLVED",
            0.0,
            f"Import '{target_spec}' matches repository package prefix but target source file was not found",
        )

    return (
        None,
        target_spec,
        "EXTERNAL",
        0.90,
        f"External Java dependency '{target_spec}'",
    )


def resolve_repository_dependencies(
    files: list[ParsedFileResult],
) -> tuple[list[ResolvedDependencyEdge], list[UnresolvedDependencyRecord]]:
    """
    Resolve extracted AST imports across Python, JavaScript, TypeScript, and Java.

    Returns deduplicated (dependency_edges, unresolved_dependencies).
    """
    index = _RepositoryImportIndex(files)
    edges: list[ResolvedDependencyEdge] = []
    unresolved: list[UnresolvedDependencyRecord] = []
    seen_edge_keys: set[tuple[str, str, str, str, str]] = set()

    for parsed in files:
        for imp in parsed.imports:
            if parsed.language == "Python":
                target_file, target_id, status, confidence, evidence = _resolve_python_import(
                    parsed.file_path, imp, index
                )
            elif parsed.language in {"JavaScript", "TypeScript"}:
                target_file, target_id, status, confidence, evidence = _resolve_js_ts_import(
                    parsed.file_path, imp, index
                )
            elif parsed.language == "Java":
                target_file, target_id, status, confidence, evidence = _resolve_java_import(
                    imp, index
                )
            else:
                target_file, target_id, status, confidence, evidence = (
                    None,
                    imp.source_module,
                    "UNRESOLVED",
                    0.0,
                    f"Unsupported language '{parsed.language}' for import resolution",
                )

            dedup_key = (
                parsed.file_path,
                target_id,
                imp.imported_symbols.strip(),
                imp.import_kind,
                status,
            )
            if dedup_key in seen_edge_keys:
                continue
            seen_edge_keys.add(dedup_key)

            edges.append(
                ResolvedDependencyEdge(
                    source_file=parsed.file_path,
                    target_file=target_file,
                    target_identifier=target_id,
                    imported_symbol=imp.imported_symbols.strip(),
                    raw_statement=imp.raw_statement,
                    language=parsed.language,
                    dependency_type=imp.import_kind,
                    resolution_status=status,  # type: ignore[arg-type]
                    confidence=confidence,
                    evidence=evidence,
                    line_number=imp.line_number,
                )
            )

            if status == "UNRESOLVED":
                unresolved.append(
                    UnresolvedDependencyRecord(
                        source_file=parsed.file_path,
                        source_module=imp.source_module,
                        imported_symbol=imp.imported_symbols.strip(),
                        raw_statement=imp.raw_statement,
                        language=parsed.language,
                        dependency_type=imp.import_kind,
                        reason=evidence,
                        line_number=imp.line_number,
                    )
                )

    return edges, unresolved
