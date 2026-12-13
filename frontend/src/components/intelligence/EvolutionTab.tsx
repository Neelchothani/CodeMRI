"use client";

import React, { useEffect, useRef } from "react";
import * as d3 from "d3";
import { FileEdit, GitCommitHorizontal, Users } from "lucide-react";
import { CommitHistoryResponse, ContributorResponse } from "@/lib/types";
import { formatCount, formatTimestamp } from "@/lib/validators";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusBanner } from "@/components/ui/StatusBanner";

interface EvolutionTabProps {
  commitHistory: CommitHistoryResponse | null;
  contributors: ContributorResponse[];
}

export function EvolutionTab({
  commitHistory,
  contributors,
}: EvolutionTabProps) {
  const chartContainerRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const container = chartContainerRef.current;
    if (!container) return;

    d3.select(container).selectAll("*").remove();

    const activity = commitHistory?.commitActivityOverTime ?? [];
    if (activity.length === 0) return;

    const margin = { top: 14, right: 16, bottom: 28, left: 36 };
    const width = Math.max(container.clientWidth || 640, 320);
    const height = 210;
    const innerWidth = width - margin.left - margin.right;
    const innerHeight = height - margin.top - margin.bottom;

    const svg = d3
      .select(container)
      .append("svg")
      .attr("viewBox", `0 0 ${width} ${height}`)
      .attr("class", "w-full h-52");

    const g = svg
      .append("g")
      .attr("transform", `translate(${margin.left},${margin.top})`);

    const x = d3
      .scaleBand()
      .domain(activity.map((d) => d.date))
      .range([0, innerWidth])
      .padding(0.25);

    const maxCommits = d3.max(activity, (d) => d.commitCount) ?? 1;
    const y = d3
      .scaleLinear()
      .domain([0, maxCommits])
      .nice()
      .range([innerHeight, 0]);

    const tickStep = Math.max(1, Math.ceil(activity.length / 8));
    const xAxis = d3
      .axisBottom(x)
      .tickValues(activity.filter((_, i) => i % tickStep === 0).map((d) => d.date));

    g.append("g")
      .attr("transform", `translate(0,${innerHeight})`)
      .call(xAxis)
      .call((axis) => axis.selectAll("path,line").attr("stroke", "#1e2636"))
      .call((axis) =>
        axis
          .selectAll("text")
          .attr("fill", "#667389")
          .style("font-size", "10px")
      );

    g.append("g")
      .call(d3.axisLeft(y).ticks(4).tickFormat(d3.format("d")))
      .call((axis) => axis.selectAll("path,line").attr("stroke", "#1e2636"))
      .call((axis) =>
        axis
          .selectAll("text")
          .attr("fill", "#667389")
          .style("font-size", "10px")
      );

    g.selectAll(".commit-bar")
      .data(activity)
      .enter()
      .append("rect")
      .attr("class", "commit-bar")
      .attr("x", (d) => x(d.date) ?? 0)
      .attr("y", (d) => y(d.commitCount))
      .attr("width", Math.max(x.bandwidth(), 2))
      .attr("height", (d) => Math.max(innerHeight - y(d.commitCount), 1))
      .attr("rx", 2)
      .attr("fill", "#22d3ee")
      .attr("opacity", 0.85)
      .append("title")
      .text((d) => `${d.date}: ${d.commitCount} commit(s)`);
  }, [commitHistory]);

  if (!commitHistory || commitHistory.totalCommitsAnalysed === 0) {
    return (
      <EmptyState
        icon={GitCommitHorizontal}
        title="No commit history mined yet"
        description="Run Git history mining to inspect commit timelines, contributor activity, and frequently modified files."
      />
    );
  }

  return (
    <div className="space-y-4">
      {commitHistory.historyNote ? (
        <StatusBanner
          tone="info"
          title="History Scope"
          message={commitHistory.historyNote}
        />
      ) : null}

      <Card>
        <CardHeader
          title="Commit Activity Timeline"
          description="Daily commit counts across the mined Git history window (rendered with D3.js)."
          action={
            <Badge variant={commitHistory.shallowHistory ? "warning" : "cyan"}>
              {formatCount(commitHistory.totalCommitsAnalysed)} commits mined
            </Badge>
          }
        />
        <CardContent>
          <div ref={chartContainerRef} className="w-full" />
        </CardContent>
      </Card>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader
            title="Contributor Activity"
            description={`${contributors.length} unique contributor(s) extracted from commit history.`}
          />
          <CardContent>
            {contributors.length === 0 ? (
              <p className="text-xs text-[#9aa7bd]">No contributor records available.</p>
            ) : (
              <div className="max-h-72 overflow-y-auto rounded-lg border border-[#1e2636]">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-[#1e2636] bg-[#0a0e14] font-mono text-[10px] uppercase text-[#667389]">
                    <tr>
                      <th className="px-3 py-2">Contributor</th>
                      <th className="px-3 py-2 text-right">Commits</th>
                      <th className="px-3 py-2 text-right">Churn (+/-)</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#1e2636]">
                    {contributors.map((c) => (
                      <tr key={c.id} className="hover:bg-[#101622]">
                        <td className="px-3 py-2">
                          <div className="flex items-center gap-2">
                            <Users className="h-3.5 w-3.5 shrink-0 text-blue-400" />
                            <div className="min-w-0">
                              <p className="truncate font-medium text-[#eef2f8]">
                                {c.name}
                              </p>
                              <p className="truncate font-mono text-[10px] text-[#667389]">
                                {c.email}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="px-3 py-2 text-right font-mono text-cyan-300">
                          {formatCount(c.commitCount)}
                        </td>
                        <td className="px-3 py-2 text-right font-mono text-[11px]">
                          <span className="text-emerald-400">+{formatCount(c.totalInsertions)}</span>
                          {" / "}
                          <span className="text-rose-400">-{formatCount(c.totalDeletions)}</span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader
            title="Frequently Modified Files"
            description="Files ranked by number of commits touching them."
          />
          <CardContent>
            {commitHistory.frequentlyModifiedFiles.length === 0 ? (
              <p className="text-xs text-[#9aa7bd]">No file modification stats recorded.</p>
            ) : (
              <div className="max-h-72 divide-y divide-[#1e2636] overflow-y-auto rounded-lg border border-[#1e2636] bg-[#07090d]">
                {commitHistory.frequentlyModifiedFiles.map((f) => (
                  <div
                    key={f.filePath}
                    className="flex items-center justify-between gap-3 px-3 py-2 text-xs hover:bg-[#101622]"
                  >
                    <div className="flex min-w-0 items-center gap-2">
                      <FileEdit className="h-3.5 w-3.5 shrink-0 text-cyan-400" />
                      <span className="truncate font-mono text-[#eef2f8]">
                        {f.filePath}
                      </span>
                    </div>
                    <div className="flex shrink-0 items-center gap-3 font-mono text-[11px]">
                      <span className="text-emerald-400">+{f.totalInsertions}</span>
                      <span className="text-rose-400">-{f.totalDeletions}</span>
                      <Badge variant="blue">{f.changeCount} commits</Badge>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader
          title="Recent Commits"
          description="Latest mined commits persisted in PostgreSQL."
        />
        <CardContent>
          <div className="max-h-80 divide-y divide-[#1e2636] overflow-y-auto rounded-lg border border-[#1e2636] bg-[#07090d]">
            {commitHistory.commits.map((commit) => (
              <div key={commit.id} className="space-y-1.5 px-4 py-3 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="rounded border border-[#2b364d] bg-[#121822] px-1.5 py-0.5 font-mono text-[11px] text-cyan-300">
                      {commit.commitSha.slice(0, 8)}
                    </span>
                    <span className="font-medium text-[#eef2f8]">
                      {commit.message.split("\n")[0]}
                    </span>
                  </div>
                  <span className="font-mono text-[11px] text-[#667389]">
                    {commit.authorName} &middot; {formatTimestamp(commit.committedAt)}
                  </span>
                </div>
                <div className="flex flex-wrap items-center gap-2 font-mono text-[11px] text-[#9aa7bd]">
                  <span>{commit.filesChangedCount} file(s)</span>
                  <span className="text-emerald-400">+{commit.totalInsertions}</span>
                  <span className="text-rose-400">-{commit.totalDeletions}</span>
                </div>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
