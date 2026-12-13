from typing import Optional

from tree_sitter import Language, Node
import tree_sitter_java

from app.modules.parsers.base import LanguageParserAdapter
from app.modules.parsers.models import (
    ExtractedCodeElement,
    ExtractedExport,
    ExtractedImport,
)


class JavaParserAdapter(LanguageParserAdapter):
    """Tree-sitter parser adapter for Java source files."""

    language_name = "Java"
    extensions = (".java",)

    def __init__(self) -> None:
        super().__init__(Language(tree_sitter_java.language()))

    def extract(
        self,
        *,
        root: Node,
        source: bytes,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
        exports: list[ExtractedExport],
    ) -> None:
        self._walk(
            node=root,
            source=source,
            parent_key=None,
            parent_qname="",
            elements=elements,
            imports=imports,
        )

    def _walk(
        self,
        *,
        node: Node,
        source: bytes,
        parent_key: Optional[str],
        parent_qname: str,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
    ) -> None:
        for child in node.children:
            node_type = child.type

            if node_type == "import_declaration":
                raw = self.node_text(source, child)
                line_no = child.start_point.row + 1
                is_static = "import static " in raw
                target = (
                    raw.replace("import static", "")
                    .replace("import", "")
                    .rstrip(";")
                    .strip()
                )
                if target:
                    imports.append(
                        ExtractedImport(
                            source_module=target,
                            imported_symbols="",
                            import_kind="STATIC_IMPORT" if is_static else "IMPORT",
                            raw_statement=raw,
                            line_number=line_no,
                        )
                    )
                continue

            if node_type in {
                "class_declaration",
                "interface_declaration",
                "enum_declaration",
                "record_declaration",
            }:
                el_type = (
                    "INTERFACE"
                    if node_type == "interface_declaration"
                    else "ENUM"
                    if node_type == "enum_declaration"
                    else "CLASS"
                )
                name_node = child.child_by_field_name("name")
                name = self.node_text(source, name_node) or "<anonymous>"
                qname = f"{parent_qname}.{name}" if parent_qname else name
                start_line = child.start_point.row + 1
                end_line = child.end_point.row + 1
                key = self.make_element_key(qname, el_type, start_line, len(elements))
                elements.append(
                    ExtractedCodeElement(
                        element_key=key,
                        parent_key=parent_key,
                        element_type=el_type,
                        name=name,
                        qualified_name=qname,
                        start_line=start_line,
                        end_line=end_line,
                    )
                )
                body = child.child_by_field_name("body")
                if body is not None:
                    self._walk(
                        node=body,
                        source=source,
                        parent_key=key,
                        parent_qname=qname,
                        elements=elements,
                        imports=imports,
                    )
                continue

            if node_type in {"method_declaration", "constructor_declaration"}:
                name_node = child.child_by_field_name("name")
                name = self.node_text(source, name_node) or "<constructor>"
                qname = f"{parent_qname}.{name}" if parent_qname else name
                start_line = child.start_point.row + 1
                end_line = child.end_point.row + 1
                key = self.make_element_key(qname, "METHOD", start_line, len(elements))
                elements.append(
                    ExtractedCodeElement(
                        element_key=key,
                        parent_key=parent_key,
                        element_type="METHOD",
                        name=name,
                        qualified_name=qname,
                        start_line=start_line,
                        end_line=end_line,
                    )
                )
                body = child.child_by_field_name("body")
                if body is not None:
                    self._walk(
                        node=body,
                        source=source,
                        parent_key=key,
                        parent_qname=qname,
                        elements=elements,
                        imports=imports,
                    )
                continue

            if child.children:
                self._walk(
                    node=child,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    elements=elements,
                    imports=imports,
                )
