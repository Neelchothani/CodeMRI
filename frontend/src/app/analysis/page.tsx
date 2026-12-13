"use client";

import React, { Suspense, useCallback, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { Loader2, RefreshCw, ScanSearch } from "lucide-react";
import { getRepositoryDetails, listRepositories } from "@/lib/api";
import { RepositoryDetailsResponse, RepositoryStatusResponse } from "@/lib/types";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBanner } from "@/components/ui/StatusBanner";
import { RepoSubmitForm } from "@/components/analysis/RepoSubmitForm";
import { RepoDetailsPanel } from "@/components/analysis/RepoDetailsPanel";
import { RecentReposList } from "@/components/analysis/RecentReposList";

function RepositoryAnalysisContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const selectedId = searchParams.get("id");

  const [details, setDetails] = useState<RepositoryDetailsResponse | null>(null);
  const [recentRepos, setRecentRepos] = useState<RepositoryStatusResponse[]>([]);
  const [loadingDetails, setLoadingDetails] = useState(false);
  const [loadingList, setLoadingList] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadList = useCallback(async () => {
    setLoadingList(true);
    try {
      const items = await listRepositories();
      setRecentRepos(items);
    } catch {
      // Errors on details/submit are surfaced explicitly
    } finally {
      setLoadingList(false);
    }
  }, []);

  const loadDetails = useCallback(async (id: string) => {
    setLoadingDetails(true);
    setError(null);
    try {
      const data = await getRepositoryDetails(id);
      setDetails(data);
    } catch (err) {
      setDetails(null);
      setError(
        err instanceof Error
          ? err.message
          : "Unable to load repository analysis details."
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
      loadDetails(selectedId);
    } else {
      setDetails(null);
    }
  }, [selectedId, loadDetails]);

  function handleSubmitted(repo: RepositoryStatusResponse) {
    loadList();
    router.push(`/analysis?id=${repo.id}`);
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8]">
          Repository Analysis
        </h1>
        <p className="mt-1 text-sm text-[#9aa7bd]">
          Submit a GitHub repository URL to register metadata and inspect live
          orchestration status between Spring Boot and the FastAPI Analysis Engine.
        </p>
      </div>

      <Card>
        <CardHeader
          title="GitHub Repository Input"
          description="Validates repository URL format, persists metadata in PostgreSQL, and queries POST /analyze on the FastAPI service."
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
          title="Failed to Retrieve Repository Details"
          message={error}
        />
      ) : null}

      {selectedId ? (
        loadingDetails ? (
          <Card>
            <CardContent className="flex items-center justify-center gap-3 py-12 text-sm text-[#9aa7bd]">
              <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
              <span>Fetching repository status and engine pipeline state...</span>
            </CardContent>
          </Card>
        ) : details ? (
          <div className="space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-[#eef2f8]">
                Selected Repository Status
              </h2>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => loadDetails(selectedId)}
              >
                <RefreshCw className="h-3.5 w-3.5" />
                Refresh Status
              </Button>
            </div>
            <RepoDetailsPanel details={details} />
          </div>
        ) : null
      ) : (
        <EmptyState
          icon={ScanSearch}
          title="No repository selected"
          description="Submit a GitHub repository URL above or select an existing repository below to inspect its orchestration status."
        />
      )}

      <Card>
        <CardHeader
          title="Registered Repositories"
          description="Select a repository to inspect its current status and module readiness."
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
