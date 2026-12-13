import React from "react";
import { Clock, ExternalLink, Layers, Server } from "lucide-react";
import { RepositoryDetailsResponse } from "@/lib/types";
import { formatTimestamp } from "@/lib/validators";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { StatusBanner } from "@/components/ui/StatusBanner";
import { RepoStatusBadge } from "./RepoStatusBadge";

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
          action={<RepoStatusBadge status={details.status} />}
        />
        <CardContent className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                Repository ID
              </p>
              <p className="mt-1 truncate font-mono text-xs text-[#eef2f8]">
                {details.id}
              </p>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                Engine Status
              </p>
              <p className="mt-1 font-mono text-xs text-cyan-300">
                {details.analysisEngineStatus ?? "PENDING"}
              </p>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                Pipeline Stage
              </p>
              <p className="mt-1 font-mono text-xs text-[#eef2f8]">
                {details.pipelineStage}
              </p>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                Last Updated
              </p>
              <p className="mt-1 flex items-center gap-1.5 text-xs text-[#eef2f8]">
                <Clock className="h-3.5 w-3.5 text-[#667389]" />
                {formatTimestamp(details.updatedAt)}
              </p>
            </div>
          </div>

          {details.analysisMessage ? (
            <StatusBanner
              tone={
                details.status === "ANALYSIS_ENGINE_UNAVAILABLE"
                  ? "warning"
                  : "info"
              }
              title="Analysis Engine Response"
              message={details.analysisMessage}
            />
          ) : null}

          <div className="flex items-center justify-between pt-1">
            <span className="flex items-center gap-1.5 text-xs text-[#9aa7bd]">
              <Server className="h-3.5 w-3.5 text-cyan-400" />
              Persisted in PostgreSQL via Spring Boot REST API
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
          description="Module readiness reported directly by the Python FastAPI Analysis Engine."
        />
        <CardContent>
          {details.pendingModules.length === 0 &&
          details.implementedModules.length === 0 ? (
            <p className="text-xs text-[#9aa7bd]">
              Module readiness unavailable because the Python Analysis Engine was unreachable during detail retrieval.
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
