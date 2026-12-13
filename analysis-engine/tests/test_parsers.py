from pathlib import Path

from app.config import Settings
from app.modules.parsers import parse_workspace


def test_parsers_extract_python_js_ts_and_java_structures(tmp_path: Path) -> None:
    # Python file with class, method, nested function, imports, and comments
    (tmp_path / "service.py").write_text(
        """# Service module
import os
from typing import List, Optional

class Analyzer:
    def run(self, items: List[str]) -> int:  # inline comment
        def helper(x: str) -> int:
            return len(x)
        return sum(helper(i) for i in items)

async def top_level() -> None:
    return None
""",
        encoding="utf-8",
    )

    # TypeScript file with interface, class, method, arrow function, imports, and exports
    (tmp_path / "client.ts").write_text(
        """import { fetchJson } from "./http";

export interface RepoSummary {
  id: string;
}

export class ApiClient {
  async load(): Promise<RepoSummary> {
    return fetchJson("/summary");
  }
}

export const formatName = (owner: string, name: string): string => {
  return `${owner}/${name}`;
};
""",
        encoding="utf-8",
    )

    # JavaScript file with CommonJS require and function
    (tmp_path / "legacy.js").write_text(
        """const path = require("path");

function resolveSafe(p) {
  return path.normalize(p);
}

module.exports = { resolveSafe };
""",
        encoding="utf-8",
    )

    # Java file with imports, class, constructor, and method
    (tmp_path / "AppController.java").write_text(
        """package com.codemri.demo;

import java.util.List;
import static java.util.Collections.emptyList;

public class AppController {
    public AppController() {}

    public List<String> listItems() {
        return emptyList();
    }
}
""",
        encoding="utf-8",
    )

    # Ignored directory and unsupported language files
    (tmp_path / "node_modules" / "pkg").mkdir(parents=True)
    (tmp_path / "node_modules" / "pkg" / "index.js").write_text("function skipMe() {}", encoding="utf-8")
    (tmp_path / "README.md").write_text("# CodeMRI\n", encoding="utf-8")
    (tmp_path / "main.go").write_text("package main\nfunc main() {}\n", encoding="utf-8")

    output = parse_workspace(tmp_path)

    assert output.summary.supported_files_parsed == 4
    assert output.summary.unsupported_files_count == 2
    assert output.summary.language_distribution == {
        "Java": 1,
        "JavaScript": 1,
        "Python": 1,
        "TypeScript": 1,
    }
    assert output.summary.unsupported_languages == {"Go": 1, "Markdown": 1}

    by_path = {f.file_path: f for f in output.files}

    py = by_path["service.py"]
    assert py.class_count == 1
    assert py.function_count == 3  # run, helper, top_level
    assert py.import_count == 2
    assert py.comment_lines == 2
    py_elements = {e.qualified_name: e for e in py.elements}
    assert py_elements["Analyzer"].element_type == "CLASS"
    assert py_elements["Analyzer.run"].parent_key == py_elements["Analyzer"].element_key
    assert py_elements["Analyzer.run.helper"].parent_key == py_elements["Analyzer.run"].element_key
    assert py_elements["top_level"].element_type == "FUNCTION"

    ts = by_path["client.ts"]
    assert ts.import_count == 1
    assert ts.export_count == 3
    ts_elements = {e.qualified_name: e for e in ts.elements}
    assert ts_elements["RepoSummary"].element_type == "INTERFACE"
    assert ts_elements["ApiClient.load"].parent_key == ts_elements["ApiClient"].element_key
    assert ts_elements["formatName"].element_type == "FUNCTION"

    js = by_path["legacy.js"]
    assert js.imports[0].import_kind == "REQUIRE"
    assert js.imports[0].source_module == "path"

    java = by_path["AppController.java"]
    assert java.import_count == 2
    assert any(i.import_kind == "STATIC_IMPORT" for i in java.imports)
    java_elements = {e.qualified_name: e for e in java.elements}
    assert java_elements["AppController.listItems"].parent_key == java_elements["AppController"].element_key


def test_parsers_handle_syntax_errors_and_file_size_limit(tmp_path: Path) -> None:
    (tmp_path / "broken.py").write_text("def valid():\n    return 1\n\ndef broken(:\n    pass\n", encoding="utf-8")
    (tmp_path / "huge.py").write_text("x = 1\n" * 5000, encoding="utf-8")

    settings = Settings(max_parse_file_bytes=200)
    output = parse_workspace(tmp_path, settings=settings)

    assert output.summary.supported_files_parsed == 1
    assert output.summary.skipped_files_count == 1
    assert output.summary.syntax_error_files_count == 1
    broken = output.files[0]
    assert broken.file_path == "broken.py"
    assert broken.has_syntax_errors is True
    assert any(el.name == "valid" for el in broken.elements)
