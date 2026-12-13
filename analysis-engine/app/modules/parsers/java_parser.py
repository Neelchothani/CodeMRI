from typing import Optional

from tree_sitter import Language, Node
import tree_sitter_java

from app.modules.parsers.base import LanguageParserAdapter
from app.modules.parsers.models import (
    ExtractedCall,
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

    def extract_package_name(self, *, root: Node, source: bytes) -> Optional[str]:
        for child in root.children:
            if child.type == "package_declaration":
                for sub in child.children:
                    if sub.type in {"scoped_identifier", "identifier"}:
                        pkg = self.node_text(source, sub)
                        return pkg or None
        return None

    def extract_calls(
        self,
        *,
        root: Node,
        source: bytes,
        elements: list[ExtractedCodeElement],
    ) -> list[ExtractedCall]:
        calls: list[ExtractedCall] = []
        stack: list[Node] = [root]
        while stack:
            node = stack.pop()
            if node.type == "method_invocation":
                name_node = node.child_by_field_name("name")
                obj_node = node.child_by_field_name("object")
                callee = self.node_text(source, name_node)
                if callee:
                    line_no = node.start_point.row + 1
                    caller_key, caller_qname = self.find_enclosing_caller(line_no, elements)
                    receiver = self.node_text(source, obj_node) or None
                    expr = f"{receiver}.{callee}" if receiver else callee
                    calls.append(
                        ExtractedCall(
                            caller_element_key=caller_key,
                            caller_qualified_name=caller_qname,
                            callee_expression=expr,
                            callee_name=callee,
                            receiver_name=receiver,
                            call_type="METHOD_CALL" if receiver else "FUNCTION_CALL",
                            line_number=line_no,
                        )
                    )
            elif node.type == "object_creation_expression":
                type_node = node.child_by_field_name("type")
                if type_node is not None:
                    raw_type = self.node_text(source, type_node)
                    base_type = raw_type.split("<", 1)[0].strip()
                    callee = base_type.split(".")[-1].strip()
                    receiver = (
                        base_type.rsplit(".", 1)[0].strip() if "." in base_type else None
                    )
                    if callee:
                        line_no = node.start_point.row + 1
                        caller_key, caller_qname = self.find_enclosing_caller(line_no, elements)
                        calls.append(
                            ExtractedCall(
                                caller_element_key=caller_key,
                                caller_qualified_name=caller_qname,
                                callee_expression=f"new {base_type}",
                                callee_name=callee,
                                receiver_name=receiver,
                                call_type="CONSTRUCTOR_CALL",
                                line_number=line_no,
                            )
                        )
            stack.extend(reversed(node.children))
        return calls
