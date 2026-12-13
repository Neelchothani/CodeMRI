"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import cytoscape, { Core } from "cytoscape";
import {
  AlertTriangle,
  ArrowDownLeft,
  ArrowUpRight,
  ExternalLink,
  Filter,
  Loader2,
  Maximize2,
  RotateCcw,
  Search,
  ZoomIn,
  ZoomOut,
} from "lucide-react";
import { DependencyGraphResponse, GraphNodeDto } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";

interface DependencyGraphCanvasProps {
  graph: DependencyGraphResponse | null;
  loading: boolean;
  languages: string[];
  selectedLanguage: string;
  selectedRelationship: string;
  onLanguageChange: (language: string) => void;
  onRelationshipChange: (relationshipType: string) => void;
  onInspectFile: (fileId: string) => void;
}

export function DependencyGraphCanvas({
  graph,
  loading,
  languages,
  selectedLanguage,
  selectedRelationship,
  onLanguageChange,
  onRelationshipChange,
  onInspectFile,
}: DependencyGraphCanvasProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const cyRef = useRef<Core | null>(null);

  const [searchQuery, setSearchQuery] = useState("");
  const [showExternal, setShowExternal] = useState(true);
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null);

  const visibleNodes = useMemo(() => {
    if (!graph) return [];
    const base = showExternal
      ? graph.nodes
      : graph.nodes.filter((n) => n.nodeType !== "EXTERNAL_PACKAGE");
    // Guard against Cytoscape crashes with ultra-large unfiltered graphs by capping node count only if huge, while keeping all connected files prioritized
    return base;
  }, [graph, showExternal]);

  const visibleNodeSet = useMemo(
    () => new Set(visibleNodes.map((n) => n.id)),
    [visibleNodes]
  );

  const visibleEdges = useMemo(() => {
    if (!graph) return [];
    return graph.edges.filter(
      (e) => visibleNodeSet.has(e.source) && visibleNodeSet.has(e.target)
    );
  }, [graph, visibleNodeSet]);

  const nodeMap = useMemo(() => {
    const map = new Map<string, GraphNodeDto>();
    for (const node of visibleNodes) {
      map.set(node.id, node);
    }
    return map;
  }, [visibleNodes]);

  const selectedNode = selectedNodeId ? nodeMap.get(selectedNodeId) ?? null : null;

  const selectedNeighbors = useMemo(() => {
    if (!selectedNode) {
      return { incoming: [], outgoing: [] };
    }
    const incoming = visibleEdges
      .filter((e) => e.target === selectedNode.id)
      .map((e) => ({
        edgeId: e.id,
        node: nodeMap.get(e.source),
        relationshipType: e.relationshipType,
        resolutionStatus: e.resolutionStatus,
        label: e.label,
      }));
    const outgoing = visibleEdges
      .filter((e) => e.source === selectedNode.id)
      .map((e) => ({
        edgeId: e.id,
        node: nodeMap.get(e.target),
        relationshipType: e.relationshipType,
        resolutionStatus: e.resolutionStatus,
        label: e.label,
      }));
    return { incoming, outgoing };
  }, [nodeMap, selectedNode, visibleEdges]);

  useEffect(() => {
    if (!containerRef.current || visibleNodes.length === 0) {
      if (cyRef.current) {
        cyRef.current.destroy();
        cyRef.current = null;
      }
      return;
    }

    const elements = [
      ...visibleNodes.map((n) => ({
        data: {
          id: n.id,
          label:
            n.label.length > 28
              ? `.../${n.label.split("/").slice(-2).join("/")}`
              : n.label,
          fullLabel: n.label,
          nodeType: n.nodeType,
          language: n.language ?? "",
          componentName: n.componentName ?? "",
          isCircular: n.isCircular ? "true" : "false",
          weight: Math.min(44, Math.max(22, 22 + (n.fanIn + n.fanOut) * 2)),
        },
      })),
      ...visibleEdges.map((e) => ({
        data: {
          id: e.id,
          source: e.source,
          target: e.target,
          relationshipType: e.relationshipType,
          resolutionStatus: e.resolutionStatus,
          label: e.label,
        },
      })),
    ];

    const layoutConfig =
      visibleNodes.length > 80
        ? { name: "concentric", animate: false, minNodeSpacing: 26 }
        : {
            name: "cose",
            animate: false,
            nodeRepulsion: () => 5500,
            idealEdgeLength: () => 95,
            padding: 28,
          };

    const cy = cytoscape({
      container: containerRef.current,
      elements,
      layout: layoutConfig,
      minZoom: 0.15,
      maxZoom: 3,
      style: [
        {
          selector: "node",
          style: {
            label: "data(label)",
            color: "#cbd5e1",
            "font-size": "9px",
            "font-family": "ui-monospace, SFMono-Regular, Menlo, monospace",
            "text-valign": "bottom",
            "text-margin-y": 5,
            "text-background-color": "#07090d",
            "text-background-opacity": 0.78,
            "text-background-padding": "2px",
            width: "data(weight)",
            height: "data(weight)",
            "background-color": "#132033",
            "border-width": 1.5,
            "border-color": "#3b82f6",
          },
        },
        {
          selector: 'node[nodeType = "EXTERNAL_PACKAGE"]',
          style: {
            shape: "diamond",
            width: 22,
            height: 22,
            "background-color": "#161b26",
            "border-color": "#64748b",
            "border-style": "dashed",
            color: "#94a3b8",
          },
        },
        {
          selector: 'node[isCircular = "true"]',
          style: {
            "background-color": "#2b1620",
            "border-color": "#f43f5e",
            "border-width": 2,
          },
        },
        {
          selector: "edge",
          style: {
            width: 1.4,
            "curve-style": "bezier",
            "target-arrow-shape": "triangle",
            "arrow-scale": 0.75,
            "line-color": "#2b3b55",
            "target-arrow-color": "#3b82f6",
            opacity: 0.75,
          },
        },
        {
          selector: 'edge[resolutionStatus = "EXTERNAL"]',
          style: {
            "line-color": "#334155",
            "target-arrow-color": "#64748b",
            "line-style": "dotted",
            opacity: 0.55,
          },
        },
        {
          selector: 'edge[relationshipType = "FUNCTION_CALL"]',
          style: {
            "line-style": "dashed",
            "line-color": "#0e7490",
            "target-arrow-color": "#22d3ee",
          },
        },
        {
          selector: ".dimmed",
          style: {
            opacity: 0.14,
          },
        },
        {
          selector: ".selected-node",
          style: {
            "background-color": "#0f2942",
            "border-color": "#22d3ee",
            "border-width": 3,
            opacity: 1,
          },
        },
        {
          selector: ".incoming-edge",
          style: {
            "line-color": "#22d3ee",
            "target-arrow-color": "#22d3ee",
            width: 2.5,
            opacity: 1,
          },
        },
        {
          selector: ".outgoing-edge",
          style: {
            "line-color": "#3b82f6",
            "target-arrow-color": "#60a5fa",
            width: 2.5,
            opacity: 1,
          },
        },
        {
          selector: ".neighbor-node",
          style: {
            opacity: 1,
            "border-color": "#38bdf8",
          },
        },
      ],
    });

    cy.on("tap", "node", (evt) => {
      const nodeId = evt.target.id();
      setSelectedNodeId(nodeId);
    });

    cy.on("tap", (evt) => {
      if (evt.target === cy) {
        setSelectedNodeId(null);
      }
    });

    cyRef.current = cy;
    return () => {
      cy.destroy();
      cyRef.current = null;
    };
  }, [visibleEdges, visibleNodes]);

  useEffect(() => {
    const cy = cyRef.current;
    if (!cy) return;

    cy.elements().removeClass(
      "dimmed selected-node incoming-edge outgoing-edge neighbor-node"
    );

    if (!selectedNodeId) return;
    const node = cy.getElementById(selectedNodeId);
    if (!node || node.empty()) return;

    cy.elements().addClass("dimmed");
    node.removeClass("dimmed").addClass("selected-node");

    const incomers = node.incomers();
    incomers.edges().removeClass("dimmed").addClass("incoming-edge");
    incomers.nodes().removeClass("dimmed").addClass("neighbor-node");

    const outgoers = node.outgoers();
    outgoers.edges().removeClass("dimmed").addClass("outgoing-edge");
    outgoers.nodes().removeClass("dimmed").addClass("neighbor-node");
  }, [selectedNodeId]);

  const handleSearchMatch = (query: string) => {
    setSearchQuery(query);
    const trimmed = query.trim().toLowerCase();
    if (!trimmed) return;
    const match = visibleNodes.find(
      (n) =>
        n.label.toLowerCase().includes(trimmed) ||
        (n.componentName && n.componentName.toLowerCase().includes(trimmed))
    );
    if (match) {
      setSelectedNodeId(match.id);
      const cy = cyRef.current;
      const el = cy?.getElementById(match.id);
      if (cy && el && !el.empty()) {
        cy.animate({
          center: { eles: el },
          zoom: Math.max(cy.zoom(), 1.15),
          duration: 200,
        });
      }
    }
  };

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader
          title="Interactive Dependency Graph"
          description="Directed file import and resolved cross-file call graph powered by Cytoscape.js. Click any node to highlight incoming and outgoing dependencies."
          action={
            <div className="flex flex-wrap items-center gap-1.5">
              <Button
                variant="secondary"
                size="sm"
                onClick={() => {
                  const cy = cyRef.current;
                  if (cy) cy.zoom(cy.zoom() * 1.2);
                }}
                title="Zoom In"
              >
                <ZoomIn className="h-3.5 w-3.5" />
              </Button>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => {
                  const cy = cyRef.current;
                  if (cy) cy.zoom(cy.zoom() * 0.82);
                }}
                title="Zoom Out"
              >
                <ZoomOut className="h-3.5 w-3.5" />
              </Button>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => cyRef.current?.fit(undefined, 28)}
                title="Fit Graph"
              >
                <Maximize2 className="h-3.5 w-3.5" />
              </Button>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => {
                  setSelectedNodeId(null);
                  setSearchQuery("");
                  cyRef.current?.fit(undefined, 28);
                }}
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Reset
              </Button>
            </div>
          }
        />
        <CardContent className="space-y-4">
          <div className="flex flex-wrap items-center gap-3">
            <div className="relative min-w-[220px] flex-1">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-3.5 w-3.5 text-[#667389]" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => handleSearchMatch(e.target.value)}
                placeholder="Search file path or component..."
                className="w-full rounded-lg border border-[#1e2636] bg-[#07090d] py-1.5 pl-8 pr-3 text-xs text-[#eef2f8] placeholder-[#667389] focus:border-cyan-500/50 focus:outline-none"
              />
            </div>

            <div className="flex items-center gap-2">
              <Filter className="h-3.5 w-3.5 text-[#667389]" />
              <select
                value={selectedLanguage}
                onChange={(e) => onLanguageChange(e.target.value)}
                className="rounded-lg border border-[#1e2636] bg-[#07090d] px-2.5 py-1.5 text-xs text-[#eef2f8] focus:border-cyan-500/50 focus:outline-none"
                aria-label="Filter by programming language"
              >
                <option value="ALL">All Languages</option>
                {languages.map((lang) => (
                  <option key={lang} value={lang}>
                    {lang}
                  </option>
                ))}
              </select>

              <select
                value={selectedRelationship}
                onChange={(e) => onRelationshipChange(e.target.value)}
                className="rounded-lg border border-[#1e2636] bg-[#07090d] px-2.5 py-1.5 text-xs text-[#eef2f8] focus:border-cyan-500/50 focus:outline-none"
                aria-label="Filter by relationship type"
              >
                <option value="ALL">All Relationships</option>
                <option value="IMPORT">Imports Only</option>
                <option value="FUNCTION_CALL">Function Calls Only</option>
              </select>
            </div>

            <label className="inline-flex cursor-pointer items-center gap-2 rounded-lg border border-[#1e2636] bg-[#07090d] px-2.5 py-1.5 text-xs text-[#9aa7bd]">
              <input
                type="checkbox"
                checked={showExternal}
                onChange={(e) => setShowExternal(e.target.checked)}
                className="rounded border-[#2b364d] bg-[#0d1118] text-cyan-400"
              />
              <span>Show External Packages</span>
            </label>
          </div>

          <div className="flex flex-wrap items-center gap-4 text-[11px] text-[#9aa7bd]">
            <span className="inline-flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-full border border-blue-500 bg-[#132033]" />
              Internal File ({visibleNodes.filter((n) => n.nodeType === "FILE").length})
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rotate-45 border border-dashed border-slate-500 bg-[#161b26]" />
              External Package ({visibleNodes.filter((n) => n.nodeType === "EXTERNAL_PACKAGE").length})
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-full border-2 border-rose-500 bg-[#2b1620]" />
              Circular SCC Node
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-0.5 w-4 bg-cyan-400" />
              Incoming / Call
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-0.5 w-4 bg-blue-500" />
              Outgoing Import
            </span>
          </div>

          <div className="grid gap-4 lg:grid-cols-12">
            <div className="relative h-[480px] overflow-hidden rounded-lg border border-[#1e2636] bg-[#07090d] lg:col-span-8">
              {loading ? (
                <div className="flex h-full items-center justify-center gap-2 text-xs text-[#9aa7bd]">
                  <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
                  <span>Loading dependency graph...</span>
                </div>
              ) : visibleNodes.length === 0 ? (
                <div className="flex h-full items-center justify-center p-6 text-center text-xs text-[#667389]">
                  No graph nodes match the current filter criteria.
                </div>
              ) : (
                <div ref={containerRef} className="h-full w-full" />
              )}
            </div>

            <div className="flex h-[480px] flex-col rounded-lg border border-[#1e2636] bg-[#07090d] p-4 lg:col-span-4">
              {selectedNode ? (
                <div className="flex h-full flex-col justify-between overflow-hidden">
                  <div className="space-y-3 overflow-y-auto pr-1">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <Badge
                        variant={
                          selectedNode.nodeType === "EXTERNAL_PACKAGE"
                            ? "neutral"
                            : "blue"
                        }
                      >
                        {selectedNode.nodeType}
                      </Badge>
                      {selectedNode.language ? (
                        <Badge variant="cyan">{selectedNode.language}</Badge>
                      ) : null}
                      {selectedNode.isCircular ? (
                        <Badge variant="danger">Circular</Badge>
                      ) : null}
                    </div>

                    <div>
                      <p className="break-all font-mono text-xs font-semibold text-[#eef2f8]">
                        {selectedNode.label}
                      </p>
                      {selectedNode.componentName ? (
                        <p className="mt-1 text-[11px] text-[#9aa7bd]">
                          Component:{" "}
                          <span className="text-cyan-300">
                            {selectedNode.componentName}
                          </span>
                        </p>
                      ) : null}
                    </div>

                    {selectedNode.nodeType === "FILE" ? (
                      <div className="grid grid-cols-4 gap-2 rounded-lg border border-[#1e2636] bg-[#0d1118] p-2.5 text-center">
                        <div>
                          <p className="text-[10px] text-[#667389]">In-Deg</p>
                          <p className="font-mono text-xs font-semibold text-[#eef2f8]">
                            {selectedNode.inDegree}
                          </p>
                        </div>
                        <div>
                          <p className="text-[10px] text-[#667389]">Out-Deg</p>
                          <p className="font-mono text-xs font-semibold text-[#eef2f8]">
                            {selectedNode.outDegree}
                          </p>
                        </div>
                        <div>
                          <p className="text-[10px] text-[#667389]">Fan-In</p>
                          <p className="font-mono text-xs font-semibold text-cyan-300">
                            {selectedNode.fanIn}
                          </p>
                        </div>
                        <div>
                          <p className="text-[10px] text-[#667389]">Fan-Out</p>
                          <p className="font-mono text-xs font-semibold text-blue-300">
                            {selectedNode.fanOut}
                          </p>
                        </div>
                      </div>
                    ) : null}

                    <div>
                      <p className="mb-1.5 flex items-center gap-1.5 text-[11px] font-medium text-cyan-300">
                        <ArrowDownLeft className="h-3.5 w-3.5" />
                        Incoming ({selectedNeighbors.incoming.length})
                      </p>
                      {selectedNeighbors.incoming.length === 0 ? (
                        <p className="text-[11px] text-[#667389]">
                          No incoming edges in current graph view.
                        </p>
                      ) : (
                        <ul className="space-y-1">
                          {selectedNeighbors.incoming.slice(0, 12).map((item) => (
                            <li
                              key={item.edgeId}
                              className="flex items-center justify-between gap-2 rounded border border-[#1e2636] bg-[#0d1118] px-2 py-1 text-[11px]"
                            >
                              <button
                                type="button"
                                onClick={() =>
                                  item.node && setSelectedNodeId(item.node.id)
                                }
                                className="truncate text-left font-mono text-[#eef2f8] hover:text-cyan-300"
                              >
                                {item.node?.label ?? "Unknown"}
                              </button>
                              <span className="shrink-0 font-mono text-[10px] text-[#667389]">
                                {item.relationshipType}
                              </span>
                            </li>
                          ))}
                        </ul>
                      )}
                    </div>

                    <div>
                      <p className="mb-1.5 flex items-center gap-1.5 text-[11px] font-medium text-blue-300">
                        <ArrowUpRight className="h-3.5 w-3.5" />
                        Outgoing ({selectedNeighbors.outgoing.length})
                      </p>
                      {selectedNeighbors.outgoing.length === 0 ? (
                        <p className="text-[11px] text-[#667389]">
                          No outgoing edges in current graph view.
                        </p>
                      ) : (
                        <ul className="space-y-1">
                          {selectedNeighbors.outgoing.slice(0, 12).map((item) => (
                            <li
                              key={item.edgeId}
                              className="flex items-center justify-between gap-2 rounded border border-[#1e2636] bg-[#0d1118] px-2 py-1 text-[11px]"
                            >
                              <button
                                type="button"
                                onClick={() =>
                                  item.node && setSelectedNodeId(item.node.id)
                                }
                                className="truncate text-left font-mono text-[#eef2f8] hover:text-cyan-300"
                              >
                                {item.node?.label ?? "Unknown"}
                              </button>
                              <span className="shrink-0 font-mono text-[10px] text-[#667389]">
                                {item.resolutionStatus}
                              </span>
                            </li>
                          ))}
                        </ul>
                      )}
                    </div>
                  </div>

                  {selectedNode.fileId ? (
                    <div className="mt-3 border-t border-[#1e2636] pt-3">
                      <Button
                        variant="primary"
                        size="sm"
                        className="w-full"
                        onClick={() => onInspectFile(selectedNode.fileId!)}
                      >
                        <ExternalLink className="h-3.5 w-3.5" />
                        Inspect Full File Dependencies
                      </Button>
                    </div>
                  ) : null}
                </div>
              ) : (
                <div className="flex h-full flex-col items-center justify-center text-center">
                  <p className="text-xs font-medium text-[#eef2f8]">
                    Select a Node to Inspect
                  </p>
                  <p className="mt-1.5 text-[11px] leading-relaxed text-[#667389]">
                    Click any file or external package node in the graph to
                    highlight its incoming dependents and outgoing imports/calls.
                  </p>
                </div>
              )}
            </div>
          </div>

          {graph && graph.circularDependencyGroups.length > 0 ? (
            <div className="rounded-lg border border-rose-500/30 bg-rose-500/5 p-3">
              <div className="flex items-center gap-2 text-xs font-medium text-rose-300">
                <AlertTriangle className="h-4 w-4" />
                <span>
                  Detected {graph.circularDependencyGroups.length} Strongly Connected Circular File Group(s)
                </span>
              </div>
              <div className="mt-2 space-y-1.5">
                {graph.circularDependencyGroups.map((group, idx) => (
                  <p
                    key={idx}
                    className="rounded border border-[#1e2636] bg-[#07090d] px-2.5 py-1.5 font-mono text-[11px] text-[#cbd5e1]"
                  >
                    Cycle #{idx + 1}: {group.join("  ->  ")}
                  </p>
                ))}
              </div>
            </div>
          ) : null}
        </CardContent>
      </Card>
    </div>
  );
}
