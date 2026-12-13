from typing import Optional

from tree_sitter import Language, Node
import tree_sitter_javascript

from app.modules.parsers.base import LanguageParserAdapter
from app.modules.parsers.models import (
    ExtractedCall,
    ExtractedCodeElement,
    ExtractedExport,
    ExtractedImport,
)


class EcmaScriptParserBase(LanguageParserAdapter):
    """Shared Tree-sitter extraction logic for JavaScript, TypeScript, and TSX."""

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
            is_exported=False,
            elements=elements,
            imports=imports,
            exports=exports,
        )

    def _walk(
        self,
        *,
        node: Node,
        source: bytes,
        parent_key: Optional[str],
        parent_qname: str,
        in_class: bool,
        is_exported: bool,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
        exports: list[ExtractedExport],
    ) -> None:
        for child in node.children:
            node_type = child.type

            if node_type == "export_statement":
                self._extract_export_statement(
                    child,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    elements=elements,
                    imports=imports,
                    exports=exports,
                )
                continue

            if node_type in {
                "class_declaration",
                "abstract_class_declaration",
                "interface_declaration",
                "enum_declaration",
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
                        is_exported=is_exported,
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
                        is_exported=False,
                        elements=elements,
                        imports=imports,
                        exports=exports,
                    )
                continue

            if node_type in {"method_definition", "method_signature"}:
                name_node = child.child_by_field_name("name")
                name = self.node_text(source, name_node) or "<anonymous>"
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
                        in_class=False,
                        is_exported=False,
                        elements=elements,
                        imports=imports,
                        exports=exports,
                    )
                continue

            if node_type in {"function_declaration", "generator_function_declaration"}:
                name_node = child.child_by_field_name("name")
                name = self.node_text(source, name_node) or "<anonymous>"
                qname = f"{parent_qname}.{name}" if parent_qname else name
                start_line = child.start_point.row + 1
                end_line = child.end_point.row + 1
                key = self.make_element_key(qname, "FUNCTION", start_line, len(elements))
                elements.append(
                    ExtractedCodeElement(
                        element_key=key,
                        parent_key=parent_key,
                        element_type="FUNCTION",
                        name=name,
                        qualified_name=qname,
                        start_line=start_line,
                        end_line=end_line,
                        is_exported=is_exported,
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
                        is_exported=False,
                        elements=elements,
                        imports=imports,
                        exports=exports,
                    )
                continue

            if node_type in {"lexical_declaration", "variable_declaration"}:
                self._extract_variable_functions_and_requires(
                    child,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    is_exported=is_exported,
                    elements=elements,
                    imports=imports,
                    exports=exports,
                )
                continue

            if node_type == "import_statement":
                self._extract_import_statement(child, source, imports)
                continue

            if node_type == "call_expression":
                self._maybe_extract_require_call(child, source, imports)

            if child.children:
                self._walk(
                    node=child,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    in_class=in_class,
                    is_exported=False,
                    elements=elements,
                    imports=imports,
                    exports=exports,
                )

    def _extract_variable_functions_and_requires(
        self,
        decl_node: Node,
        *,
        source: bytes,
        parent_key: Optional[str],
        parent_qname: str,
        is_exported: bool,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
        exports: list[ExtractedExport],
    ) -> None:
        for child in decl_node.children:
            if child.type != "variable_declarator":
                continue
            name_node = child.child_by_field_name("name")
            value_node = child.child_by_field_name("value")
            if value_node is None:
                continue

            if value_node.type in {"arrow_function", "function_expression", "function"}:
                name = self.node_text(source, name_node) or "<anonymous>"
                qname = f"{parent_qname}.{name}" if parent_qname else name
                start_line = value_node.start_point.row + 1
                end_line = value_node.end_point.row + 1
                key = self.make_element_key(qname, "FUNCTION", start_line, len(elements))
                elements.append(
                    ExtractedCodeElement(
                        element_key=key,
                        parent_key=parent_key,
                        element_type="FUNCTION",
                        name=name,
                        qualified_name=qname,
                        start_line=start_line,
                        end_line=end_line,
                        is_exported=is_exported,
                    )
                )
                body = value_node.child_by_field_name("body")
                if body is not None:
                    self._walk(
                        node=body,
                        source=source,
                        parent_key=key,
                        parent_qname=qname,
                        in_class=False,
                        is_exported=False,
                        elements=elements,
                        imports=imports,
                        exports=exports,
                    )
            else:
                if value_node.type == "call_expression":
                    self._maybe_extract_require_call(value_node, source, imports)
                self._walk(
                    node=value_node,
                    source=source,
                    parent_key=parent_key,
                    parent_qname=parent_qname,
                    in_class=False,
                    is_exported=False,
                    elements=elements,
                    imports=imports,
                    exports=exports,
                )

    def _extract_import_statement(
        self, node: Node, source: bytes, imports: list[ExtractedImport]
    ) -> None:
        raw = self.node_text(source, node)
        line_no = node.start_point.row + 1
        source_node = node.child_by_field_name("source")
        module_name = self.node_text(source, source_node).strip("'\"")
        if not module_name:
            return

        symbols: list[str] = []
        for child in node.children:
            if child.type == "import_clause":
                symbols.append(self.node_text(source, child))

        imports.append(
            ExtractedImport(
                source_module=module_name,
                imported_symbols=", ".join(symbols),
                import_kind="IMPORT",
                raw_statement=raw,
                line_number=line_no,
            )
        )

    def _maybe_extract_require_call(
        self, node: Node, source: bytes, imports: list[ExtractedImport]
    ) -> None:
        func_node = node.child_by_field_name("function")
        if self.node_text(source, func_node) != "require":
            return
        args = node.child_by_field_name("arguments")
        if args is None:
            return
        for arg in args.children:
            if arg.type == "string":
                module_name = self.node_text(source, arg).strip("'\"")
                if module_name:
                    imports.append(
                        ExtractedImport(
                            source_module=module_name,
                            imported_symbols="",
                            import_kind="REQUIRE",
                            raw_statement=self.node_text(source, node),
                            line_number=node.start_point.row + 1,
                        )
                    )
                break

    def _extract_export_statement(
        self,
        node: Node,
        *,
        source: bytes,
        parent_key: Optional[str],
        parent_qname: str,
        elements: list[ExtractedCodeElement],
        imports: list[ExtractedImport],
        exports: list[ExtractedExport],
    ) -> None:
        line_no = node.start_point.row + 1
        source_node = node.child_by_field_name("source")
        source_module = (
            self.node_text(source, source_node).strip("'\"") if source_node else None
        )
        raw = self.node_text(source, node)
        is_default = "export default" in raw[:20]

        decl = node.child_by_field_name("declaration")
        if decl is not None:
            before_count = len(elements)
            self._walk(
                node=node,
                source=source,
                parent_key=parent_key,
                parent_qname=parent_qname,
                in_class=False,
                is_exported=True,
                elements=elements,
                imports=imports,
                exports=exports,
            )
            # Record export entries for newly discovered top-level exported elements
            for el in elements[before_count:]:
                if el.is_exported:
                    exports.append(
                        ExtractedExport(
                            export_name=el.name,
                            export_kind="DEFAULT" if is_default else "NAMED",
                            source_module=source_module,
                            line_number=el.start_line,
                        )
                    )
            return

        # Named export clause (`export { a, b } from './mod'`) or `export default expr`
        export_clause = next(
            (c for c in node.children if c.type == "export_clause"), None
        )
        if export_clause is not None:
            for spec in export_clause.children:
                if spec.type == "export_specifier":
                    alias = spec.child_by_field_name("alias")
                    name_n = spec.child_by_field_name("name")
                    export_name = self.node_text(source, alias or name_n)
                    if export_name:
                        exports.append(
                            ExtractedExport(
                                export_name=export_name,
                                export_kind="RE_EXPORT" if source_module else "NAMED",
                                source_module=source_module,
                                line_number=line_no,
                            )
                        )
        else:
            exports.append(
                ExtractedExport(
                    export_name="default" if is_default else "*",
                    export_kind="DEFAULT" if is_default else "RE_EXPORT",
                    source_module=source_module,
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
        calls: list[ExtractedCall] = []
        stack: list[Node] = [root]
        while stack:
            node = stack.pop()
            if node.type == "new_expression":
                ctor = node.child_by_field_name("constructor")
                if ctor is not None:
                    line_no = node.start_point.row + 1
                    caller_key, caller_qname = self.find_enclosing_caller(line_no, elements)
                    expr = self.node_text(source, ctor)
                    receiver, callee = self._split_member_expr(ctor, source)
                    if callee:
                        calls.append(
                            ExtractedCall(
                                caller_element_key=caller_key,
                                caller_qualified_name=caller_qname,
                                callee_expression=expr,
                                callee_name=callee,
                                receiver_name=receiver,
                                call_type="CONSTRUCTOR_CALL",
                                line_number=line_no,
                            )
                        )
            elif node.type == "call_expression":
                fn_node = node.child_by_field_name("function")
                if fn_node is not None:
                    line_no = node.start_point.row + 1
                    caller_key, caller_qname = self.find_enclosing_caller(line_no, elements)
                    expr = self.node_text(source, fn_node)
                    if fn_node.type == "member_expression":
                        receiver, callee = self._split_member_expr(fn_node, source)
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
                        if callee and callee != "require":
                            calls.append(
                                ExtractedCall(
                                    caller_element_key=caller_key,
                                    caller_qualified_name=caller_qname,
                                    callee_expression=expr,
                                    callee_name=callee,
                                    receiver_name=None,
                                    call_type="FUNCTION_CALL",
                                    line_number=line_no,
                                )
                            )
            stack.extend(reversed(node.children))
        return calls

    def _split_member_expr(
        self, node: Node, source: bytes
    ) -> tuple[Optional[str], str]:
        if node.type == "member_expression":
            obj = self.node_text(source, node.child_by_field_name("object")) or None
            prop = self.node_text(source, node.child_by_field_name("property"))
            return obj, prop
        return None, self.node_text(source, node)


class JavaScriptParserAdapter(EcmaScriptParserBase):
    """Tree-sitter parser adapter for JavaScript / JSX source files."""

    language_name = "JavaScript"
    extensions = (".js", ".mjs", ".cjs", ".jsx")

    def __init__(self) -> None:
        super().__init__(Language(tree_sitter_javascript.language()))
