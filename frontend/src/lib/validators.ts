const GITHUB_REPO_REGEX =
  /^https:\/\/github\.com\/([A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?)\/([A-Za-z0-9._-]+?)(?:\.git)?\/?$/;

export interface ParsedGitHubRepository {
  canonicalUrl: string;
  owner: string;
  name: string;
}

export function validateGitHubUrl(rawUrl: string): {
  valid: boolean;
  error?: string;
  parsed?: ParsedGitHubRepository;
} {
  const trimmed = rawUrl.trim();
  if (!trimmed) {
    return { valid: false, error: "Please enter a GitHub repository URL." };
  }

  const match = trimmed.match(GITHUB_REPO_REGEX);
  if (!match) {
    return {
      valid: false,
      error:
        "Expected a valid public GitHub repository URL (e.g. https://github.com/owner/repository).",
    };
  }

  const owner = match[1];
  const name = match[2];
  if (name === "." || name === ".." || name.includes("..")) {
    return {
      valid: false,
      error: "Repository URL contains invalid path segments.",
    };
  }

  return {
    valid: true,
    parsed: {
      canonicalUrl: `https://github.com/${owner}/${name}`,
      owner,
      name,
    },
  };
}

export function formatTimestamp(isoString: string | null | undefined): string {
  if (!isoString) {
    return "—";
  }
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return isoString;
  }
  return new Intl.DateTimeFormat("en-US", {
    month: "short",
    day: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}

export function formatCount(value: number | null | undefined): string {
  if (value === null || value === undefined) {
    return "—";
  }
  return new Intl.NumberFormat("en-US").format(value);
}

export function formatSizeKb(sizeKb: number | null | undefined): string {
  if (sizeKb === null || sizeKb === undefined) {
    return "—";
  }
  if (sizeKb < 1024) {
    return `${sizeKb} KB`;
  }
  return `${(sizeKb / 1024).toFixed(1)} MB`;
}
