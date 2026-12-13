const GITHUB_REPO_REGEX =
  /^https:\/\/github\.com\/([A-Za-z0-9_.-]+)\/([A-Za-z0-9_.-]+?)(?:\.git)?\/?$/;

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
      error: "Expected a valid GitHub repository URL (e.g. https://github.com/owner/repository).",
    };
  }

  const owner = match[1];
  const name = match[2];
  return {
    valid: true,
    parsed: {
      canonicalUrl: `https://github.com/${owner}/${name}`,
      owner,
      name,
    },
  };
}

export function formatTimestamp(isoString: string): string {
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
