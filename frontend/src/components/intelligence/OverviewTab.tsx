import React from "react";
import {
  AlertTriangle,
  Boxes,
  Code2,
  FileCode2,
  GitCommitHorizontal,
  Link2,
  Users,
} from "lucide-react";
import { RepositorySummaryResponse } from "@/lib/types";
import { formatCount } from "@/lib/validators";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBanner } from "@/components/ui/StatusBanner";

const LANG_COLORS: Record<string, string> = {
  Python: "bg-cyan-400",
  TypeScript: "bg-blue-500",
  JavaScript: "bg-amber-400",
  Java: "bg-emerald-400",
};

interface OverviewTabProps {
  summary: RepositorySummaryResponse | null;
}

export function OverviewTab({ summary }: OverviewTabProps) {
  if (!summary || !summary.analysisRunId) {
    return (
      <EmptyState
        icon={Code2}
        title="No Phase 2 analysis results yet"
        description="Run repository analysis to extract source-code structure with Tree-sitter and commit history with GitPython."
      />
    );
  }

  const langEntries = Object.entries(summary.languageDistribution ?? {});
  const totalSupportedFiles = langEntries.reduce((acc, [, n]) => acc + n, 0);
  const unsupportedEntries = Object.entries(summary.unsupportedLanguages ?? {});

  return (
    <div className="space-y-4">
      {summary.historyNote ? (
        <StatusBanner
          tone="info"
          title="Git History Note"
          message={summary.historyNote}
        />
      ) : null}

      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <Card>
          <CardContent className="p-4">
            <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
              <FileCode2 className="h-3.5 w-3.5 text-cyan-400" />
              Parsed Files
            </p>
            <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
              {formatCount(summary.supportedFilesParsed)}
            </p>
            <p className="mt-1 text-[11px] text-[#9aa7bd]">
              {formatCount(summary.totalLinesOfCode)} LOC &middot;{" "}
              {formatCount(summary.totalCommentLines)} comment lines
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
              <Boxes className="h-3.5 w-3.5 text-blue-400" />
              Classes / Types
            </p>
            <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
              {formatCount(summary.totalClasses)}
            </p>
            <p className="mt-1 text-[11px] text-[#9aa7bd]">
              Classes, interfaces &amp; enums
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
              <Code2 className="h-3.5 w-3.5 text-emerald-400" />
              Functions &amp; Methods
            </p>
            <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
              {formatCount(summary.totalFunctions)}
            </p>
            <p className="mt-1 text-[11px] text-[#9aa7bd]">
              {formatCount(summary.totalImports)} imports &middot;{" "}
              {formatCount(summary.totalExports)} exports
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
              <GitCommitHorizontal className="h-3.5 w-3.5 text-cyan-400" />
              Commits Analysed
            </p>
            <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
              {formatCount(summary.totalCommitsAnalysed)}
            </p>
            <p className="mt-1 text-[11px] text-[#9aa7bd]">
              {summary.shallowHistory ? "Shallow / partial history" : "Full mined window"}
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4">
            <p className="flex items-center gap-1.5 font-mono text-[10px] uppercase text-[#667389]">
              <Users className="h-3.5 w-3.5 text-blue-400" />
              Contributors
            </p>
            <p className="mt-2 text-2xl font-semibold text-[#eef2f8]">
              {formatCount(summary.uniqueContributors)}
            </p>
            <p className="mt-1 flex items-center gap-1 text-[11px] text-[#9aa7bd]">
              <Link2 className="h-3 w-3 text-[#667389]" />
              {formatCount(summary.totalCoChangePairs)} co-change pairs
            </p>
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader
            title="Supported Language Distribution"
            description="Files parsed with Tree-sitter (Python, JavaScript, TypeScript, Java)."
            action={
              <Badge variant={summary.parserStatus === "READY" ? "success" : "warning"}>
                Parser: {summary.parserStatus}
              </Badge>
            }
          />
          <CardContent className="space-y-4">
            {langEntries.length === 0 ? (
              <p className="text-xs text-[#9aa7bd]">
                No supported Python, JavaScript, TypeScript, or Java source files were found in this repository.
              </p>
            ) : (
              <>
                <div className="flex h-3 w-full overflow-hidden rounded-full bg-[#121822]">
                  {langEntries.map(([lang, count]) => {
                    const pct = totalSupportedFiles > 0 ? (count / totalSupportedFiles) * 100 : 0;
                    const colorClass = LANG_COLORS[lang] ?? "bg-slate-400";
                    return (
                      <div
                        key={lang}
                        style={{ width: `${pct}%` }}
                        className={`${colorClass} h-full`}
                        title={`${lang}: ${count} files (${pct.toFixed(1)}%)`}
                      />
                    );
                  })}
                </div>
                <div className="space-y-2">
                  {langEntries.map(([lang, count]) => {
                    const pct = totalSupportedFiles > 0 ? (count / totalSupportedFiles) * 100 : 0;
                    const colorClass = LANG_COLORS[lang] ?? "bg-slate-400";
                    return (
                      <div
                        key={lang}
                        className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3 py-2 text-xs"
                      >
                        <span className="flex items-center gap-2 text-[#eef2f8]">
                          <span className={`h-2.5 w-2.5 rounded-full ${colorClass}`} />
                          {lang}
                        </span>
                        <span className="font-mono text-[#9aa7bd]">
                          {formatCount(count)} files ({pct.toFixed(1)}%)
                        </span>
                      </div>
                    );
                  })}
                </div>
              </>
            )}

            {summary.syntaxErrorFilesCount > 0 ? (
              <div className="flex items-center gap-2 rounded-lg border border-amber-500/30 bg-amber-500/5 px-3 py-2 text-xs text-amber-200">
                <AlertTriangle className="h-4 w-4 shrink-0 text-amber-400" />
                <span>
                  {summary.syntaxErrorFilesCount} file(s) had syntax errors; partial ASTs were extracted safely.
                </span>
              </div>
            ) : null}
          </CardContent>
        </Card>

        <Card>
          <CardHeader
            title="Other & Unsupported File Types"
            description="Non-parsed files tracked separately (configuration, docs, other languages)."
            action={
              <Badge variant="neutral">
                {formatCount(summary.unsupportedFilesCount)} files
              </Badge>
            }
          />
          <CardContent>
            {unsupportedEntries.length === 0 ? (
              <p className="text-xs text-[#9aa7bd]">
                No unsupported file types recorded.
              </p>
            ) : (
              <div className="grid max-h-60 gap-2 overflow-y-auto sm:grid-cols-2">
                {unsupportedEntries.map(([lang, count]) => (
                  <div
                    key={lang}
                    className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3 py-2 text-xs"
                  >
                    <span className="truncate text-[#c6d0e0]">{lang}</span>
                    <span className="font-mono text-[#9aa7bd]">
                      {formatCount(count)}
                    </span>
                  </div>
                ))}
              </div>
            )}
            {summary.skippedFilesCount > 0 ? (
              <p className="mt-3 text-[11px] text-[#667389]">
                Skipped {formatCount(summary.skippedFilesCount)} ignored, lock, binary, or oversized files.
              </p>
            ) : null}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
