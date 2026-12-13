import React from "react";
import {
  AlertCircle,
  Clock,
  Code2,
  ExternalLink,
  FileCode2,
  FolderKanban,
  GitBranch,
  GitCommitHorizontal,
  GitFork,
  HardDrive,
  Layers,
  Server,
  Star,
} from "lucide-react";
import { RepositoryDetailsResponse } from "@/lib/types";
import {
  formatCount,
  formatSizeKb,
  formatTimestamp,
} from "@/lib/validators";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { StatusBanner } from "@/components/ui/StatusBanner";
import { IngestionStatusBadge, RepoStatusBadge } from "./RepoStatusBadge";

interface RepoDetailsPanelProps {
  details: RepositoryDetailsResponse;
}

export function RepoDetailsPanel({ details }: RepoDetailsPanelProps) {
  return (
    <div className="space-y-4">
      <Card>
        <CardHeader
          title={`${details.owner}/${details.name}`}
          description={details.repositoryUrl}
          action={
            <div className="flex items-center gap-2">
              <IngestionStatusBadge status={details.ingestionStatus} />
              <RepoStatusBadge status={details.status} />
            </div>
          }
        />
        <CardContent className="space-y-5">
          <p className="text-sm leading-relaxed text-[#c6d0e0]">
            {details.description?.trim()
              ? details.description
              : "No description provided on GitHub."}
          </p>

          <div className="grid gap-3 sm:grid-cols-3 lg:grid-cols-6">
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <Code2 className="h-3 w-3 text-cyan-400" />
                Language
              </p>
              <p className="mt-1.5 truncate text-xs font-medium text-[#eef2f8]">
                {details.primaryLanguage ?? "Not specified"}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <GitBranch className="h-3 w-3 text-blue-400" />
                Default Branch
              </p>
              <p className="mt-1.5 truncate font-mono text-xs text-[#eef2f8]">
                {details.defaultBranch ?? "—"}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <Star className="h-3 w-3 text-amber-400" />
                Stars
              </p>
              <p className="mt-1.5 font-mono text-xs text-[#eef2f8]">
                {formatCount(details.starsCount)}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <GitFork className="h-3 w-3 text-[#9aa7bd]" />
                Forks
              </p>
              <p className="mt-1.5 font-mono text-xs text-[#eef2f8]">
                {formatCount(details.forksCount)}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <AlertCircle className="h-3 w-3 text-[#9aa7bd]" />
                Open Issues
              </p>
              <p className="mt-1.5 font-mono text-xs text-[#eef2f8]">
                {formatCount(details.openIssuesCount)}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <HardDrive className="h-3 w-3 text-[#9aa7bd]" />
                GitHub Size
              </p>
              <p className="mt-1.5 font-mono text-xs text-[#eef2f8]">
                {formatSizeKb(details.repoSizeKb)}
              </p>
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <FolderKanban className="h-3 w-3 text-cyan-400" />
                Workspace Reference
              </p>
              <p className="mt-1.5 truncate font-mono text-xs text-cyan-300">
                {details.workspaceReference ?? "Not allocated"}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <GitCommitHorizontal className="h-3 w-3 text-blue-400" />
                Cloned HEAD SHA
              </p>
              <p
                className="mt-1.5 truncate font-mono text-xs text-[#eef2f8]"
                title={details.clonedCommitSha ?? undefined}
              >
                {details.clonedCommitSha
                  ? details.clonedCommitSha.slice(0, 12)
                  : "—"}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <FileCode2 className="h-3 w-3 text-emerald-400" />
                Cloned Files
              </p>
              <p className="mt-1.5 font-mono text-xs text-[#eef2f8]">
                {formatCount(details.ingestedFileCount)}
              </p>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
                <Clock className="h-3 w-3 text-[#667389]" />
                Ingestion Completed
              </p>
              <p className="mt-1.5 text-xs text-[#eef2f8]">
                {formatTimestamp(details.ingestionCompletedAt ?? details.updatedAt)}
              </p>
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5 text-xs">
              <span className="font-mono text-[10px] uppercase text-[#667389]">
                GitHub Created:{" "}
              </span>
              <span className="text-[#c6d0e0]">
                {formatTimestamp(details.repoCreatedAt)}
              </span>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5 text-xs">
              <span className="font-mono text-[10px] uppercase text-[#667389]">
                GitHub Last Updated:{" "}
              </span>
              <span className="text-[#c6d0e0]">
                {formatTimestamp(details.repoUpdatedAt)}
              </span>
            </div>
          </div>

          {details.errorMessage ? (
            <StatusBanner
              tone="error"
              title="Ingestion Error"
              message={details.errorMessage}
            />
          ) : details.analysisMessage ? (
            <StatusBanner
              tone={
                details.status === "ANALYSIS_ENGINE_UNAVAILABLE"
                  ? "warning"
                  : details.status === "INGESTED"
                  ? "success"
                  : "info"
              }
              title="Pipeline Status"
              message={details.analysisMessage}
            />
          ) : null}

          <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
            <span className="flex items-center gap-1.5 text-xs text-[#9aa7bd]">
              <Server className="h-3.5 w-3.5 text-cyan-400" />
              Persisted in PostgreSQL &middot; Stage:{" "}
              <span className="font-mono text-[#eef2f8]">
                {details.pipelineStage}
              </span>
            </span>
            <a
              href={details.repositoryUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1.5 text-xs font-medium text-blue-400 hover:text-cyan-300"
            >
              View on GitHub
              <ExternalLink className="h-3.5 w-3.5" />
            </a>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader
          title="Analysis Pipeline Modules"
          description="Live module readiness reported by the Python FastAPI Analysis Engine."
        />
        <CardContent>
          {details.pendingModules.length === 0 &&
          details.implementedModules.length === 0 ? (
            <p className="text-xs text-[#9aa7bd]">
              Module readiness unavailable because the Python Analysis Engine was
              unreachable during detail retrieval.
            </p>
          ) : (
            <div className="grid gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
              {details.implementedModules.map((mod) => (
                <div
                  key={mod}
                  className="flex items-center justify-between rounded-lg border border-emerald-500/20 bg-[#0a0e14] px-3 py-2.5"
                >
                  <span className="flex items-center gap-2 font-mono text-xs text-[#eef2f8]">
                    <Layers className="h-3.5 w-3.5 text-emerald-400" />
                    {mod}
                  </span>
                  <Badge variant="success">Ready</Badge>
                </div>
              ))}
              {details.pendingModules.map((mod) => (
                <div
                  key={mod}
                  className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3 py-2.5"
                >
                  <span className="flex items-center gap-2 font-mono text-xs text-[#9aa7bd]">
                    <Layers className="h-3.5 w-3.5 text-[#667389]" />
                    {mod}
                  </span>
                  <Badge variant="neutral">Pending</Badge>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
