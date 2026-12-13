from abc import ABC, abstractmethod
from typing import Iterable, Optional

from tree_sitter import Language, Node, Parser

from app.modules.parsers.models import (
    ExtractedCall,
    ExtractedCodeElement,
    ExtractedExport,
    ExtractedImport,
    ParsedFileResult,
)

COMMENT_NODE_TYPES: frozenset[str] = frozenset(
    {"comment", "line_comment", "block_comment"}
)


class LanguageParserAdapter(ABC):
    """Base adapter encapsulating Tree-sitter parsing and shared metric helpers."""

    language_name: str
    extensions: tuple[str, ...]

    def __init__(self, language: Language) -> None:
        self._language = language
        self._parser = Parser(language)

    def parse_file(self, relative_path: str, source_bytes: bytes) -> ParsedFileResult:
        tree = self._parser.parse(source_bytes)
        root = tree.root_node

        elements: list[ExtractedCodeElement] = []
        imports: list[ExtractedImport] = []
        exports: list[ExtractedExport] = []

        self.extract(
            root=root,
            source=source_bytes,
            elements=elements,
            imports=imports,
            exports=exports,
        )
        package_name = self.extract_package_name(root=root, source=source_bytes)
        calls = self.extract_calls(root=root, source=source_bytes, elements=elements)

        line_count, code_lines, comment_lines = self.compute_line_metrics(
            source_bytes, root
        )

        class_count = sum(
            1 for el in elements if el.element_type in {"CLASS", "INTERFACE", "ENUM"}
        )
        function_count = sum(
            1 for el in elements if el.element_type in {"FUNCTION", "METHOD"}
        )

        has_syntax_errors = bool(root.has_error)
        error_msg = (
            "Tree-sitter detected syntax errors in this file; partial AST extracted."
            if has_syntax_errors
            else None
        )

        return ParsedFileResult(
            file_path=relative_path,
            language=self.language_name,
            line_count=line_count,
            code_lines=code_lines,
            comment_lines=comment_lines,
            function_count=function_count,
            class_count=class_count,
            import_count=len(imports),
            export_count=len(exports),
            has_syntax_errors=has_syntax_errors,
            parse_error_message=error_msg,
            package_name=package_name,
            elements=elements,
            imports=imports,
            exports=exports,
            calls=calls,
        )

    def extract_package_name(self, *, root: Node, source: bytes) -> Optional[str]:
        return None

    def extract_calls(
        self,
        *,
        root: Node,
        source: bytes,
        elements: list[ExtractedCodeElement],
    ) -> list[ExtractedCall]:
        return []

    @staticmethod
    def find_enclosing_caller(
        line_number: int,
        elements: list[ExtractedCodeElement],
    ) -> tuple[Optional[str], str]:
        """Return (element_key, qualified_name) of the narrowest enclosing function/method."""
        best: Optional[ExtractedCodeElement] = None
        best_span = 10**9
        for el in elements:
            if el.element_type not in {"FUNCTION", "METHOD"}:
                continue
            if el.start_line <= line_number <= el.end_line:
                span = el.end_line - el.start_line
                if span < best_span:
                    best = el
                    best_span = span
        if best is not None:
            return best.element_key, best.qualified_name
        return None, "<module>"

    @abstractmethod
    def extract(
        self,
        *,
        root: Node,
        source: bytes,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
        exports: list[ExtractedExport],
    ) -> None:
        """Extract language-specific code elements, imports, and exports from root AST."""

    @staticmethod
    def node_text(source: bytes, node: Node | None) -> str:
        if node is None:
            return ""
        return source[node.start_byte : node.end_byte].decode("utf-8", errors="replace").strip()

    @staticmethod
    def make_element_key(
        qualified_name: str, element_type: str, start_line: int, index: int
    ) -> str:
        return f"{element_type}:{qualified_name}@{start_line}#{index}"

    @classmethod
    def compute_line_metrics(cls, source_bytes: bytes, root: Node) -> tuple[int, int, int]:
        """Return (total_lines, code_lines, comment_lines)."""
        text = source_bytes.decode("utf-8", errors="replace")
        if not text:
            return 0, 0, 0

        lines = text.splitlines()
        line_count = len(lines)
        comment_lines, full_comment_lines = cls._collect_comment_lines(root, lines)

        code_lines = 0
        for idx, line in enumerate(lines, start=1):
            if not line.strip():
                continue
            if idx not in full_comment_lines:
                code_lines += 1

        return line_count, code_lines, len(comment_lines)

    @classmethod
    def _collect_comment_lines(
        cls, root: Node, lines: list[str]
    ) -> tuple[set[int], set[int]]:
        all_comment_lines: set[int] = set()
        full_comment_lines: set[int] = set()
        stack: list[Node] = [root]
        while stack:
            node = stack.pop()
            if node.type in COMMENT_NODE_TYPES:
                start_row = node.start_point.row
                start_col = node.start_point.column
                end_row = node.end_point.row
                for row in range(start_row, end_row + 1):
                    line_no = row + 1
                    all_comment_lines.add(line_no)
                    if row == start_row:
                        prefix = lines[row][:start_col] if row < len(lines) else ""
                        if not prefix.strip():
                            full_comment_lines.add(line_no)
                    else:
                        full_comment_lines.add(line_no)
            else:
                stack.extend(node.children)
        return all_comment_lines, full_comment_lines

    @staticmethod
    def iter_children_of_type(node: Node, types: Iterable[str]) -> list[Node]:
        type_set = set(types)
        return [child for child in node.children if child.type in type_set]
