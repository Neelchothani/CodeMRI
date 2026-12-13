from collections import Counter
import logging
import os
from pathlib import Path
import time
from typing import Optional

from app.config import Settings, get_settings
from app.modules.parsers.filters import (
    IGNORED_DIRECTORIES,
    classify_unsupported_language,
    should_ignore_file,
)
from app.modules.parsers.models import (
    ParsedFileResult,
    ParsingOutput,
    ParsingSummary,
)
from app.modules.parsers.registry import ParserRegistry

logger = logging.getLogger(__name__)


def parse_workspace(
    workspace_path: Path,
    *,
    settings: Optional[Settings] = None,
    registry: Optional[ParserRegistry] = None,
) -> ParsingOutput:
    """
    Walk a controlled workspace directory and parse supported source files via Tree-sitter.

    - Skips ignored dependency/build directories (node_modules, .git, venv, target, etc.)
    - Enforces file size, file count, and total time limits
    - Records syntax errors without aborting repository parsing
    - Tracks unsupported file languages separately
    """
    cfg = settings or get_settings()
    parser_registry = registry or ParserRegistry()

    root_resolved = workspace_path.resolve()
    if not root_resolved.is_dir():
        raise FileNotFoundError("Controlled workspace directory does not exist.")

    started = time.monotonic()
    total_scanned = 0
    skipped_files = 0
    syntax_error_files = 0

    language_counts: Counter[str] = Counter()
    unsupported_counts: Counter[str] = Counter()
    parsed_files: list[ParsedFileResult] = []

    for current_root, dirs, files in os.walk(root_resolved, followlinks=False):
        # Prune ignored directories in-place so os.walk never enters them
        dirs[:] = sorted(
            d for d in dirs if d not in IGNORED_DIRECTORIES and not d.startswith(".git")
        )

        for filename in sorted(files):
            if (time.monotonic() - started) > cfg.parse_timeout_seconds:
                logger.warning("Parsing reached timeout limit (%ss); stopping scan.", cfg.parse_timeout_seconds)
                skipped_files += 1
                break

            file_path = Path(current_root) / filename
            if file_path.is_symlink():
                skipped_files += 1
                continue

            try:
                resolved_file = file_path.resolve()
            except OSError:
                skipped_files += 1
                continue

            if not resolved_file.is_relative_to(root_resolved):
                skipped_files += 1
                continue

            if should_ignore_file(resolved_file):
                skipped_files += 1
                continue

            total_scanned += 1
            adapter = parser_registry.get_parser_for_file(resolved_file)
            if adapter is None:
                unsupported_lang = classify_unsupported_language(resolved_file)
                unsupported_counts[unsupported_lang] += 1
                continue

            if len(parsed_files) >= cfg.max_parsed_files:
                skipped_files += 1
                continue

            try:
                file_size = resolved_file.stat().st_size
            except OSError:
                skipped_files += 1
                continue

            if file_size > cfg.max_parse_file_bytes:
                skipped_files += 1
                continue

            rel_path = resolved_file.relative_to(root_resolved).as_posix()
            try:
                source_bytes = resolved_file.read_bytes()
                parsed = adapter.parse_file(rel_path, source_bytes)
                parsed_files.append(parsed)
                language_counts[parsed.language] += 1
                if parsed.has_syntax_errors:
                    syntax_error_files += 1
            except Exception as exc:
                logger.warning("Failed parsing %s: %s", rel_path, exc)
                syntax_error_files += 1
                parsed_files.append(
                    ParsedFileResult(
                        file_path=rel_path,
                        language=adapter.language_name,
                        line_count=0,
                        code_lines=0,
                        comment_lines=0,
                        function_count=0,
                        class_count=0,
                        import_count=0,
                        export_count=0,
                        has_syntax_errors=True,
                        parse_error_message=f"Parser exception: {exc}",
                    )
                )
                language_counts[adapter.language_name] += 1

        if (time.monotonic() - started) > cfg.parse_timeout_seconds:
            break

    summary = ParsingSummary(
        total_files_scanned=total_scanned,
        supported_files_parsed=len(parsed_files),
        unsupported_files_count=sum(unsupported_counts.values()),
        skipped_files_count=skipped_files,
        syntax_error_files_count=syntax_error_files,
        total_lines_of_code=sum(f.code_lines for f in parsed_files),
        total_comment_lines=sum(f.comment_lines for f in parsed_files),
        total_classes=sum(f.class_count for f in parsed_files),
        total_functions=sum(f.function_count for f in parsed_files),
        total_imports=sum(f.import_count for f in parsed_files),
        total_exports=sum(f.export_count for f in parsed_files),
        language_distribution=dict(language_counts.most_common()),
        unsupported_languages=dict(unsupported_counts.most_common()),
    )

    return ParsingOutput(summary=summary, files=parsed_files)
