from typing import Optional

from tree_sitter import Language, Node
import tree_sitter_python

from app.modules.parsers.base import LanguageParserAdapter
from app.modules.parsers.models import (
    ExtractedCall,
    ExtractedCodeElement,
    ExtractedExport,
    ExtractedImport,
)


class PythonParserAdapter(LanguageParserAdapter):
    """Tree-sitter parser adapter for Python source files."""

    language_name = "Python"
    extensions = (".py",)

    def __init__(self) -> None:
        super().__init__(Language(tree_sitter_python.language()))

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
            in_class=False,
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
        in_class: bool,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
    ) -> None:
        for child in node.children:
            node_type = child.type

            if node_type == "decorated_definition":
                self._walk(
                    node=child,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    in_class=in_class,
                    elements=elements,
                    imports=imports,
                )
                continue

            if node_type == "class_definition":
                name_node = child.child_by_field_name("name")
                name = self.node_text(source, name_node) or "<anonymous>"
                qname = f"{parent_qname}.{name}" if parent_qname else name
                start_line = child.start_point.row + 1
                end_line = child.end_point.row + 1
                key = self.make_element_key(qname, "CLASS", start_line, len(elements))
                elements.append(
                    ExtractedCodeElement(
                        element_key=key,
                        parent_key=parent_key,
                        element_type="CLASS",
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
                        in_class=True,
                        elements=elements,
                        imports=imports,
                    )
                continue

            if node_type == "function_definition":
                name_node = child.child_by_field_name("name")
                name = self.node_text(source, name_node) or "<anonymous>"
                qname = f"{parent_qname}.{name}" if parent_qname else name
                start_line = child.start_point.row + 1
                end_line = child.end_point.row + 1
                el_type = "METHOD" if in_class else "FUNCTION"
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
                        in_class=False,
                        elements=elements,
                        imports=imports,
                    )
                continue

            if node_type == "import_statement":
                self._extract_import_statement(child, source, imports)
                continue

            if node_type in {"import_from_statement", "future_import_statement"}:
                self._extract_import_from_statement(child, source, imports)
                continue

            if child.children:
                self._walk(
                    node=child,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    in_class=in_class,
                    elements=elements,
                    imports=imports,
                )

    def _extract_import_statement(
        self, node: Node, source: bytes, imports: list[ExtractedImport]
    ) -> None:
        raw = self.node_text(source, node)
        line_no = node.start_point.row + 1
        names = [
            self.node_text(source, c)
            for c in node.children
            if c.type in {"dotted_name", "aliased_import"}
        ]
        for target in names:
            module_name = target.split(" as ")[0].strip()
            if module_name:
                imports.append(
                    ExtractedImport(
                        source_module=module_name,
                        imported_symbols="",
                        import_kind="IMPORT",
                        raw_statement=raw,
                        line_number=line_no,
                    )
                )

    def _extract_import_from_statement(
        self, node: Node, source: bytes, imports: list[ExtractedImport]
    ) -> None:
        raw = self.node_text(source, node)
        line_no = node.start_point.row + 1
        module_node = node.child_by_field_name("module_name")
        module_name = self.node_text(source, module_node)
        if not module_name:
            # Handle `from . import foo` where module_name is a relative_import child
            for child in node.children:
                if child.type in {"relative_import", "dotted_name"}:
                    module_name = self.node_text(source, child)
                    break

        imported: list[str] = []
        seen_import_kw = False
        for child in node.children:
            if child.type == "import":
                seen_import_kw = True
                continue
            if seen_import_kw and child.type in {
                "dotted_name",
                "aliased_import",
                "wildcard_import",
            }:
                imported.append(self.node_text(source, child))

        imports.append(
            ExtractedImport(
                source_module=module_name or "__future__",
                imported_symbols=", ".join(imported),
                import_kind="FROM_IMPORT",
                raw_statement=raw,
                line_number=line_no,
            )
        )

    def extract_calls(
        self,
        *,
        root: Node,
        source: bytes,
        elements: list[ExtractedCodeElement],
    ) -> list[ExtractedCall]:
        class_names = {
            el.name for el in elements if el.element_type == "CLASS"
        }
        calls: list[ExtractedCall] = []
        stack: list[Node] = [root]
        while stack:
            node = stack.pop()
            if node.type == "call":
                fn_node = node.child_by_field_name("function")
                if fn_node is not None:
                    line_no = node.start_point.row + 1
                    caller_key, caller_qname = self.find_enclosing_caller(line_no, elements)
                    expr = self.node_text(source, fn_node)
                    if fn_node.type == "attribute":
                        obj_node = fn_node.child_by_field_name("object")
                        attr_node = fn_node.child_by_field_name("attribute")
                        receiver = self.node_text(source, obj_node) or None
                        callee = self.node_text(source, attr_node)
                        if callee:
                            calls.append(
                                ExtractedCall(
                                    caller_element_key=caller_key,
                                    caller_qualified_name=caller_qname,
                                    callee_expression=expr,
                                    callee_name=callee,
                                    receiver_name=receiver,
                                    call_type="METHOD_CALL",
                                    line_number=line_no,
                                )
                            )
                    elif fn_node.type == "identifier":
                        callee = self.node_text(source, fn_node)
                        if callee:
                            call_type = (
                                "CONSTRUCTOR_CALL" if callee in class_names else "FUNCTION_CALL"
                            )
                            calls.append(
                                ExtractedCall(
                                    caller_element_key=caller_key,
                                    caller_qualified_name=caller_qname,
                                    callee_expression=expr,
                                    callee_name=callee,
                                    receiver_name=None,
                                    call_type=call_type,
                                    line_number=line_no,
                                )
                            )
            stack.extend(reversed(node.children))
        return calls
