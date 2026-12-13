"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  AlertTriangle,
  Boxes,
  FunctionSquare,
  GitFork,
  Layers,
  Loader2,
  Network,
  Search,
  Table2,
} from "lucide-react";
import {
  getArchitectureOverview,
  getDependencyGraph,
  getDependencyMetrics,
  getFunctionCalls,
  getUnresolvedDependencies,
} from "@/lib/api";
import {
  ArchitectureOverviewResponse,
  DependencyGraphResponse,
  DependencyMetricsResponse,
  FunctionCallsResponse,
  UnresolvedDependenciesResponse,
} from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBanner } from "@/components/ui/StatusBanner";
import { DependencyGraphCanvas } from "./DependencyGraphCanvas";
import { ComponentExplorerPanel } from "./ComponentExplorerPanel";
import { FileDependencyDetailsPanel } from "./FileDependencyDetailsPanel";

interface ArchitectureExplorerProps {
  repositoryId: string;
}

type ExplorerView = "graph" | "components" | "metrics" | "calls";

export function ArchitectureExplorer({
  repositoryId,
}: ArchitectureExplorerProps) {
  const [view, setView] = useState<ExplorerView>("graph");
  const [architecture, setArchitecture] =
    useState<ArchitectureOverviewResponse | null>(null);
  const [graph, setGraph] = useState<DependencyGraphResponse | null>(null);
  const [metrics, setMetrics] = useState<DependencyMetricsResponse | null>(null);
  const [functionCalls, setFunctionCalls] =
    useState<FunctionCallsResponse | null>(null);
  const [unresolved, setUnresolved] =
    useState<UnresolvedDependenciesResponse | null>(null);

  const [selectedLanguage, setSelectedLanguage] = useState("ALL");
  const [selectedRelationship, setSelectedRelationship] = useState("ALL");
  const [metricSearch, setMetricSearch] = useState("");
  const [inspectedFileId, setInspectedFileId] = useState<string | null>(null);

  const [loading, setLoading] = useState(true);
  const [loadingGraph, setLoadingGraph] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadAll = useCallback(async (id: string) => {
    setLoading(true);
    setError(null);
    setInspectedFileId(null);
    try {
      const [archData, graphData, metricsData, callsData, unresolvedData] =
        await Promise.all([
          getArchitectureOverview(id),
          getDependencyGraph(id),
          getDependencyMetrics(id),
          getFunctionCalls(id),
          getUnresolvedDependencies(id),
        ]);
      setArchitecture(archData);
      setGraph(graphData);
      setMetrics(metricsData);
      setFunctionCalls(callsData);
      setUnresolved(unresolvedData);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Failed to load architecture and dependency intelligence."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll(repositoryId);
  }, [repositoryId, loadAll]);

  const handleGraphFilterChange = useCallback(
    async (language: string, relationshipType: string) => {
      setSelectedLanguage(language);
      setSelectedRelationship(relationshipType);
      setLoadingGraph(true);
      try {
        const filtered = await getDependencyGraph(repositoryId, {
          language,
          relationshipType,
        });
        setGraph(filtered);
      } catch {
        // Keep last valid graph view if transient filter fetch fails
      } finally {
        setLoadingGraph(false);
      }
    },
    [repositoryId]
  );

  const availableLanguages = useMemo(() => {
    const langs = new Set<string>();
    for (const item of metrics?.fileMetrics ?? []) {
      if (item.language) langs.add(item.language);
    }
    return Array.from(langs).sort();
  }, [metrics]);

  const filteredMetrics = useMemo(() => {
    const q = metricSearch.trim().toLowerCase();
    return (metrics?.fileMetrics ?? []).filter((m) =>
      q ? m.filePath.toLowerCase().includes(q) : true
    );
  }, [metricSearch, metrics]);

  if (loading) {
    return (
      <Card>
        <CardContent className="flex items-center justify-center gap-3 py-14 text-sm text-[#9aa7bd]">
          <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
          <span>Loading dependency graph and recovered architecture...</span>
        </CardContent>
      </Card>
    );
  }

  if (error) {
    return (
      <StatusBanner
        tone="error"
        title="Architecture Explorer Error"
        message={error}
      />
    );
  }

  if (
    !architecture ||
    !architecture.analysisRunId ||
    (architecture.architectureStatus === "PENDING" &&
      architecture.dependencyStatus === "PENDING")
  ) {
    return (
      <EmptyState
        icon={Network}
        title="Architecture & Dependency Analysis Not Available Yet"
        description="Run or re-run repository analysis to resolve imports, analyze function calls, construct the dependency graph, and recover evidence-based architecture components."
      />
    );
  }

  return (
    <div className="space-y-5">
      {/* Architecture Overview Summary Cards */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Card>
          <CardContent className="p-4">
            <div className="flex items-center justify-between text-xs text-[#9aa7bd]">
              <span>Components & Modules</span>
              <Boxes className="h-4 w-4 text-cyan-400" />
            </div>
            <p className="mt-2 font-mono text-2xl font-semibold text-[#eef2f8]">
              {architecture.totalComponents}
            </p>
            <p className="mt-1 text-[11px] text-[#667389]">
              {architecture.totalModules} modules across{" "}
              {architecture.totalFiles} classified files
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <div className="flex items-center justify-between text-xs text-[#9aa7bd]">
              <span>Internal vs External Deps</span>
              <GitFork className="h-4 w-4 text-blue-400" />
            </div>
            <p className="mt-2 font-mono text-2xl font-semibold text-[#eef2f8]">
              {architecture.internalDependencyCount}
              <span className="ml-2 text-sm font-normal text-[#9aa7bd]">
                / {architecture.externalDependencyCount} ext
              </span>
            </p>
            <p className="mt-1 text-[11px] text-[#667389]">
              {architecture.totalFunctionCalls} extracted function/method calls
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <div className="flex items-center justify-between text-xs text-[#9aa7bd]">
              <span>Unresolved Relationships</span>
              <AlertTriangle className="h-4 w-4 text-amber-400" />
            </div>
            <p className="mt-2 font-mono text-2xl font-semibold text-[#eef2f8]">
              {architecture.unresolvedDependencyCount}
              <span className="ml-2 text-sm font-normal text-[#9aa7bd]">
                imports
              </span>
            </p>
            <p className="mt-1 text-[11px] text-[#667389]">
              {unresolved?.unresolvedCallCount ?? 0} unresolved calls reported transparently
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <div className="flex items-center justify-between text-xs text-[#9aa7bd]">
              <span>Circular Indicators</span>
              <Layers className="h-4 w-4 text-rose-400" />
            </div>
            <p className="mt-2 font-mono text-2xl font-semibold text-[#eef2f8]">
              {architecture.circularDependencyCount}
            </p>
            <p className="mt-1 text-[11px] text-[#667389]">
              {architecture.circularComponentGroups.length} circular component groups
            </p>
          </CardContent>
        </Card>
      </div>

      {/* Classification Distribution & Scope Note */}
      <Card>
        <CardContent className="flex flex-wrap items-center justify-between gap-3 p-4">
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-xs font-medium text-[#9aa7bd]">
              Recovered Architectural Layers:
            </span>
            {Object.entries(architecture.classificationCounts).map(
              ([layer, count]) => (
                <Badge
                  key={layer}
                  variant={
                    layer === "Unknown / Unclassified" ? "neutral" : "cyan"
                  }
                >
                  {layer}: {count}
                </Badge>
              )
            )}
          </div>
          <p className="text-[11px] text-[#667389]">
            Structural coupling & centrality are measured strictly from AST imports and calls, separate from Git co-change.
          </p>
        </CardContent>
      </Card>

      {/* Explorer Sub-View Navigation */}
      <div className="flex flex-wrap gap-1.5 border-b border-[#1e2636] pb-2">
        {[
          { id: "graph" as ExplorerView, label: "Dependency Graph", icon: Network },
          {
            id: "components" as ExplorerView,
            label: `Components (${architecture.totalComponents})`,
            icon: Boxes,
          },
          {
            id: "metrics" as ExplorerView,
            label: `File Coupling Metrics (${metrics?.fileMetrics.length ?? 0})`,
            icon: Table2,
          },
          {
            id: "calls" as ExplorerView,
            label: `Calls & Unresolved (${
              (functionCalls?.totalResolvedOrExternal ?? 0) +
              (unresolved?.unresolvedImportCount ?? 0)
            })`,
            icon: FunctionSquare,
          },
        ].map((tab) => {
          const Icon = tab.icon;
          const active = view === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setView(tab.id)}
              className={`inline-flex items-center gap-2 rounded-lg border px-3 py-1.5 text-xs font-medium transition-colors ${
                active
                  ? "border-cyan-500/40 bg-[#111928] text-cyan-300"
                  : "border-transparent bg-transparent text-[#9aa7bd] hover:border-[#1e2636] hover:bg-[#0d1118] hover:text-[#eef2f8]"
              }`}
            >
              <Icon className="h-3.5 w-3.5" />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </div>

      {/* Selected File Dependency Details Drawer */}
      {inspectedFileId ? (
        <FileDependencyDetailsPanel
          repositoryId={repositoryId}
          fileId={inspectedFileId}
          onSelectFileId={(fid) => setInspectedFileId(fid)}
          onClose={() => setInspectedFileId(null)}
        />
      ) : null}

      {view === "graph" ? (
        <DependencyGraphCanvas
          graph={graph}
          loading={loadingGraph}
          languages={availableLanguages}
          selectedLanguage={selectedLanguage}
          selectedRelationship={selectedRelationship}
          onLanguageChange={(lang) =>
            handleGraphFilterChange(lang, selectedRelationship)
          }
          onRelationshipChange={(rel) =>
            handleGraphFilterChange(selectedLanguage, rel)
          }
          onInspectFile={(fid) => setInspectedFileId(fid)}
        />
      ) : null}

      {view === "components" ? (
        <ComponentExplorerPanel
          repositoryId={repositoryId}
          components={architecture.components}
          onInspectFile={(fid) => setInspectedFileId(fid)}
        />
      ) : null}

      {view === "metrics" ? (
        <Card>
          <CardHeader
            title="File-Level Coupling & Centrality Metrics"
            description="Structural characteristics only — high centrality indicates dense connectivity, not automatically a defect. Click any file to inspect its dependency profile."
            action={
              <div className="relative w-64">
                <Search className="pointer-events-none absolute left-3 top-2 h-3.5 w-3.5 text-[#667389]" />
                <input
                  type="text"
                  value={metricSearch}
                  onChange={(e) => setMetricSearch(e.target.value)}
                  placeholder="Filter file path..."
                  className="w-full rounded-lg border border-[#1e2636] bg-[#07090d] py-1.5 pl-8 pr-3 text-xs text-[#eef2f8] placeholder-[#667389] focus:border-cyan-500/50 focus:outline-none"
                />
              </div>
            }
          />
          <CardContent>
            {filteredMetrics.length === 0 ? (
              <p className="py-6 text-center text-xs text-[#667389]">
                No file coupling metrics recorded.
              </p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-[#1e2636] text-[11px] uppercase text-[#667389]">
                    <tr>
                      <th className="py-2 pr-3">File</th>
                      <th className="py-2 px-2">Lang</th>
                      <th className="py-2 px-2 text-right">Fan-In</th>
                      <th className="py-2 px-2 text-right">Fan-Out</th>
                      <th className="py-2 px-2 text-right">Ext</th>
                      <th className="py-2 px-2 text-right">Unres</th>
                      <th className="py-2 px-2 text-right">Depth</th>
                      <th className="py-2 px-2 text-right">Centrality</th>
                      <th className="py-2 pl-2">Cycle</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#1e2636]/70">
                    {filteredMetrics.map((m) => (
                      <tr
                        key={m.id}
                        className="cursor-pointer hover:bg-[#111928]"
                        onClick={() => setInspectedFileId(m.sourceFileId)}
                      >
                        <td className="py-2 pr-3 font-mono text-cyan-300">
                          {m.filePath}
                        </td>
                        <td className="py-2 px-2 text-[#9aa7bd]">{m.language}</td>
                        <td className="py-2 px-2 text-right font-mono text-[#eef2f8]">
                          {m.fanIn}
                        </td>
                        <td className="py-2 px-2 text-right font-mono text-[#eef2f8]">
                          {m.fanOut}
                        </td>
                        <td className="py-2 px-2 text-right font-mono text-[#9aa7bd]">
                          {m.externalDependencyCount}
                        </td>
                        <td className="py-2 px-2 text-right font-mono text-amber-300">
                          {m.unresolvedDependencyCount}
                        </td>
                        <td className="py-2 px-2 text-right font-mono text-[#9aa7bd]">
                          {m.dependencyDepth}
                        </td>
                        <td className="py-2 px-2 text-right font-mono text-cyan-300">
                          {m.structuralCentrality.toFixed(3)}
                        </td>
                        <td className="py-2 pl-2">
                          {m.circular ? (
                            <Badge variant="danger">SCC #{m.sccId}</Badge>
                          ) : (
                            <span className="text-[#667389]">—</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </CardContent>
        </Card>
      ) : null}

      {view === "calls" ? (
        <div className="grid gap-4 lg:grid-cols-2">
          <Card>
            <CardHeader
              title={`Function & Method Calls (${functionCalls?.totalResolvedOrExternal ?? 0})`}
              description={`Same-file: ${functionCalls?.resolvedSameFileCount ?? 0} | Cross-file: ${functionCalls?.resolvedCrossFileCount ?? 0} | External: ${functionCalls?.externalCount ?? 0}`}
            />
            <CardContent>
              {!functionCalls || functionCalls.calls.length === 0 ? (
                <p className="py-6 text-center text-xs text-[#667389]">
                  No resolved or external function calls recorded.
                </p>
              ) : (
                <div className="max-h-96 space-y-2 overflow-y-auto pr-1">
                  {functionCalls.calls.slice(0, 150).map((call) => (
                    <div
                      key={call.id}
                      className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5 text-xs"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <button
                          type="button"
                          onClick={() => setInspectedFileId(call.callerFileId)}
                          className="truncate font-mono text-cyan-300 hover:underline"
                        >
                          {call.callerFilePath}:{call.lineNumber}
                        </button>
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
                      <p className="mt-1 font-mono text-[#eef2f8]">
                        {call.callerFunction} {"->"} {call.calleeFunction}
                        {call.calleeFilePath ? ` (${call.calleeFilePath})` : ""}
                      </p>
                      <p className="mt-0.5 text-[11px] text-[#667389]">
                        {call.evidence}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader
              title={`Unresolved Imports & Calls (${
                (unresolved?.unresolvedImportCount ?? 0) +
                (unresolved?.unresolvedCallCount ?? 0)
              })`}
              description="Reported transparently whenever static AST & import context is insufficient to establish a reliable target."
            />
            <CardContent>
              {!unresolved ||
              (unresolved.unresolvedDependencies.length === 0 &&
                unresolved.unresolvedCalls.length === 0) ? (
                <p className="py-6 text-center text-xs text-[#667389]">
                  No unresolved imports or calls recorded.
                </p>
              ) : (
                <div className="max-h-96 space-y-2 overflow-y-auto pr-1">
                  {unresolved.unresolvedDependencies.map((dep) => (
                    <div
                      key={dep.id}
                      className="rounded-lg border border-amber-500/20 bg-amber-500/5 p-2.5 text-xs"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <button
                          type="button"
                          onClick={() => setInspectedFileId(dep.sourceFileId)}
                          className="truncate font-mono text-amber-200 hover:underline"
                        >
                          {dep.sourceFilePath}:{dep.lineNumber}
                        </button>
                        <Badge variant="warning">IMPORT</Badge>
                      </div>
                      <p className="mt-1 font-mono text-[#eef2f8]">
                        {dep.rawStatement || dep.sourceModule}
                      </p>
                      <p className="mt-0.5 text-[11px] text-[#9aa7bd]">
                        {dep.reason}
                      </p>
                    </div>
                  ))}
                  {unresolved.unresolvedCalls.slice(0, 100).map((call) => (
                    <div
                      key={call.id}
                      className="rounded-lg border border-[#1e2636] bg-[#07090d] p-2.5 text-xs"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <button
                          type="button"
                          onClick={() => setInspectedFileId(call.callerFileId)}
                          className="truncate font-mono text-cyan-300 hover:underline"
                        >
                          {call.callerFilePath}:{call.lineNumber}
                        </button>
                        <Badge variant="neutral">{call.callType}</Badge>
                      </div>
                      <p className="mt-1 font-mono text-[#eef2f8]">
                        {call.callerFunction} {"->"} {call.calleeExpression}
                      </p>
                      <p className="mt-0.5 text-[11px] text-[#667389]">
                        {call.reason}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      ) : null}
    </div>
  );
}
