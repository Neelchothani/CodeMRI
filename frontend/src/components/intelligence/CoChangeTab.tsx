"use client";

import React, { useEffect, useRef } from "react";
import cytoscape from "cytoscape";
import { Link2 } from "lucide-react";
import { CoChangeResponse } from "@/lib/types";
import { formatTimestamp } from "@/lib/validators";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBanner } from "@/components/ui/StatusBanner";

interface CoChangeTabProps {
  coChanges: CoChangeResponse[];
}

export function CoChangeTab({ coChanges }: CoChangeTabProps) {
  const cyContainerRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const container = cyContainerRef.current;
    if (!container || coChanges.length === 0) return;

    const topPairs = coChanges.slice(0, 25);
    const nodeIds = new Set<string>();
    for (const pair of topPairs) {
      nodeIds.add(pair.fileA);
      nodeIds.add(pair.fileB);
    }

    const elements: cytoscape.ElementDefinition[] = [
      ...Array.from(nodeIds).map((path) => ({
        data: {
          id: path,
          label: path.split("/").pop() || path,
        },
      })),
      ...topPairs.map((pair) => ({
        data: {
          id: pair.id,
          source: pair.fileA,
          target: pair.fileB,
          weight: pair.coChangeCount,
        },
      })),
    ];

    const cy = cytoscape({
      container,
      elements,
      style: [
        {
          selector: "node",
          style: {
            "background-color": "#111928",
            "border-color": "#3b82f6",
            "border-width": 1.5,
            label: "data(label)",
            color: "#eef2f8",
            "font-size": "10px",
            "text-valign": "bottom",
            "text-margin-y": 4,
            width: 22,
            height: 22,
          },
        },
        {
          selector: "edge",
          style: {
            width: "mapData(weight, 1, 15, 1.5, 5)",
            "line-color": "#22d3ee",
            opacity: 0.75,
            label: "data(weight)",
            color: "#9aa7bd",
            "font-size": "9px",
            "curve-style": "bezier",
          },
        },
      ],
      layout: {
        name: "cose",
        animate: false,
        padding: 24,
      },
    });

    return () => {
      cy.destroy();
    };
  }, [coChanges]);

  if (coChanges.length === 0) {
    return (
      <EmptyState
        icon={Link2}
        title="No historical co-change pairs found"
        description="Co-change relationships appear when multi-file commits exist in the mined Git history."
      />
    );
  }

  return (
    <div className="space-y-4">
      <StatusBanner
        tone="info"
        title="Historical Coupling Only (Not Source Dependencies)"
        message="Co-change pairs indicate files modified together in the same Git commits. Two files changing together does not prove a direct source-code import or call dependency."
      />

      <Card>
        <CardHeader
          title="Co-Change Network Preview (Top 25 Pairs)"
          description="Rendered with Cytoscape.js using mined co-change frequencies."
          action={<Badge variant="cyan">{coChanges.length} total pairs</Badge>}
        />
        <CardContent>
          <div
            ref={cyContainerRef}
            className="h-72 w-full rounded-lg border border-[#1e2636] bg-[#07090d]"
          />
        </CardContent>
      </Card>

      <Card>
        <CardHeader
          title="Files Frequently Modified Together"
          description="Pairs ordered by number of commits where both files changed together."
        />
        <CardContent>
          <div className="max-h-96 overflow-x-auto overflow-y-auto rounded-lg border border-[#1e2636]">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-[#1e2636] bg-[#0a0e14] font-mono text-[10px] uppercase text-[#667389]">
                <tr>
                  <th className="px-3 py-2.5">File A</th>
                  <th className="px-3 py-2.5">File B</th>
                  <th className="px-3 py-2.5 text-right">Co-Changes</th>
                  <th className="px-3 py-2.5">Time Range</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1e2636]">
                {coChanges.map((pair) => (
                  <tr key={pair.id} className="hover:bg-[#101622]">
                    <td className="max-w-xs truncate px-3 py-2 font-mono text-[#eef2f8]">
                      {pair.fileA}
                    </td>
                    <td className="max-w-xs truncate px-3 py-2 font-mono text-[#eef2f8]">
                      {pair.fileB}
                    </td>
                    <td className="px-3 py-2 text-right">
                      <Badge variant="cyan">{pair.coChangeCount}</Badge>
                    </td>
                    <td className="whitespace-nowrap px-3 py-2 font-mono text-[11px] text-[#9aa7bd]">
                      {formatTimestamp(pair.firstSeenAt)} &rarr;{" "}
                      {formatTimestamp(pair.lastSeenAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
