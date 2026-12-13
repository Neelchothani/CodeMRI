"use client";

import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import {
  Boxes,
  Dna,
  FileCode2,
  FolderGit2,
  GitBranch,
  RefreshCw,
} from "lucide-react";
import { listRepositories } from "@/lib/api";
import { RepositoryStatusResponse } from "@/lib/types";
import { formatCount } from "@/lib/validators";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { StatusBanner } from "@/components/ui/StatusBanner";
import { RepoSubmitForm } from "@/components/analysis/RepoSubmitForm";
import { RecentReposList } from "@/components/analysis/RecentReposList";

export default function DashboardPage() {
  const router = useRouter();
  const [repositories, setRepositories] = useState<RepositoryStatusResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadRepositories = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await listRepositories();
      setRepositories(data);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load repositories."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadRepositories();
  }, [loadRepositories]);

  function handleSubmitted(repo: RepositoryStatusResponse) {
    setRepositories((prev) => {
      const filtered = prev.filter((item) => item.id !== repo.id);
      return [repo, ...filtered];
    });
    router.push(`/analysis?id=${repo.id}`);
  }

  const totalClonedFiles = repositories.reduce(
    (sum, repo) => sum + (repo.ingestedFileCount ?? 0),
    0
  );
  const clonedRepoCount = repositories.filter(
    (repo) => repo.ingestionStatus === "CLONED"
  ).length;

  return (
    <div className="space-y-6">
      <section className="rounded-xl border border-[#1e2636] bg-[#0d1118] p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="space-y-2">
            <div className="flex items-center gap-2">
              <Badge variant="cyan">Phase 2: Code Intelligence &amp; Mining</Badge>
              <Badge variant="neutral">Software Intelligence</Badge>
            </div>
            <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8] sm:text-2xl">
              CodeMRI — Software Evolution &amp; Change-Impact Analysis
            </h1>
            <p className="max-w-3xl text-sm leading-relaxed text-[#9aa7bd]">
              Constructs a unified Software DNA profile for GitHub repositories
              by combining source-code AST structure, dependency topology,
              commit history, technical debt, and evolution signals.
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Link href="/dna">
              <Button variant="secondary" size="sm">
                <Dna className="h-3.5 w-3.5 text-cyan-400" />
                Software DNA
              </Button>
            </Link>
            <Link href="/impact">
              <Button variant="secondary" size="sm">
                <GitBranch className="h-3.5 w-3.5 text-blue-400" />
                Change Impact
              </Button>
            </Link>
          </div>
        </div>
      </section>

      <section className="grid gap-4 sm:grid-cols-3">
        <Card>
          <CardContent className="flex items-start justify-between">
            <div>
              <p className="font-mono text-[11px] uppercase tracking-wider text-[#667389]">
                Ingested Repositories
              </p>
              <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
                {loading ? "—" : `${clonedRepoCount} / ${repositories.length}`}
              </p>
              <p className="mt-1 text-xs text-[#9aa7bd]">
                Cloned workspaces / registered in PostgreSQL
              </p>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#121822] p-2.5 text-cyan-400">
              <FolderGit2 className="h-5 w-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="flex items-start justify-between">
            <div>
              <p className="font-mono text-[11px] uppercase tracking-wider text-[#667389]">
                Cloned Workspace Files
              </p>
              <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
                {loading ? "—" : formatCount(totalClonedFiles)}
              </p>
              <p className="mt-1 text-xs text-[#9aa7bd]">
                Files in ingested workspaces (Tree-sitter ASTs in Analysis tab)
              </p>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#121822] p-2.5 text-blue-400">
              <FileCode2 className="h-5 w-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="flex items-start justify-between">
            <div>
              <p className="font-mono text-[11px] uppercase tracking-wider text-[#667389]">
                Extracted Modules
              </p>
              <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
                Pending Phase 3
              </p>
              <p className="mt-1 text-xs text-[#9aa7bd]">
                Cross-module dependency graphs scheduled for Phase 3
              </p>
            </div>
            <div className="rounded-lg border border-[#1e2636] bg-[#121822] p-2.5 text-[#9aa7bd]">
              <Boxes className="h-5 w-5" />
            </div>
          </CardContent>
        </Card>
      </section>

      <Card>
        <CardHeader
          title="Submit Repository for Ingestion"
          description="Enter a public GitHub repository URL. Spring Boot verifies metadata via GitHub API and triggers a shallow clone in the Python FastAPI engine."
        />
        <CardContent>
          <RepoSubmitForm onSubmitted={handleSubmitted} />
        </CardContent>
      </Card>

      <Card>
        <CardHeader
          title="Recent Repositories"
          description="Repositories and GitHub metadata persisted in PostgreSQL."
          action={
            <Button
              variant="ghost"
              size="sm"
              onClick={loadRepositories}
              disabled={loading}
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`}
              />
              Refresh
            </Button>
          }
        />
        <CardContent className="space-y-3">
          {error ? (
            <StatusBanner
              tone="warning"
              title="Backend Connection Unavailable"
              message={error}
            />
          ) : null}
          <RecentReposList repositories={repositories} loading={loading} />
        </CardContent>
      </Card>
    </div>
  );
}
