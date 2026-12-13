"use client";

import React, { useState } from "react";
import { ArrowRight, GitFork, History, Loader2 } from "lucide-react";
import { submitRepository } from "@/lib/api";
import { RepositoryStatusResponse } from "@/lib/types";
import { validateGitHubUrl } from "@/lib/validators";
import { Button } from "@/components/ui/Button";
import { StatusBanner } from "@/components/ui/StatusBanner";

interface RepoSubmitFormProps {
  onSubmitted?: (repo: RepositoryStatusResponse) => void;
  buttonLabel?: string;
}

const HISTORY_PRESETS = [
  { label: "50 commits (Fast)", value: "50" },
  { label: "100 commits (Default)", value: "100" },
  { label: "300 commits (Deep)", value: "300" },
  { label: "Full history (Up to 1000)", value: "full" },
];

export function RepoSubmitForm({
  onSubmitted,
  buttonLabel = "Analyse Repository",
}: RepoSubmitFormProps) {
  const [url, setUrl] = useState("");
  const [historyChoice, setHistoryChoice] = useState("100");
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
      const fullHistory = historyChoice === "full";
      const historyDepth = fullHistory ? undefined : Number(historyChoice);
      const response = await submitRepository(validation.parsed.canonicalUrl, {
        historyDepth,
        fullHistory,
      });
      setUrl("");
      onSubmitted?.(response);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to analyse repository."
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
        <div className="relative sm:w-56">
          <History className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#667389]" />
          <select
            value={historyChoice}
            onChange={(e) => setHistoryChoice(e.target.value)}
            aria-label="Git history depth"
            disabled={submitting}
            className="w-full rounded-lg border border-[#2b364d] bg-[#07090d] py-2.5 pl-9 pr-3 text-xs text-[#eef2f8] focus:border-cyan-500/60 focus:outline-none disabled:opacity-60"
          >
            {HISTORY_PRESETS.map((preset) => (
              <option key={preset.value} value={preset.value}>
                {preset.label}
              </option>
            ))}
          </select>
        </div>
        <Button type="submit" disabled={submitting}>
          {submitting ? (
            <>
              <Loader2 className="h-4 w-4 animate-spin" />
              <span>Analysing...</span>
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
            <p className="font-semibold">Phase 2 Analysis Pipeline Running</p>
            <p className="mt-0.5 text-blue-200/80">
              Cloning repository, parsing ASTs with Tree-sitter, mining Git
              history &amp; co-change patterns, and persisting results in
              PostgreSQL...
            </p>
          </div>
        </div>
      ) : null}

      {error ? (
        <StatusBanner tone="error" title="Repository Analysis Error" message={error} />
      ) : null}
    </form>
  );
}
