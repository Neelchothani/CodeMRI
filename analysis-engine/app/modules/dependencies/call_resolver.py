from collections import defaultdict
from dataclasses import dataclass
from typing import Optional

from app.modules.dependencies.models import (
    FunctionCallEdge,
    ResolvedDependencyEdge,
    UnresolvedCallRecord,
)
from app.modules.parsers.models import (
    ExtractedCall,
    ExtractedCodeElement,
    ParsedFileResult,
)

BUILTIN_IDENTIFIERS: frozenset[str] = frozenset(
    {
        "len",
        "print",
        "range",
        "enumerate",
        "zip",
        "isinstance",
        "issubclass",
        "super",
        "str",
        "int",
        "float",
        "bool",
        "list",
        "dict",
        "set",
        "tuple",
        "sorted",
        "min",
        "max",
        "sum",
        "any",
        "all",
        "map",
        "filter",
        "getattr",
        "setattr",
        "hasattr",
        "type",
        "repr",
        "open",
        "ValueError",
        "TypeError",
        "RuntimeError",
        "KeyError",
        "AttributeError",
        "Exception",
        "parseInt",
        "parseFloat",
        "Number",
        "String",
        "Boolean",
        "Array",
        "Object",
        "Promise",
        "Map",
        "Set",
        "Error",
        "TypeError",
        "console",
        "Math",
        "JSON",
        "System",
    }
)


@dataclass
class _ImportedSymbolBinding:
    target_file: Optional[str]
    target_identifier: str
    is_internal: bool
    original_symbol: str


def _parse_imported_bindings(
    edges: list[ResolvedDependencyEdge],
) -> tuple[dict[str, list[_ImportedSymbolBinding]], dict[str, list[_ImportedSymbolBinding]]]:
    """
    Build per-file symbol bindings from resolved dependency edges.

    Returns (by_alias_or_symbol, by_module_alias).
    """
    symbol_bindings: dict[str, list[_ImportedSymbolBinding]] = defaultdict(list)
    module_bindings: dict[str, list[_ImportedSymbolBinding]] = defaultdict(list)

    for edge in edges:
        is_internal = edge.resolution_status == "INTERNAL"
        if edge.resolution_status == "UNRESOLVED":
            continue

        symbols_str = edge.imported_symbol.strip()
        if symbols_str:
            # Handle JS `{ a, b as c }`, `* as ns`, `DefaultExport` or Python `a, b as c`
            cleaned = symbols_str.replace("{", "").replace("}", "")
            for part in cleaned.split(","):
                token = part.strip()
                if not token or token == "*":
                    continue
                if token.startswith("* as "):
                    alias = token[5:].strip()
                    module_bindings[alias].append(
                        _ImportedSymbolBinding(
                            target_file=edge.target_file,
                            target_identifier=edge.target_identifier,
                            is_internal=is_internal,
                            original_symbol="*",
                        )
                    )
                    continue
                if " as " in token:
                    orig, alias = [p.strip() for p in token.split(" as ", 1)]
                else:
                    orig = token
                    alias = token
                symbol_bindings[alias].append(
                    _ImportedSymbolBinding(
                        target_file=edge.target_file,
                        target_identifier=edge.target_identifier,
                        is_internal=is_internal,
                        original_symbol=orig,
                    )
                )
        else:
            # `import os`, `import com.google.gson.Gson`, `const path = require('path')`
            mod_name = edge.target_identifier
            if edge.language == "Java":
                short_name = edge.raw_statement.replace("import static", "").replace("import", "").rstrip(";").strip().split(".")[-1]
                if short_name and short_name != "*":
                    symbol_bindings[short_name].append(
                        _ImportedSymbolBinding(
                            target_file=edge.target_file,
                            target_identifier=edge.target_identifier,
                            is_internal=is_internal,
                            original_symbol=short_name,
                        )
                    )
            else:
                base_mod = mod_name.split("/")[-1].split(".")[0]
                if base_mod:
                    module_bindings[base_mod].append(
                        _ImportedSymbolBinding(
                            target_file=edge.target_file,
                            target_identifier=edge.target_identifier,
                            is_internal=is_internal,
                            original_symbol=base_mod,
                        )
                    )

    return symbol_bindings, module_bindings


def resolve_function_calls(
    files: list[ParsedFileResult],
    dependency_edges: list[ResolvedDependencyEdge],
) -> tuple[list[FunctionCallEdge], list[UnresolvedCallRecord]]:
    """
    Resolve function, method, and constructor calls using same-file AST symbols
    and resolved cross-file import evidence.
    """
    files_by_path: dict[str, ParsedFileResult] = {f.file_path: f for f in files}
    edges_by_source: dict[str, list[ResolvedDependencyEdge]] = defaultdict(list)
    for edge in dependency_edges:
        edges_by_source[edge.source_file].append(edge)

    # Index elements per file by name and by parent class
    elements_by_file_name: dict[str, dict[str, list[ExtractedCodeElement]]] = {}
    methods_by_file_class: dict[str, dict[str, dict[str, list[ExtractedCodeElement]]]] = {}
    enclosing_class_by_el_key: dict[str, dict[str, str]] = {}

    for parsed in files:
        by_name: dict[str, list[ExtractedCodeElement]] = defaultdict(list)
        by_key: dict[str, ExtractedCodeElement] = {
            el.element_key: el for el in parsed.elements
        }
        class_methods: dict[str, dict[str, list[ExtractedCodeElement]]] = defaultdict(
            lambda: defaultdict(list)
        )
        caller_to_class: dict[str, str] = {}

        for el in parsed.elements:
            by_name[el.name].append(el)
            if el.element_type == "METHOD" and el.parent_key:
                parent = by_key.get(el.parent_key)
                if parent and parent.element_type in {"CLASS", "INTERFACE", "ENUM"}:
                    class_methods[parent.name][el.name].append(el)
                    caller_to_class[el.element_key] = parent.name

        elements_by_file_name[parsed.file_path] = by_name
        methods_by_file_class[parsed.file_path] = class_methods
        enclosing_class_by_el_key[parsed.file_path] = caller_to_class

    call_edges_acc: dict[tuple[str, str, str, str, str], FunctionCallEdge] = {}
    unresolved_calls: list[UnresolvedCallRecord] = []
    seen_unresolved_keys: set[tuple[str, str, str, str]] = set()

    for parsed in files:
        src_path = parsed.file_path
        symbol_bindings, module_bindings = _parse_imported_bindings(
            edges_by_source.get(src_path, [])
        )
        local_by_name = elements_by_file_name.get(src_path, {})
        local_class_methods = methods_by_file_class.get(src_path, {})
        caller_class_map = enclosing_class_by_el_key.get(src_path, {})

        for call in parsed.calls:
            res = _resolve_single_call(
                src_path=src_path,
                call=call,
                local_by_name=local_by_name,
                local_class_methods=local_class_methods,
                caller_class_map=caller_class_map,
                symbol_bindings=symbol_bindings,
                module_bindings=module_bindings,
                elements_by_file_name=elements_by_file_name,
                files_by_path=files_by_path,
            )

            callee_file, callee_fn, status, confidence, evidence = res

            if status == "UNRESOLVED":
                unres_key = (src_path, call.caller_qualified_name, call.callee_expression, call.call_type)
                if unres_key not in seen_unresolved_keys:
                    seen_unresolved_keys.add(unres_key)
                    unresolved_calls.append(
                        UnresolvedCallRecord(
                            caller_file=src_path,
                            caller_function=call.caller_qualified_name,
                            callee_expression=call.callee_expression,
                            call_type=call.call_type,
                            reason=evidence,
                            line_number=call.line_number,
                        )
                    )
                continue

            dedup_key = (
                src_path,
                call.caller_qualified_name,
                callee_fn,
                call.call_type,
                status,
            )
            existing = call_edges_acc.get(dedup_key)
            if existing is not None:
                call_edges_acc[dedup_key] = FunctionCallEdge(
                    caller_file=existing.caller_file,
                    caller_function=existing.caller_function,
                    callee_file=existing.callee_file,
                    callee_function=existing.callee_function,
                    call_type=existing.call_type,
                    resolution_status=existing.resolution_status,
                    confidence=existing.confidence,
                    evidence=existing.evidence,
                    line_number=existing.line_number,
                    call_count=existing.call_count + 1,
                )
            else:
                call_edges_acc[dedup_key] = FunctionCallEdge(
                    caller_file=src_path,
                    caller_function=call.caller_qualified_name,
                    callee_file=callee_file,
                    callee_function=callee_fn,
                    call_type=call.call_type,
                    resolution_status=status,  # type: ignore[arg-type]
                    confidence=confidence,
                    evidence=evidence,
                    line_number=call.line_number,
                    call_count=1,
                )

    return list(call_edges_acc.values()), unresolved_calls


def _resolve_single_call(
    *,
    src_path: str,
    call: ExtractedCall,
    local_by_name: dict[str, list[ExtractedCodeElement]],
    local_class_methods: dict[str, dict[str, list[ExtractedCodeElement]]],
    caller_class_map: dict[str, str],
    symbol_bindings: dict[str, list[_ImportedSymbolBinding]],
    module_bindings: dict[str, list[_ImportedSymbolBinding]],
    elements_by_file_name: dict[str, dict[str, list[ExtractedCodeElement]]],
    files_by_path: dict[str, ParsedFileResult],
) -> tuple[Optional[str], str, str, float, str]:
    callee = call.callee_name
    receiver = call.receiver_name

    # 1. `self.method()` or `this.method()` in enclosing class
    if receiver in {"self", "this"}:
        enclosing_class = (
            caller_class_map.get(call.caller_element_key)
            if call.caller_element_key
            else None
        )
        if enclosing_class:
            matches = local_class_methods.get(enclosing_class, {}).get(callee, [])
            if len(matches) == 1:
                return (
                    src_path,
                    matches[0].qualified_name,
                    "RESOLVED_SAME_FILE",
                    0.95,
                    f"Resolved {receiver}.{callee}() on enclosing class {enclosing_class}",
                )
        return (
            None,
            call.callee_expression,
            "UNRESOLVED",
            0.0,
            f"Method '{callee}' not found directly on enclosing class (may be inherited or dynamic)",
        )

    # 2. Bare function / constructor call (`helper()`, `new MyClass()`)
    if receiver is None:
        # Check same-file definitions first
        local_candidates = local_by_name.get(callee, [])
        if call.call_type == "CONSTRUCTOR_CALL":
            class_candidates = [
                el for el in local_candidates if el.element_type in {"CLASS", "INTERFACE", "ENUM"}
            ]
            if len(class_candidates) == 1:
                return (
                    src_path,
                    class_candidates[0].qualified_name,
                    "RESOLVED_SAME_FILE",
                    0.95,
                    f"Resolved local constructor {callee}()",
                )
        else:
            fn_candidates = [
                el for el in local_candidates if el.element_type in {"FUNCTION", "METHOD"}
            ]
            if len(fn_candidates) == 1:
                return (
                    src_path,
                    fn_candidates[0].qualified_name,
                    "RESOLVED_SAME_FILE",
                    0.95,
                    f"Resolved local function {callee}()",
                )
            if len(fn_candidates) > 1:
                return (
                    None,
                    call.callee_expression,
                    "UNRESOLVED",
                    0.0,
                    f"Ambiguous same-file function name '{callee}' ({len(fn_candidates)} candidates)",
                )

        # Check explicit cross-file symbol imports (`from ./mod import fn` / Java `import pkg.Cls`)
        bindings = symbol_bindings.get(callee, [])
        if len(bindings) == 1:
            b = bindings[0]
            if b.is_internal and b.target_file:
                target_els = elements_by_file_name.get(b.target_file, {}).get(
                    b.original_symbol, []
                )
                if len(target_els) == 1:
                    return (
                        b.target_file,
                        target_els[0].qualified_name,
                        "RESOLVED_CROSS_FILE",
                        0.90,
                        f"Imported symbol '{b.original_symbol}' from {b.target_file}",
                    )
                if len(target_els) > 1:
                    return (
                        None,
                        call.callee_expression,
                        "UNRESOLVED",
                        0.0,
                        f"Ambiguous symbol '{b.original_symbol}' in {b.target_file}",
                    )
                return (
                    b.target_file,
                    b.original_symbol,
                    "RESOLVED_CROSS_FILE",
                    0.75,
                    f"Imported symbol '{b.original_symbol}' from {b.target_file}",
                )
            if not b.is_internal:
                return (
                    None,
                    f"{b.target_identifier}.{b.original_symbol}",
                    "EXTERNAL",
                    0.90,
                    f"External imported symbol from '{b.target_identifier}'",
                )
        elif len(bindings) > 1:
            return (
                None,
                call.callee_expression,
                "UNRESOLVED",
                0.0,
                f"Ambiguous imported symbol '{callee}' across multiple imports",
            )

        if callee in BUILTIN_IDENTIFIERS:
            return None, callee, "EXTERNAL", 0.90, f"Language built-in '{callee}'"

        return (
            None,
            call.callee_expression,
            "UNRESOLVED",
            0.0,
            f"No static local or imported declaration found for '{callee}'",
        )

    # 3. Qualified call (`receiver.method()`)
    root_receiver = receiver.split(".", 1)[0].split("(", 1)[0].strip()
    if root_receiver in BUILTIN_IDENTIFIERS:
        return (
            None,
            call.callee_expression,
            "EXTERNAL",
            0.90,
            f"Call on built-in object '{root_receiver}'",
        )

    # Check imported module namespace (`import utils; utils.helper()`)
    mod_binds = module_bindings.get(root_receiver, [])
    if len(mod_binds) == 1:
        b = mod_binds[0]
        if b.is_internal and b.target_file:
            target_els = elements_by_file_name.get(b.target_file, {}).get(callee, [])
            if len(target_els) == 1:
                return (
                    b.target_file,
                    target_els[0].qualified_name,
                    "RESOLVED_CROSS_FILE",
                    0.88,
                    f"Qualified call via imported module '{root_receiver}' -> {b.target_file}",
                )
        elif not b.is_internal:
            return (
                None,
                f"{b.target_identifier}.{callee}",
                "EXTERNAL",
                0.88,
                f"Call on external imported module '{b.target_identifier}'",
            )

    # Check imported class/static receiver (`import pkg.Helper; Helper.compute()`)
    sym_binds = symbol_bindings.get(root_receiver, [])
    if len(sym_binds) == 1:
        b = sym_binds[0]
        if b.is_internal and b.target_file:
            target_file_parsed = files_by_path.get(b.target_file)
            if target_file_parsed is not None:
                # Look for method inside the imported class
                class_matches = [
                    el
                    for el in target_file_parsed.elements
                    if el.name == callee and el.qualified_name.startswith(f"{b.original_symbol}.")
                ]
                if len(class_matches) == 1:
                    return (
                        b.target_file,
                        class_matches[0].qualified_name,
                        "RESOLVED_CROSS_FILE",
                        0.88,
                        f"Method call on imported class '{b.original_symbol}' in {b.target_file}",
                    )
                # Also handle `from . import submodule` where receiver is the module itself
                module_fn_matches = elements_by_file_name.get(b.target_file, {}).get(callee, [])
                if len(module_fn_matches) == 1:
                    return (
                        b.target_file,
                        module_fn_matches[0].qualified_name,
                        "RESOLVED_CROSS_FILE",
                        0.88,
                        f"Qualified call via imported submodule '{root_receiver}' -> {b.target_file}",
                    )
        elif not b.is_internal:
            return (
                None,
                f"{b.target_identifier}.{callee}",
                "EXTERNAL",
                0.88,
                f"Method call on external class '{b.target_identifier}'",
            )

    return (
        None,
        call.callee_expression,
        "UNRESOLVED",
        0.0,
        f"Dynamic or unresolvable receiver '{receiver}' for call '{callee}()'",
    )
