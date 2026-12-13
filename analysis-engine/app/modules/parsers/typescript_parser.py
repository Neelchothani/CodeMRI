from tree_sitter import Language
import tree_sitter_typescript

from app.modules.parsers.javascript_parser import EcmaScriptParserBase


class TypeScriptParserAdapter(EcmaScriptParserBase):
    """Tree-sitter parser adapter for TypeScript (.ts) files."""

    language_name = "TypeScript"
    extensions = (".ts",)

    def __init__(self) -> None:
        super().__init__(Language(tree_sitter_typescript.language_typescript()))


class TsxParserAdapter(EcmaScriptParserBase):
    """Tree-sitter parser adapter for TypeScript JSX (.tsx) files."""

    language_name = "TypeScript"
    extensions = (".tsx",)

    def __init__(self) -> None:
        super().__init__(Language(tree_sitter_typescript.language_tsx()))
