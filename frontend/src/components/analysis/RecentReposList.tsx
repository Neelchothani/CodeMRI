import React from "react";
import Link from "next/link";
import { ExternalLink, FolderGit2 } from "lucide-react";
import { RepositoryStatusResponse } from "@/lib/types";
import { formatTimestamp } from "@/lib/validators";
import { RepoStatusBadge } from "./RepoStatusBadge";
import { EmptyState } from "@/components/ui/EmptyState";

interface RecentReposListProps {
  repositories: RepositoryStatusResponse[];
  loading?: boolean;
}

export function RecentReposList({
  repositories,
  loading = false,
}: RecentReposListProps) {
  if (loading) {
    return (
      <div className="space-y-2.5">
        {[1, 2, 3].map((item) => (
          <div
            key={item}
            className="h-16 animate-pulse rounded-lg border border-[#1e2636] bg-[#121822]/60"
          />
        ))}
      </div>
    );
  }

  if (repositories.length === 0) {
    return (
      <EmptyState
        icon={FolderGit2}
        title="No repositories registered yet"
        description="Submit a GitHub repository URL above to register it in PostgreSQL and dispatch a Phase 0 validation request to the FastAPI Analysis Engine."
      />
    );
  }

  return (
    <div className="divide-y divide-[#1e2636] rounded-lg border border-[#1e2636] bg-[#0a0e14]">
      {repositories.map((repo) => (
        <div
          key={repo.id}
          className="flex flex-col justify-between gap-3 px-4 py-3.5 transition-colors hover:bg-[#101622] sm:flex-row sm:items-center"
        >
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <Link
                href={`/analysis?id=${repo.id}`}
                className="truncate text-sm font-medium text-[#eef2f8] hover:text-cyan-300"
              >
                {repo.owner}/{repo.name}
              </Link>
              <a
                href={repo.repositoryUrl}
                target="_blank"
                rel="noreferrer"
                className="text-[#667389] hover:text-[#9aa7bd]"
                aria-label={`Open ${repo.owner}/${repo.name} on GitHub`}
              >
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </div>
            <p className="mt-1 truncate font-mono text-[11px] text-[#667389]">
              {repo.repositoryUrl} &middot; Updated {formatTimestamp(repo.updatedAt)}
            </p>
          </div>
          <div className="flex items-center gap-3 self-start sm:self-center">
            <RepoStatusBadge status={repo.status} />
            <Link
              href={`/analysis?id=${repo.id}`}
              className="rounded-md border border-[#2b364d] bg-[#121822] px-2.5 py-1 text-xs font-medium text-[#9aa7bd] hover:border-cyan-500/40 hover:text-[#eef2f8]"
            >
              Inspect
            </Link>
          </div>
        </div>
      ))}
    </div>
  );
}
