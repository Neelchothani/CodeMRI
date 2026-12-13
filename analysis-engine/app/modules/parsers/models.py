from dataclasses import dataclass, field
from typing import Literal, Optional


ElementType = Literal["CLASS", "INTERFACE", "ENUM", "FUNCTION", "METHOD"]
ImportKind = Literal["IMPORT", "FROM_IMPORT", "STATIC_IMPORT", "REQUIRE"]
CallType = Literal["FUNCTION_CALL", "METHOD_CALL", "CONSTRUCTOR_CALL"]


@dataclass(frozen=True)
class ExtractedCodeElement:
    element_key: str
    parent_key: Optional[str]
    element_type: ElementType
    name: str
    qualified_name: str
    start_line: int
    end_line: int
    is_exported: bool = False


@dataclass(frozen=True)
class ExtractedImport:
    source_module: str
    imported_symbols: str
    import_kind: ImportKind
    raw_statement: str
    line_number: int


@dataclass(frozen=True)
class ExtractedExport:
    export_name: str
    export_kind: str
    source_module: Optional[str]
    line_number: int


@dataclass(frozen=True)
class ExtractedCall:
    caller_element_key: Optional[str]
    caller_qualified_name: str
    callee_expression: str
    callee_name: str
    receiver_name: Optional[str]
    call_type: CallType
    line_number: int


@dataclass(frozen=True)
class ParsedFileResult:
    file_path: str
    language: str
    line_count: int
    code_lines: int
    comment_lines: int
    function_count: int
    class_count: int
    import_count: int
    export_count: int
    has_syntax_errors: bool
    parse_error_message: Optional[str] = None
    package_name: Optional[str] = None
    elements: list[ExtractedCodeElement] = field(default_factory=list)
    imports: list[ExtractedImport] = field(default_factory=list)
    exports: list[ExtractedExport] = field(default_factory=list)
    calls: list[ExtractedCall] = field(default_factory=list)


@dataclass(frozen=True)
class ParsingSummary:
    total_files_scanned: int
    supported_files_parsed: int
    unsupported_files_count: int
    skipped_files_count: int
    syntax_error_files_count: int
    total_lines_of_code: int
    total_comment_lines: int
    total_classes: int
    total_functions: int
    total_imports: int
    total_exports: int
    language_distribution: dict[str, int]
    unsupported_languages: dict[str, int]


@dataclass(frozen=True)
class ParsingOutput:
    summary: ParsingSummary
    files: list[ParsedFileResult]
