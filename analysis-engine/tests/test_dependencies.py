from pathlib import Path

from app.modules.dependencies import DependencyAnalysisModule
from app.modules.parsers import parse_workspace


def test_python_relative_and_package_imports_plus_calls_and_cycles(tmp_path: Path) -> None:
    pkg = tmp_path / "src" / "mypkg"
    sub = pkg / "sub"
    sub.mkdir(parents=True)

    (pkg / "__init__.py").write_text("", encoding="utf-8")
    (sub / "__init__.py").write_text("", encoding="utf-8")

    # Duplicate import on purpose to verify edge deduplication
    (pkg / "app.py").write_text(
        """import os
from . import helpers
from . import helpers
from mypkg.sub.worker import run_task
from mypkg.missing_mod import ghost

def main():
    helpers.format_msg("hi")
    run_task()
""",
        encoding="utf-8",
    )

    # Circular dependency: helpers <-> cycle_b
    (pkg / "helpers.py").write_text(
        """from .cycle_b import ping

def format_msg(msg: str) -> str:
    return ping() + msg
""",
        encoding="utf-8",
    )

    (pkg / "cycle_b.py").write_text(
        """from mypkg.helpers import format_msg

def ping() -> str:
    return "ok"

def pong() -> str:
    return format_msg("x")
""",
        encoding="utf-8",
    )

    (sub / "worker.py").write_text(
        """from ..helpers import format_msg

def local_helper() -> str:
    return "local"

def run_task() -> str:
    return format_msg(local_helper())
""",
        encoding="utf-8",
    )

    parsing = parse_workspace(tmp_path)
    dep_out = DependencyAnalysisModule().analyze(parsing.files)

    edges = dep_out.dependency_edges
    internal = {(e.source_file, e.target_file) for e in edges if e.resolution_status == "INTERNAL"}
    external = {(e.source_file, e.target_identifier) for e in edges if e.resolution_status == "EXTERNAL"}
    unresolved = {(u.source_file, u.source_module) for u in dep_out.unresolved_dependencies}

    assert ("src/mypkg/app.py", "src/mypkg/helpers.py") in internal
    assert ("src/mypkg/app.py", "src/mypkg/sub/worker.py") in internal
    assert ("src/mypkg/sub/worker.py", "src/mypkg/helpers.py") in internal
    assert ("src/mypkg/helpers.py", "src/mypkg/cycle_b.py") in internal
    assert ("src/mypkg/cycle_b.py", "src/mypkg/helpers.py") in internal

    # Duplicate `from . import helpers` must produce only 1 internal edge
    helper_edges = [
        e
        for e in edges
        if e.source_file == "src/mypkg/app.py" and e.target_file == "src/mypkg/helpers.py"
    ]
    assert len(helper_edges) == 1

    # Stdlib `os` must be EXTERNAL, missing internal `mypkg.missing_mod` must be UNRESOLVED
    assert ("src/mypkg/app.py", "os") in external
    assert ("src/mypkg/app.py", "mypkg.missing_mod") in unresolved

    # Function calls: same-file + cross-file
    call_tuples = {
        (c.caller_file, c.caller_function, c.callee_file, c.callee_function, c.resolution_status)
        for c in dep_out.function_calls
    }
    assert (
        "src/mypkg/sub/worker.py",
        "run_task",
        "src/mypkg/sub/worker.py",
        "local_helper",
        "RESOLVED_SAME_FILE",
    ) in call_tuples
    assert (
        "src/mypkg/app.py",
        "main",
        "src/mypkg/sub/worker.py",
        "run_task",
        "RESOLVED_CROSS_FILE",
    ) in call_tuples
    assert (
        "src/mypkg/app.py",
        "main",
        "src/mypkg/helpers.py",
        "format_msg",
        "RESOLVED_CROSS_FILE",
    ) in call_tuples

    # Circular dependency detection (Tarjan SCC)
    assert dep_out.summary.circular_dependency_count == 1
    assert ["src/mypkg/cycle_b.py", "src/mypkg/helpers.py"] in dep_out.graph.circular_dependency_groups

    metrics = {m.file_path: m for m in dep_out.file_metrics}
    assert metrics["src/mypkg/helpers.py"].is_circular is True
    assert metrics["src/mypkg/helpers.py"].fan_in == 3  # app.py, worker.py, cycle_b.py
    assert metrics["src/mypkg/sub/worker.py"].is_circular is False
    assert metrics["src/mypkg/app.py"].dependency_depth >= 1
    assert metrics["src/mypkg/app.py"].structural_centrality > 0


def test_js_ts_and_java_import_resolution_and_ambiguous_calls(tmp_path: Path) -> None:
    # JS + TS files (index resolution, relative .js->.ts ESM remap, external, unresolved)
    (tmp_path / "src" / "utils").mkdir(parents=True)
    (tmp_path / "src" / "utils" / "index.ts").write_text(
        """export function greet(name: string): string {
  return `hi ${name}`;
}
""",
        encoding="utf-8",
    )
    (tmp_path / "src" / "main.ts").write_text(
        """import express from "express";
import { greet } from "./utils";
import { nope } from "./does-not-exist";

export function start(): string {
  return greet("world");
}
""",
        encoding="utf-8",
    )
    (tmp_path / "src" / "legacy.js").write_text(
        """const mod = require("./utils/index.js");

function dup() { return 1; }
function dup() { return 2; }

function run() {
  return dup();
}
""",
        encoding="utf-8",
    )

    # Java files (package + static import + stdlib external + unresolved internal)
    java_root = tmp_path / "java" / "com" / "acme"
    (java_root / "service").mkdir(parents=True)
    (java_root / "model").mkdir(parents=True)
    (java_root / "model" / "User.java").write_text(
        """package com.acme.model;
public class User {
    public String id() { return "1"; }
}
""",
        encoding="utf-8",
    )
    (java_root / "service" / "UserService.java").write_text(
        """package com.acme.service;
import java.util.List;
import com.acme.model.User;
import com.acme.model.MissingModel;

public class UserService {
    public User create() {
        return new User();
    }
}
""",
        encoding="utf-8",
    )

    parsing = parse_workspace(tmp_path)
    dep_out = DependencyAnalysisModule().analyze(parsing.files)

    internal = {(e.source_file, e.target_file) for e in dep_out.dependency_edges if e.resolution_status == "INTERNAL"}
    external = {(e.source_file, e.target_identifier) for e in dep_out.dependency_edges if e.resolution_status == "EXTERNAL"}
    unresolved = {(u.source_file, u.source_module) for u in dep_out.unresolved_dependencies}

    assert ("src/main.ts", "src/utils/index.ts") in internal
    assert ("src/legacy.js", "src/utils/index.ts") in internal
    assert ("java/com/acme/service/UserService.java", "java/com/acme/model/User.java") in internal

    assert ("src/main.ts", "express") in external
    assert ("java/com/acme/service/UserService.java", "java.util.List") in external

    assert ("src/main.ts", "./does-not-exist") in unresolved
    assert ("java/com/acme/service/UserService.java", "com.acme.model.MissingModel") in unresolved

    # Cross-file TS call `greet` and Java constructor `new User()`
    cross_calls = {
        (c.caller_file, c.callee_file, c.callee_function, c.call_type)
        for c in dep_out.function_calls
        if c.resolution_status == "RESOLVED_CROSS_FILE"
    }
    assert ("src/main.ts", "src/utils/index.ts", "greet", "FUNCTION_CALL") in cross_calls
    assert (
        "java/com/acme/service/UserService.java",
        "java/com/acme/model/User.java",
        "User",
        "CONSTRUCTOR_CALL",
    ) in cross_calls

    # Ambiguous duplicate `dup()` in legacy.js must NOT be falsely resolved
    unresolved_call_reasons = [
        uc.reason for uc in dep_out.unresolved_calls if uc.caller_file == "src/legacy.js"
    ]
    assert any("Ambiguous same-file function name 'dup'" in r for r in unresolved_call_reasons)
