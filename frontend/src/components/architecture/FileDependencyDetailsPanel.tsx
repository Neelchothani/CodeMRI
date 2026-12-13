"use client";

import React, { useEffect, useState } from "react";
import {
  AlertCircle,
  ArrowDownLeft,
  ArrowUpRight,
  FunctionSquare,
  Loader2,
  X,
} from "lucide-react";
import { getFileDependencies } from "@/lib/api";
import { FileDependencyDetailsResponse } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";

interface FileDependencyDetailsPanelProps {
  repositoryId: string;
  fileId: string;
  onSelectFileId: (fileId: string) => void;
  onClose: () => void;
}

export function FileDependencyDetailsPanel({
  repositoryId,
  fileId,
  onSelectFileId,
  onClose,
}: FileDependencyDetailsPanelProps) {
  const [details, setDetails] = useState<FileDependencyDetailsResponse | null>(
    null
  );
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    getFileDependencies(repositoryId, fileId)
      .then((res) => {
        if (active) setDetails(res);
      })
      .catch((err) => {
        if (active) {
          setError(
            err instanceof Error ? err.message : "Failed to load file dependencies."
          );
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [repositoryId, fileId]);

  return (
    <Card className="border-cyan-500/30">
      <CardHeader
        title={details ? `File Dependency Profile: ${details.filePath}` : "File Dependency Profile"}
        description={
          details
            ? `${details.language} | Component: ${details.componentName ?? "Unassigned"} | Module: ${details.moduleName ?? "Root"}`
            : "Loading file-level imports, dependents, function calls, and structural metrics..."
        }
        action={
          <Button variant="ghost" size="sm" onClick={onClose}>
            <X className="h-3.5 w-3.5" />
            Close
          </Button>
        }
      />
      <CardContent>
        {loading ? (
          <div className="flex items-center justify-center gap-2 py-8 text-xs text-[#9aa7bd]">
            <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
            <span>Loading file dependency intelligence...</span>
          </div>
        ) : error ? (
          <p className="text-xs text-rose-300">{error}</p>
        ) : details ? (
          <div className="space-y-5">
            {details.metrics ? (
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-8">
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">Fan-In</p>
                  <p className="font-mono text-sm font-semibold text-cyan-300">
                    {details.metrics.fanIn}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">Fan-Out</p>
                  <p className="font-mono text-sm font-semibold text-blue-300">
                    {details.metrics.fanOut}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">In-Degree</p>
                  <p className="font-mono text-sm font-semibold text-[#eef2f8]">
                    {details.metrics.inDegree}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">Out-Degree</p>
                  <p className="font-mono text-sm font-semibold text-[#eef2f8]">
                    {details.metrics.outDegree}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">Dep. Depth</p>
                  <p className="font-mono text-sm font-semibold text-[#eef2f8]">
                    {details.metrics.dependencyDepth}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">Concentration</p>
                  <p className="font-mono text-sm font-semibold text-[#eef2f8]">
                    {details.metrics.dependencyConcentration.toFixed(2)}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">Centrality</p>
                  <p className="font-mono text-sm font-semibold text-cyan-300">
                    {details.metrics.structuralCentrality.toFixed(3)}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] text-[#667389]">SCC Group</p>
                  <p className="font-mono text-sm font-semibold text-[#eef2f8]">
                    #{details.metrics.sccId}{" "}
                    {details.metrics.circular ? "(Circular)" : ""}
                  </p>
                </div>
              </div>
            ) : null}

            <div className="grid gap-4 lg:grid-cols-2">
              <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                <h4 className="mb-2 flex items-center gap-1.5 text-xs font-semibold text-blue-300">
                  <ArrowUpRight className="h-3.5 w-3.5" />
                  Outgoing Imports ({details.outgoingDependencies.length})
                </h4>
                {details.outgoingDependencies.length === 0 ? (
                  <p className="text-xs text-[#667389]">No resolved or external imports.</p>
                ) : (
                  <ul className="max-h-60 space-y-1.5 overflow-y-auto pr-1">
                    {details.outgoingDependencies.map((dep) => (
                      <li
                        key={dep.id}
                        className="rounded border border-[#1e2636] bg-[#0d1118] px-2.5 py-2 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          {dep.targetFileId ? (
                            <button
                              type="button"
                              onClick={() => onSelectFileId(dep.targetFileId!)}
                              className="truncate font-mono text-cyan-300 hover:underline"
                            >
                              {dep.targetIdentifier}
                            </button>
                          ) : (
                            <span className="truncate font-mono text-[#eef2f8]">
                              {dep.targetIdentifier}
                            </span>
                          )}
                          <Badge
                            variant={
                              dep.resolutionStatus === "INTERNAL" ? "blue" : "neutral"
                            }
                          >
                            {dep.resolutionStatus}
                          </Badge>
                        </div>
                        <p className="mt-1 truncate font-mono text-[11px] text-[#667389]">
                          L{dep.lineNumber}: {dep.rawStatement || dep.importedSymbol}
                        </p>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                <h4 className="mb-2 flex items-center gap-1.5 text-xs font-semibold text-cyan-300">
                  <ArrowDownLeft className="h-3.5 w-3.5" />
                  Incoming Dependents ({details.incomingDependencies.length})
                </h4>
                {details.incomingDependencies.length === 0 ? (
                  <p className="text-xs text-[#667389]">
                    No internal files depend on this file.
                  </p>
                ) : (
                  <ul className="max-h-60 space-y-1.5 overflow-y-auto pr-1">
                    {details.incomingDependencies.map((dep) => (
                      <li
                        key={dep.id}
                        className="flex items-center justify-between gap-2 rounded border border-[#1e2636] bg-[#0d1118] px-2.5 py-2 text-xs"
                      >
                        <button
                          type="button"
                          onClick={() => onSelectFileId(dep.sourceFileId)}
                          className="truncate font-mono text-cyan-300 hover:underline"
                        >
                          {dep.sourceFilePath}
                        </button>
                        <span className="shrink-0 font-mono text-[11px] text-[#667389]">
                          L{dep.lineNumber} ({dep.importedSymbol || "module"})
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>

            <div className="grid gap-4 lg:grid-cols-2">
              <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                <h4 className="mb-2 flex items-center gap-1.5 text-xs font-semibold text-[#eef2f8]">
                  <FunctionSquare className="h-3.5 w-3.5 text-cyan-400" />
                  Function Calls From File ({details.outgoingFunctionCalls.length})
                </h4>
                {details.outgoingFunctionCalls.length === 0 ? (
                  <p className="text-xs text-[#667389]">No resolved calls recorded.</p>
                ) : (
                  <ul className="max-h-56 space-y-1.5 overflow-y-auto pr-1">
                    {details.outgoingFunctionCalls.map((call) => (
                      <li
                        key={call.id}
                        className="rounded border border-[#1e2636] bg-[#0d1118] px-2.5 py-1.5 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-mono text-[#eef2f8]">
                            {call.callerFunction} {"->"} {call.calleeFunction}
                          </span>
                          <Badge
                            variant={
                              call.resolutionStatus === "RESOLVED_CROSS_FILE"
                                ? "cyan"
                                : call.resolutionStatus === "RESOLVED_SAME_FILE"
                                  ? "success"
                                  : "neutral"
                            }
                          >
                            {call.resolutionStatus}
                          </Badge>
                        </div>
                        <p className="mt-0.5 text-[11px] text-[#667389]">
                          {call.calleeFilePath ? `Target: ${call.calleeFilePath} | ` : ""}
                          L{call.lineNumber} | Calls: {call.callCount}
                        </p>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                <h4 className="mb-2 flex items-center gap-1.5 text-xs font-semibold text-amber-300">
                  <AlertCircle className="h-3.5 w-3.5" />
                  Unresolved Imports & Calls (
                  {details.unresolvedDependencies.length +
                    details.unresolvedCalls.length}
                  )
                </h4>
                {details.unresolvedDependencies.length === 0 &&
                details.unresolvedCalls.length === 0 ? (
                  <p className="text-xs text-[#667389]">
                    All extracted imports and calls in this file were classified.
                  </p>
                ) : (
                  <ul className="max-h-56 space-y-1.5 overflow-y-auto pr-1">
                    {details.unresolvedDependencies.map((u) => (
                      <li
                        key={u.id}
                        className="rounded border border-amber-500/20 bg-amber-500/5 px-2.5 py-1.5 text-xs"
                      >
                        <p className="font-mono text-amber-200">
                          [IMPORT L{u.lineNumber}] {u.sourceModule}
                        </p>
                        <p className="text-[11px] text-[#9aa7bd]">{u.reason}</p>
                      </li>
                    ))}
                    {details.unresolvedCalls.map((c) => (
                      <li
                        key={c.id}
                        className="rounded border border-[#1e2636] bg-[#0d1118] px-2.5 py-1.5 text-xs"
                      >
                        <p className="font-mono text-[#cbd5e1]">
                          [CALL L{c.lineNumber}] {c.callerFunction} {"-> "}
                          {c.calleeExpression}
                        </p>
                        <p className="text-[11px] text-[#667389]">{c.reason}</p>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          </div>
        ) : null}
      </CardContent>
    </Card>
  );
}
