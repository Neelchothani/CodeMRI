from pathlib import Path

IGNORED_DIRECTORIES: frozenset[str] = frozenset(
    {
        ".git",
        "node_modules",
        ".venv",
        "venv",
        "env",
        "__pycache__",
        ".pytest_cache",
        ".mypy_cache",
        ".ruff_cache",
        ".next",
        ".turbo",
        "dist",
        "build",
        "target",
        "out",
        "coverage",
        ".gradle",
        ".mvn",
        ".idea",
        ".vscode",
        "vendor",
        "bin",
        "obj",
        "site-packages",
    }
)

IGNORED_FILENAMES: frozenset[str] = frozenset(
    {
        "package-lock.json",
        "yarn.lock",
        "pnpm-lock.yaml",
        "poetry.lock",
        "Cargo.lock",
        "composer.lock",
    }
)

IGNORED_SUFFIXES: tuple[str, ...] = (
    ".min.js",
    ".min.css",
    ".bundle.js",
    ".map",
    ".pyc",
    ".pyo",
    ".class",
    ".jar",
    ".war",
    ".exe",
    ".dll",
    ".so",
    ".dylib",
    ".png",
    ".jpg",
    ".jpeg",
    ".gif",
    ".ico",
    ".woff",
    ".woff2",
    ".pdf",
    ".zip",
    ".tar",
    ".gz",
)

UNSUPPORTED_EXTENSION_MAP: dict[str, str] = {
    ".go": "Go",
    ".rs": "Rust",
    ".rb": "Ruby",
    ".php": "PHP",
    ".cs": "C#",
    ".kt": "Kotlin",
    ".kts": "Kotlin",
    ".swift": "Swift",
    ".c": "C",
    ".h": "C/C++ Header",
    ".cpp": "C++",
    ".cc": "C++",
    ".hpp": "C++ Header",
    ".scala": "Scala",
    ".r": "R",
    ".sql": "SQL",
    ".sh": "Shell",
    ".bash": "Shell",
    ".ps1": "PowerShell",
    ".html": "HTML",
    ".htm": "HTML",
    ".css": "CSS",
    ".scss": "SCSS",
    ".sass": "Sass",
    ".less": "Less",
    ".json": "JSON",
    ".yaml": "YAML",
    ".yml": "YAML",
    ".toml": "TOML",
    ".xml": "XML",
    ".md": "Markdown",
    ".rst": "reStructuredText",
    ".txt": "Text",
}


def should_ignore_file(path: Path) -> bool:
    name_lower = path.name.lower()
    if path.name in IGNORED_FILENAMES or name_lower in IGNORED_FILENAMES:
        return True
    return name_lower.endswith(IGNORED_SUFFIXES)


def classify_unsupported_language(path: Path) -> str:
    ext = path.suffix.lower()
    if ext in UNSUPPORTED_EXTENSION_MAP:
        return UNSUPPORTED_EXTENSION_MAP[ext]
    if path.name.lower() == "dockerfile":
        return "Dockerfile"
    if path.name.lower() == "makefile":
        return "Makefile"
    return f"Other ({ext})" if ext else "Other (no extension)"
