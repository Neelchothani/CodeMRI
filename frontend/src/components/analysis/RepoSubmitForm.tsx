"use client";

import React, { useState } from "react";
import { ArrowRight, GitFork, Loader2 } from "lucide-react";
import { submitRepository } from "@/lib/api";
import { RepositoryStatusResponse } from "@/lib/types";
import { validateGitHubUrl } from "@/lib/validators";
import { Button } from "@/components/ui/Button";
import { StatusBanner } from "@/components/ui/StatusBanner";

interface RepoSubmitFormProps {
  onSubmitted?: (repo: RepositoryStatusResponse) => void;
  buttonLabel?: string;
}

export function RepoSubmitForm({
  onSubmitted,
  buttonLabel = "Analyse Repository",
}: RepoSubmitFormProps) {
  const [url, setUrl] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setError(null);

    const validation = validateGitHubUrl(url);
    if (!validation.valid || !validation.parsed) {
      setError(validation.error ?? "Invalid repository URL.");
      return;
    }

    setSubmitting(true);
    try {
      const response = await submitRepository(validation.parsed.canonicalUrl);
      setUrl("");
      onSubmitted?.(response);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to ingest repository."
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-3">
      <div className="flex flex-col gap-3 sm:flex-row">
        <div className="relative flex-1">
          <GitFork className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#667389]" />
          <input
            type="url"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
            placeholder="https://github.com/owner/repository"
            aria-label="GitHub repository URL"
            disabled={submitting}
            className="w-full rounded-lg border border-[#2b364d] bg-[#07090d] py-2.5 pl-9 pr-3 font-mono text-xs text-[#eef2f8] placeholder-[#667389] focus:border-cyan-500/60 focus:outline-none focus:ring-1 focus:ring-cyan-500/40 disabled:opacity-60"
          />
        </div>
        <Button type="submit" disabled={submitting}>
          {submitting ? (
            <>
              <Loader2 className="h-4 w-4 animate-spin" />
              <span>Ingesting...</span>
            </>
          ) : (
            <>
              <span>{buttonLabel}</span>
              <ArrowRight className="h-4 w-4" />
            </>
          )}
        </Button>
      </div>

      {submitting ? (
        <div className="flex items-center gap-3 rounded-lg border border-blue-500/30 bg-blue-500/5 px-4 py-3 text-xs text-blue-100">
          <Loader2 className="h-4 w-4 shrink-0 animate-spin text-cyan-400" />
          <div>
            <p className="font-semibold">Ingestion in Progress</p>
            <p className="mt-0.5 text-blue-200/80">
              Verifying repository metadata via GitHub API and performing a
              shallow clone into the analysis workspace...
            </p>
          </div>
        </div>
      ) : null}

      {error ? (
        <StatusBanner tone="error" title="Repository Ingestion Error" message={error} />
      ) : null}
    </form>
  );
}
