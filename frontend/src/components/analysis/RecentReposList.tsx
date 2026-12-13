import React from "react";
import Link from "next/link";
import { Code2, ExternalLink, FileCode2, FolderGit2, Star } from "lucide-react";
import { RepositoryStatusResponse } from "@/lib/types";
import { formatCount, formatTimestamp } from "@/lib/validators";
import { IngestionStatusBadge, RepoStatusBadge } from "./RepoStatusBadge";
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
        title="No repositories ingested yet"
        description="Submit a public GitHub repository URL above to retrieve its metadata, store it in PostgreSQL, and shallow-clone it into the analysis workspace."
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
          <div className="min-w-0 space-y-1">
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
            <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-[11px] text-[#667389]">
              {repo.primaryLanguage ? (
                <span className="inline-flex items-center gap-1 text-[#9aa7bd]">
                  <Code2 className="h-3 w-3 text-cyan-400" />
                  {repo.primaryLanguage}
                </span>
              ) : null}
              {repo.starsCount !== null && repo.starsCount !== undefined ? (
                <span className="inline-flex items-center gap-1 font-mono text-[#9aa7bd]">
                  <Star className="h-3 w-3 text-amber-400" />
                  {formatCount(repo.starsCount)}
                </span>
              ) : null}
              {repo.ingestedFileCount !== null &&
              repo.ingestedFileCount !== undefined ? (
                <span className="inline-flex items-center gap-1 font-mono text-[#9aa7bd]">
                  <FileCode2 className="h-3 w-3 text-emerald-400" />
                  {formatCount(repo.ingestedFileCount)} files
                </span>
              ) : null}
              <span className="font-mono">
                Updated {formatTimestamp(repo.updatedAt)}
              </span>
            </div>
          </div>
          <div className="flex items-center gap-2.5 self-start sm:self-center">
            <IngestionStatusBadge status={repo.ingestionStatus} />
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
