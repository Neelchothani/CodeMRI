"use client";

import React, { useEffect, useState } from "react";
import {
  Boxes,
  CheckCircle2,
  FileCode2,
  FolderTree,
  Loader2,
  ShieldQuestion,
} from "lucide-react";
import { getArchitectureComponentDetails } from "@/lib/api";
import {
  ArchitectureComponentDetailResponse,
  ArchitectureComponentSummaryDto,
} from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";

interface ComponentExplorerPanelProps {
  repositoryId: string;
  components: ArchitectureComponentSummaryDto[];
  onInspectFile: (fileId: string) => void;
}

function getLayerBadgeVariant(
  layer: string
): "blue" | "cyan" | "success" | "warning" | "danger" | "neutral" {
  switch (layer) {
    case "Controller":
    case "Presentation":
      return "cyan";
    case "Service":
      return "blue";
    case "Data access":
    case "Model":
      return "success";
    case "Testing":
    case "Configuration":
      return "warning";
    default:
      return "neutral";
  }
}

export function ComponentExplorerPanel({
  repositoryId,
  components,
  onInspectFile,
}: ComponentExplorerPanelProps) {
  const [selectedComponentId, setSelectedComponentId] = useState<string | null>(
    components[0]?.id ?? null
  );
  const [detail, setDetail] =
    useState<ArchitectureComponentDetailResponse | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!components.some((c) => c.id === selectedComponentId)) {
      setSelectedComponentId(components[0]?.id ?? null);
    }
  }, [components, selectedComponentId]);

  useEffect(() => {
    if (!selectedComponentId) {
      setDetail(null);
      return;
    }
    let active = true;
    setLoading(true);
    getArchitectureComponentDetails(repositoryId, selectedComponentId)
      .then((res) => {
        if (active) setDetail(res);
      })
      .catch(() => {
        if (active) setDetail(null);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [repositoryId, selectedComponentId]);

  if (components.length === 0) {
    return (
      <EmptyState
        icon={Boxes}
        title="No Architecture Components Recovered"
        description="Run or re-run repository analysis so CodeMRI can group files into evidence-based components."
      />
    );
  }

  return (
    <div className="grid gap-4 lg:grid-cols-12">
      <Card className="lg:col-span-5">
        <CardHeader
          title="Recovered Components"
          description="Evidence-based structural clusters inferred from directory layout, package structure, imports, and symbol naming."
        />
        <CardContent className="space-y-2">
          {components.map((comp) => {
            const active = comp.id === selectedComponentId;
            return (
              <button
                key={comp.id}
                type="button"
                onClick={() => setSelectedComponentId(comp.id)}
                className={`w-full rounded-lg border p-3 text-left transition-colors ${
                  active
                    ? "border-cyan-500/40 bg-[#111928]"
                    : "border-[#1e2636] bg-[#07090d] hover:border-[#2b364d]"
                }`}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-mono text-xs font-semibold text-[#eef2f8]">
                    {comp.componentName}
                  </span>
                  <div className="flex items-center gap-1.5">
                    {comp.circular ? <Badge variant="danger">Circular</Badge> : null}
                    <Badge variant={getLayerBadgeVariant(comp.componentType)}>
                      {comp.componentType}
                    </Badge>
                  </div>
                </div>
                <div className="mt-2 flex flex-wrap items-center gap-3 text-[11px] text-[#9aa7bd]">
                  <span>{comp.fileCount} files</span>
                  <span>{comp.moduleCount} modules</span>
                  <span>Fan-In: {comp.fanIn}</span>
                  <span>Fan-Out: {comp.fanOut}</span>
                  <span className="font-mono text-cyan-300">
                    {Math.round(comp.confidence * 100)}% conf.
                  </span>
                </div>
              </button>
            );
          })}
        </CardContent>
      </Card>

      <Card className="lg:col-span-7">
        <CardHeader
          title={detail ? detail.componentName : "Component Details"}
          description="Classification evidence, inter-component coupling, and file membership."
        />
        <CardContent>
          {loading ? (
            <div className="flex items-center justify-center gap-2 py-12 text-xs text-[#9aa7bd]">
              <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
              <span>Loading component evidence and files...</span>
            </div>
          ) : detail ? (
            <div className="space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                <div className="flex items-center gap-2">
                  {detail.componentType === "Unknown / Unclassified" ? (
                    <ShieldQuestion className="h-4 w-4 text-[#9aa7bd]" />
                  ) : (
                    <CheckCircle2 className="h-4 w-4 text-cyan-400" />
                  )}
                  <Badge variant={getLayerBadgeVariant(detail.componentType)}>
                    {detail.componentType}
                  </Badge>
                  {detail.circular ? (
                    <Badge variant="danger">Circular Component</Badge>
                  ) : null}
                </div>
                <span className="font-mono text-xs text-cyan-300">
                  Confidence: {(detail.confidence * 100).toFixed(0)}%
                </span>
              </div>

              <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] uppercase text-[#667389]">Fan-In</p>
                  <p className="mt-1 font-mono text-sm font-semibold text-[#eef2f8]">
                    {detail.fanIn}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] uppercase text-[#667389]">Fan-Out</p>
                  <p className="mt-1 font-mono text-sm font-semibold text-[#eef2f8]">
                    {detail.fanOut}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] uppercase text-[#667389]">Comp. Coupling</p>
                  <p className="mt-1 font-mono text-sm font-semibold text-blue-300">
                    {detail.couplingBetweenComponents}
                  </p>
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5">
                  <p className="text-[10px] uppercase text-[#667389]">Centrality</p>
                  <p className="mt-1 font-mono text-sm font-semibold text-cyan-300">
                    {detail.structuralCentrality.toFixed(3)}
                  </p>
                </div>
              </div>

              <div>
                <h4 className="mb-2 text-xs font-semibold uppercase tracking-wider text-[#9aa7bd]">
                  Classification Evidence
                </h4>
                <ul className="space-y-1.5">
                  {detail.supportingEvidence.map((item, idx) => (
                    <li
                      key={idx}
                      className="rounded-md border border-[#1e2636] bg-[#07090d] px-3 py-2 text-xs text-[#cbd5e1]"
                    >
                      {item}
                    </li>
                  ))}
                </ul>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                  <p className="mb-2 text-[11px] font-semibold uppercase tracking-wider text-[#9aa7bd]">
                    Depends On ({detail.dependsOnComponents.length})
                  </p>
                  {detail.dependsOnComponents.length === 0 ? (
                    <p className="text-xs text-[#667389]">None</p>
                  ) : (
                    <div className="flex flex-wrap gap-1.5">
                      {detail.dependsOnComponents.map((dep) => (
                        <Badge key={dep} variant="blue">
                          {dep}
                        </Badge>
                      ))}
                    </div>
                  )}
                </div>
                <div className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3">
                  <p className="mb-2 text-[11px] font-semibold uppercase tracking-wider text-[#9aa7bd]">
                    Depended On By ({detail.dependedOnByComponents.length})
                  </p>
                  {detail.dependedOnByComponents.length === 0 ? (
                    <p className="text-xs text-[#667389]">None</p>
                  ) : (
                    <div className="flex flex-wrap gap-1.5">
                      {detail.dependedOnByComponents.map((dep) => (
                        <Badge key={dep} variant="cyan">
                          {dep}
                        </Badge>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <div>
                <h4 className="mb-2 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-[#9aa7bd]">
                  <FolderTree className="h-3.5 w-3.5 text-cyan-400" />
                  Modules & Files ({detail.files.length})
                </h4>
                <div className="space-y-3">
                  {detail.modules.map((mod) => (
                    <div
                      key={mod.moduleName}
                      className="rounded-lg border border-[#1e2636] bg-[#07090d] p-3"
                    >
                      <p className="mb-2 font-mono text-xs font-medium text-cyan-300">
                        {mod.moduleName}
                      </p>
                      <div className="space-y-1">
                        {mod.files.map((f) => (
                          <button
                            key={f.fileId}
                            type="button"
                            onClick={() => onInspectFile(f.fileId)}
                            className="flex w-full items-center justify-between rounded border border-transparent px-2 py-1 text-left text-xs text-[#eef2f8] hover:border-[#2b364d] hover:bg-[#111928]"
                          >
                            <span className="flex items-center gap-2 truncate font-mono">
                              <FileCode2 className="h-3.5 w-3.5 shrink-0 text-[#667389]" />
                              <span className="truncate">{f.filePath}</span>
                            </span>
                            <span className="shrink-0 text-[11px] text-[#9aa7bd]">
                              {f.language}
                            </span>
                          </button>
                        ))}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          ) : (
            <p className="py-8 text-center text-xs text-[#667389]">
              Select a component on the left to inspect its structural details.
            </p>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
