"use client";

import React, { Suspense, useCallback, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  BarChart3,
  Code2,
  GitCommitHorizontal,
  Info,
  Link2,
  Loader2,
  Network,
  RefreshCw,
  ScanSearch,
} from "lucide-react";
import {
  getCoChanges,
  getCommitHistory,
  getContributors,
  getRepositoryDetails,
  getRepositoryFiles,
  getRepositorySummary,
  listRepositories,
  reanalyzeRepository,
} from "@/lib/api";
import {
  CoChangeResponse,
  CommitHistoryResponse,
  ContributorResponse,
  RepositoryDetailsResponse,
  RepositoryStatusResponse,
  RepositorySummaryResponse,
  SourceFileSummaryResponse,
} from "@/lib/types";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBanner } from "@/components/ui/StatusBanner";
import { RepoSubmitForm } from "@/components/analysis/RepoSubmitForm";
import { RepoDetailsPanel } from "@/components/analysis/RepoDetailsPanel";
import { RecentReposList } from "@/components/analysis/RecentReposList";
import { OverviewTab } from "@/components/intelligence/OverviewTab";
import { CodeStructureTab } from "@/components/intelligence/CodeStructureTab";
import { EvolutionTab } from "@/components/intelligence/EvolutionTab";
import { CoChangeTab } from "@/components/intelligence/CoChangeTab";
import { ArchitectureExplorer } from "@/components/architecture/ArchitectureExplorer";

type AnalysisTabId =
  | "overview"
  | "architecture"
  | "structure"
  | "evolution"
  | "cochanges"
  | "metadata";

const TABS: Array<{ id: AnalysisTabId; label: string; icon: React.ComponentType<{ className?: string }> }> = [
  { id: "overview", label: "Repository Overview", icon: BarChart3 },
  { id: "architecture", label: "Architecture & Dependencies", icon: Network },
  { id: "structure", label: "Code Structure", icon: Code2 },
  { id: "evolution", label: "Repository Evolution", icon: GitCommitHorizontal },
  { id: "cochanges", label: "Historical Co-Change", icon: Link2 },
  { id: "metadata", label: "Metadata & Ingestion", icon: Info },
];

function RepositoryAnalysisContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const selectedId = searchParams.get("id");

  const [activeTab, setActiveTab] = useState<AnalysisTabId>("overview");
  const [details, setDetails] = useState<RepositoryDetailsResponse | null>(null);
  const [summary, setSummary] = useState<RepositorySummaryResponse | null>(null);
  const [files, setFiles] = useState<SourceFileSummaryResponse[]>([]);
  const [commitHistory, setCommitHistory] = useState<CommitHistoryResponse | null>(null);
  const [contributors, setContributors] = useState<ContributorResponse[]>([]);
  const [coChanges, setCoChanges] = useState<CoChangeResponse[]>([]);

  const [recentRepos, setRecentRepos] = useState<RepositoryStatusResponse[]>([]);
  const [loadingDetails, setLoadingDetails] = useState(false);
  const [reanalysing, setReanalysing] = useState(false);
  const [loadingList, setLoadingList] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadList = useCallback(async () => {
    setLoadingList(true);
    try {
      const items = await listRepositories();
      setRecentRepos(items);
    } catch {
      // Surfacing list errors alongside detail errors is handled explicitly
    } finally {
      setLoadingList(false);
    }
  }, []);

  const loadRepositoryWorkspace = useCallback(async (id: string) => {
    setLoadingDetails(true);
    setError(null);
    try {
      const [
        detailsData,
        summaryData,
        filesData,
        commitsData,
        contributorsData,
        coChangesData,
      ] = await Promise.all([
        getRepositoryDetails(id),
        getRepositorySummary(id),
        getRepositoryFiles(id),
        getCommitHistory(id, 100),
        getContributors(id),
        getCoChanges(id, 100),
      ]);
      setDetails(detailsData);
      setSummary(summaryData);
      setFiles(filesData);
      setCommitHistory(commitsData);
      setContributors(contributorsData);
      setCoChanges(coChangesData);
    } catch (err) {
      setDetails(null);
      setSummary(null);
      setError(
        err instanceof Error
          ? err.message
          : "Unable to load repository analysis results."
      );
    } finally {
      setLoadingDetails(false);
    }
  }, []);

  useEffect(() => {
    loadList();
  }, [loadList]);

  useEffect(() => {
    if (selectedId) {
      loadRepositoryWorkspace(selectedId);
    } else {
      setDetails(null);
      setSummary(null);
    }
  }, [selectedId, loadRepositoryWorkspace]);

  function handleSubmitted(repo: RepositoryStatusResponse) {
    loadList();
    setActiveTab("overview");
    router.push(`/analysis?id=${repo.id}`);
  }

  async function handleReanalyze() {
    if (!selectedId) return;
    setReanalysing(true);
    setError(null);
    try {
      await reanalyzeRepository(selectedId, { historyDepth: 100 });
      await Promise.all([loadList(), loadRepositoryWorkspace(selectedId)]);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to re-run analysis."
      );
    } finally {
      setReanalysing(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8]">
          Repository Analysis
        </h1>
        <p className="mt-1 text-sm text-[#9aa7bd]">
          Submit a public GitHub repository URL to inspect Tree-sitter AST
          structures, Git commit evolution, contributor metrics, and historical
          co-change relationships.
        </p>
      </div>

      <Card>
        <CardHeader
          title="GitHub Repository Input"
          description="Validates public GitHub URLs, fetches metadata, shallow-clones source files, parses ASTs, and mines Git commit history."
        />
        <CardContent>
          <RepoSubmitForm
            onSubmitted={handleSubmitted}
            buttonLabel="Analyse Repository"
          />
        </CardContent>
      </Card>

      {error ? (
        <StatusBanner
          tone="error"
          title="Repository Analysis Error"
          message={error}
        />
      ) : null}

      {selectedId ? (
        loadingDetails ? (
          <Card>
            <CardContent className="flex items-center justify-center gap-3 py-12 text-sm text-[#9aa7bd]">
              <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
              <span>Loading repository intelligence and mining results...</span>
            </CardContent>
          </Card>
        ) : details ? (
          <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold text-[#eef2f8]">
                  {details.owner}/{details.name}
                </h2>
                <p className="font-mono text-xs text-[#667389]">
                  {details.repositoryUrl}
                </p>
              </div>
              <div className="flex items-center gap-2">
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={handleReanalyze}
                  disabled={reanalysing}
                >
                  <RefreshCw
                    className={`h-3.5 w-3.5 ${reanalysing ? "animate-spin" : ""}`}
                  />
                  {reanalysing ? "Re-analysing..." : "Re-run Analysis"}
                </Button>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => loadRepositoryWorkspace(selectedId)}
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  Refresh
                </Button>
              </div>
            </div>

            <div className="flex flex-wrap gap-1.5 border-b border-[#1e2636] pb-2">
              {TABS.map((tab) => {
                const Icon = tab.icon;
                const active = activeTab === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => setActiveTab(tab.id)}
                    className={`inline-flex items-center gap-2 rounded-lg border px-3 py-1.5 text-xs font-medium transition-colors ${
                      active
                        ? "border-blue-500/40 bg-[#111928] text-cyan-300"
                        : "border-transparent bg-transparent text-[#9aa7bd] hover:border-[#1e2636] hover:bg-[#0d1118] hover:text-[#eef2f8]"
                    }`}
                  >
                    <Icon className="h-3.5 w-3.5" />
                    <span>{tab.label}</span>
                  </button>
                );
              })}
            </div>

            {activeTab === "overview" ? <OverviewTab summary={summary} /> : null}
            {activeTab === "architecture" ? (
              <ArchitectureExplorer repositoryId={selectedId} />
            ) : null}
            {activeTab === "structure" ? (
              <CodeStructureTab repositoryId={selectedId} files={files} />
            ) : null}
            {activeTab === "evolution" ? (
              <EvolutionTab
                commitHistory={commitHistory}
                contributors={contributors}
              />
            ) : null}
            {activeTab === "cochanges" ? (
              <CoChangeTab coChanges={coChanges} />
            ) : null}
            {activeTab === "metadata" ? (
              <RepoDetailsPanel details={details} />
            ) : null}
          </div>
        ) : null
      ) : (
        <EmptyState
          icon={ScanSearch}
          title="No repository selected"
          description="Submit a public GitHub repository URL above or select a previously analysed repository below to explore its code structure and Git history."
        />
      )}

      <Card>
        <CardHeader
          title="Previously Submitted Repositories"
          description="Select any persisted repository to open its code intelligence and evolution views."
        />
        <CardContent>
          <RecentReposList repositories={recentRepos} loading={loadingList} />
        </CardContent>
      </Card>
    </div>
  );
}

export default function RepositoryAnalysisPage() {
  return (
    <Suspense
      fallback={
        <div className="flex items-center gap-2 py-10 text-sm text-[#9aa7bd]">
          <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
          <span>Loading Repository Analysis view...</span>
        </div>
      }
    >
      <RepositoryAnalysisContent />
    </Suspense>
  );
}
