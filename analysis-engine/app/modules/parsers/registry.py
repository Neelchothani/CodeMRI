from pathlib import Path
from typing import Optional

from app.modules.parsers.base import LanguageParserAdapter
from app.modules.parsers.java_parser import JavaParserAdapter
from app.modules.parsers.javascript_parser import JavaScriptParserAdapter
from app.modules.parsers.python_parser import PythonParserAdapter
from app.modules.parsers.typescript_parser import (
    TsxParserAdapter,
    TypeScriptParserAdapter,
)


class ParserRegistry:
    """Extensible registry mapping source file extensions to Tree-sitter adapters."""

    def __init__(self) -> None:
        adapters: list[LanguageParserAdapter] = [
            PythonParserAdapter(),
            JavaScriptParserAdapter(),
            TypeScriptParserAdapter(),
            TsxParserAdapter(),
            JavaParserAdapter(),
        ]
        self._extension_map: dict[str, LanguageParserAdapter] = {}
        self._supported_languages: set[str] = set()

        for adapter in adapters:
            self._supported_languages.add(adapter.language_name)
            for ext in adapter.extensions:
                self._extension_map[ext.lower()] = adapter

    def get_parser_for_file(self, path: Path) -> Optional[LanguageParserAdapter]:
        return self._extension_map.get(path.suffix.lower())

    @property
    def supported_languages(self) -> list[str]:
        return sorted(self._supported_languages)
