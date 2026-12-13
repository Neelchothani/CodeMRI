"use client";

import React, { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Loader2, Network, ScanSearch } from "lucide-react";
import { listRepositories } from "@/lib/api";
import { RepositoryStatusResponse } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { ArchitectureExplorer } from "@/components/architecture/ArchitectureExplorer";

function ArchitecturePageContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const selectedId = searchParams.get("id");

  const [repositories, setRepositories] = useState<RepositoryStatusResponse[]>([]);
  const [loadingList, setLoadingList] = useState(true);

  useEffect(() => {
    let active = true;
    setLoadingList(true);
    listRepositories()
      .then((items) => {
        if (!active) return;
        setRepositories(items);
        if (!selectedId && items.length > 0) {
          router.replace(`/architecture?id=${encodeURIComponent(items[0].id)}`);
        }
      })
      .catch(() => {
        if (active) setRepositories([]);
      })
      .finally(() => {
        if (active) setLoadingList(false);
      });

    return () => {
      active = false;
    };
  }, [router, selectedId]);

  const activeRepo = repositories.find((r) => r.id === selectedId) ?? null;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8]">
            Architecture Explorer
          </h1>
          <p className="mt-1 text-sm text-[#9aa7bd]">
            Cross-file dependency resolution, function call analysis, structural coupling metrics, and evidence-based architecture recovery.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <Badge variant="cyan">Phase 3 Ready</Badge>
          {repositories.length > 0 ? (
            <select
              value={selectedId ?? ""}
              onChange={(e) =>
                router.push(`/architecture?id=${encodeURIComponent(e.target.value)}`)
              }
              className="rounded-lg border border-[#1e2636] bg-[#0d1118] px-3 py-1.5 text-xs text-[#eef2f8] focus:border-cyan-500/50 focus:outline-none"
              aria-label="Select analysed repository"
            >
              {repositories.map((repo) => (
                <option key={repo.id} value={repo.id}>
                  {repo.owner}/{repo.name}
                </option>
              ))}
            </select>
          ) : null}
        </div>
      </div>

      {loadingList ? (
        <Card>
          <CardContent className="flex items-center justify-center gap-2 py-12 text-xs text-[#9aa7bd]">
            <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
            <span>Loading analysed repositories...</span>
          </CardContent>
        </Card>
      ) : selectedId ? (
        <div className="space-y-4">
          {activeRepo ? (
            <Card>
              <CardHeader
                title={`${activeRepo.owner}/${activeRepo.name}`}
                description={activeRepo.repositoryUrl}
                action={
                  <Link
                    href={`/analysis?id=${encodeURIComponent(activeRepo.id)}`}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-[#1e2636] bg-[#07090d] px-2.5 py-1 text-xs text-[#cbd5e1] hover:border-cyan-500/40 hover:text-cyan-300"
                  >
                    <ScanSearch className="h-3.5 w-3.5" />
                    <span>Open Full Analysis</span>
                  </Link>
                }
              />
            </Card>
          ) : null}
          <ArchitectureExplorer repositoryId={selectedId} />
        </div>
      ) : (
        <EmptyState
          icon={Network}
          title="No Analysed Repository Found"
          description="Submit a GitHub repository in Repository Analysis first to inspect its dependency graph and recovered architectural components."
          action={
            <Link
              href="/analysis"
              className="inline-flex items-center gap-2 rounded-lg border border-blue-500/40 bg-blue-500/10 px-3 py-1.5 text-xs font-medium text-blue-300 hover:bg-blue-500/20"
            >
              <ScanSearch className="h-3.5 w-3.5" />
              <span>Go to Repository Analysis</span>
            </Link>
          }
        />
      )}
    </div>
  );
}

export default function ArchitecturePage() {
  return (
    <Suspense
      fallback={
        <div className="flex items-center gap-2 py-10 text-sm text-[#9aa7bd]">
          <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
          <span>Loading Architecture Explorer...</span>
        </div>
      }
    >
      <ArchitecturePageContent />
    </Suspense>
  );
}
