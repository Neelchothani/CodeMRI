"use client";

import React, { useEffect, useState } from "react";
import { GitBranch, Layers, Sparkles } from "lucide-react";
import { listRepositories } from "@/lib/api";
import { RepositoryStatusResponse } from "@/lib/types";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { StatusBanner } from "@/components/ui/StatusBanner";

export default function ChangeImpactPage() {
  const [repositories, setRepositories] = useState<RepositoryStatusResponse[]>([]);
  const [selectedRepoId, setSelectedRepoId] = useState<string>("");
  const [componentPath, setComponentPath] = useState<string>("");

  useEffect(() => {
    listRepositories()
      .then((items) => {
        setRepositories(items);
        if (items.length > 0) {
          setSelectedRepoId(items[0].id);
        }
      })
      .catch(() => {
        setRepositories([]);
      });
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8]">
            Change Impact Analysis
          </h1>
          <p className="mt-1 text-sm text-[#9aa7bd]">
            Select a repository component to estimate downstream architectural
            and co-change impact prior to modification.
          </p>
        </div>
        <Badge variant="warning">Prediction Engine: Phase 4</Badge>
      </div>

      <StatusBanner
        tone="info"
        title="Prediction Pipeline Not Implemented"
        message="This interface establishes the component-selection workflow. Change-impact predictions are disabled until dependency graphs (Phase 2) and Scikit-learn prediction models (Phase 4) are implemented."
      />

      <div className="grid gap-6 lg:grid-cols-5">
        <Card className="lg:col-span-2">
          <CardHeader
            title="Target Component Selection"
            description="Choose a registered repository and target module or file."
          />
          <CardContent className="space-y-4">
            <div>
              <label
                htmlFor="repo-select"
                className="block font-mono text-[11px] uppercase tracking-wider text-[#9aa7bd]"
              >
                Repository
              </label>
              <select
                id="repo-select"
                value={selectedRepoId}
                onChange={(e) => setSelectedRepoId(e.target.value)}
                className="mt-1.5 w-full rounded-lg border border-[#2b364d] bg-[#07090d] px-3 py-2 text-xs text-[#eef2f8] focus:border-cyan-500/60 focus:outline-none"
              >
                {repositories.length === 0 ? (
                  <option value="">No repositories registered yet</option>
                ) : (
                  repositories.map((repo) => (
                    <option key={repo.id} value={repo.id}>
                      {repo.owner}/{repo.name}
                    </option>
                  ))
                )}
              </select>
            </div>

            <div>
              <label
                htmlFor="component-select"
                className="block font-mono text-[11px] uppercase tracking-wider text-[#9aa7bd]"
              >
                Component / File Path
              </label>
              <div className="relative mt-1.5">
                <Layers className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#667389]" />
                <input
                  id="component-select"
                  type="text"
                  value={componentPath}
                  onChange={(e) => setComponentPath(e.target.value)}
                  placeholder="Indexed components appear after Phase 1"
                  className="w-full rounded-lg border border-[#2b364d] bg-[#07090d] py-2 pl-9 pr-3 font-mono text-xs text-[#eef2f8] placeholder-[#667389] focus:border-cyan-500/60 focus:outline-none"
                />
              </div>
              <p className="mt-1.5 text-[11px] text-[#667389]">
                Component indexing requires Tree-sitter AST extraction in Phase 1.
              </p>
            </div>

            <Button type="button" disabled className="w-full">
              <Sparkles className="h-4 w-4" />
              Estimate Change Impact (Available in Phase 4)
            </Button>
          </CardContent>
        </Card>

        <Card className="lg:col-span-3">
          <CardHeader
            title="Predicted Impact Surface"
            description="Ranked downstream files, modules, and confidence scores will appear here."
            action={<Badge variant="neutral">Awaiting ML Model</Badge>}
          />
          <CardContent>
            <div className="flex h-64 flex-col items-center justify-center rounded-lg border border-dashed border-[#2b364d] bg-[#07090d] p-6 text-center">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg border border-[#1e2636] bg-[#121822] text-blue-400">
                <GitBranch className="h-5 w-5" />
              </div>
              <h3 className="mt-3 text-sm font-medium text-[#eef2f8]">
                No Impact Predictions Available
              </h3>
              <p className="mt-1.5 max-w-md text-xs leading-relaxed text-[#9aa7bd]">
                CodeMRI does not fabricate impact scores. Once the{" "}
                <span className="font-mono text-[#eef2f8]">dependencies</span>,{" "}
                <span className="font-mono text-[#eef2f8]">evolution</span>, and{" "}
                <span className="font-mono text-[#eef2f8]">prediction</span>{" "}
                modules are implemented, this panel will compute real blast-radius
                estimates.
              </p>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
