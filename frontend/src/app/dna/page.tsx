import React from "react";
import {
  AlertTriangle,
  Dna,
  GitCommitHorizontal,
  Network,
  ShieldAlert,
} from "lucide-react";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { StatusBanner } from "@/components/ui/StatusBanner";

const DNA_MODULES = [
  {
    key: "architecture",
    title: "Architecture Topology",
    phase: "Phase 2",
    library: "Cytoscape.js",
    icon: Network,
    description:
      "Interactive component boundaries, architectural layers, and module clustering recovered from source ASTs.",
  },
  {
    key: "dependencies",
    title: "Dependency Graph",
    phase: "Phase 2",
    library: "Cytoscape.js",
    icon: Dna,
    description:
      "Directed import/call graph across files, packages, and third-party libraries with cycle detection.",
  },
  {
    key: "evolution",
    title: "Software Evolution",
    phase: "Phase 3",
    library: "D3.js",
    icon: GitCommitHorizontal,
    description:
      "Longitudinal code churn, contributor ownership timelines, and temporal co-change matrices from Git history.",
  },
  {
    key: "technical_debt",
    title: "Technical Debt Signals",
    phase: "Phase 3",
    library: "D3.js + Tree-sitter",
    icon: ShieldAlert,
    description:
      "Structural complexity hotspots, high-coupling modules, and maintainability drift indicators.",
  },
];

export default function SoftwareDnaPage() {
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8]">
            Software DNA
          </h1>
          <p className="mt-1 text-sm text-[#9aa7bd]">
            Unified architectural, dependency, evolution, and technical debt
            profile for analysed repositories.
          </p>
        </div>
        <Badge variant="warning">Phase 1–3 Modules Pending</Badge>
      </div>

      <StatusBanner
        tone="info"
        title="Foundation Shell — Analysis Modules Not Yet Implemented"
        message="Cytoscape.js and D3.js are installed and reserved for these panels. No synthetic graphs or placeholder scores are generated in Phase 0."
      />

      <div className="grid gap-4 lg:grid-cols-2">
        {DNA_MODULES.map((mod) => {
          const Icon = mod.icon;
          return (
            <Card key={mod.key}>
              <CardHeader
                title={mod.title}
                description={mod.description}
                action={
                  <div className="flex items-center gap-1.5">
                    <Badge variant="neutral">{mod.library}</Badge>
                    <Badge variant="warning">Not Implemented</Badge>
                  </div>
                }
              />
              <CardContent>
                <div className="flex h-52 flex-col items-center justify-center rounded-lg border border-dashed border-[#2b364d] bg-[#07090d] p-5 text-center">
                  <div className="flex h-10 w-10 items-center justify-center rounded-lg border border-[#1e2636] bg-[#121822] text-[#9aa7bd]">
                    <Icon className="h-5 w-5" />
                  </div>
                  <p className="mt-3 text-xs font-medium text-[#eef2f8]">
                    {mod.title} Visualization Slot
                  </p>
                  <p className="mt-1 max-w-sm text-[11px] leading-relaxed text-[#667389]">
                    Scheduled for {mod.phase}. Requires Python{" "}
                    <span className="font-mono text-[#9aa7bd]">{mod.key}</span>{" "}
                    pipeline output before rendering real telemetry.
                  </p>
                  <div className="mt-3 inline-flex items-center gap-1.5 rounded border border-amber-500/20 bg-amber-500/5 px-2.5 py-1 text-[11px] text-amber-300">
                    <AlertTriangle className="h-3 w-3" />
                    Awaiting {mod.phase} Implementation
                  </div>
                </div>
              </CardContent>
            </Card>
          );
        })}
      </div>
    </div>
  );
}
