"use client";

import React, { useEffect, useMemo, useState } from "react";
import {
  AlertTriangle,
  Box,
  ChevronRight,
  FileCode2,
  FunctionSquare,
  Loader2,
  Package,
  Search,
} from "lucide-react";
import { getSourceFileDetails } from "@/lib/api";
import {
  CodeElementItem,
  SourceFileStructureResponse,
  SourceFileSummaryResponse,
} from "@/lib/types";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { EmptyState } from "@/components/ui/EmptyState";

interface CodeStructureTabProps {
  repositoryId: string;
  files: SourceFileSummaryResponse[];
}

export function CodeStructureTab({
  repositoryId,
  files,
}: CodeStructureTabProps) {
  const [search, setSearch] = useState("");
  const [languageFilter, setLanguageFilter] = useState("ALL");
  const [selectedFileId, setSelectedFileId] = useState<string | null>(
    files[0]?.id ?? null
  );
  const [fileDetails, setFileDetails] =
    useState<SourceFileStructureResponse | null>(null);
  const [loadingDetails, setLoadingDetails] = useState(false);

  const languages = useMemo(() => {
    const set = new Set(files.map((f) => f.language));
    return ["ALL", ...Array.from(set).sort()];
  }, [files]);

  const filteredFiles = useMemo(() => {
    const q = search.trim().toLowerCase();
    return files.filter((f) => {
      if (languageFilter !== "ALL" && f.language !== languageFilter) {
        return false;
      }
      if (q && !f.filePath.toLowerCase().includes(q)) {
        return false;
      }
      return true;
    });
  }, [files, languageFilter, search]);

  useEffect(() => {
    if (
      filteredFiles.length > 0 &&
      (!selectedFileId || !filteredFiles.some((f) => f.id === selectedFileId))
    ) {
      setSelectedFileId(filteredFiles[0].id);
    }
  }, [filteredFiles, selectedFileId]);

  useEffect(() => {
    if (!selectedFileId) {
      setFileDetails(null);
      return;
    }
    let active = true;
    setLoadingDetails(true);
    getSourceFileDetails(repositoryId, selectedFileId)
      .then((data) => {
        if (active) setFileDetails(data);
      })
      .catch(() => {
        if (active) setFileDetails(null);
      })
      .finally(() => {
        if (active) setLoadingDetails(false);
      });
    return () => {
      active = false;
    };
  }, [repositoryId, selectedFileId]);

  const elementDepthMap = useMemo(() => {
    const map = new Map<string, number>();
    if (!fileDetails) return map;
    const byId = new Map<string, CodeElementItem>();
    for (const el of fileDetails.elements) {
      byId.set(el.id, el);
    }
    const computeDepth = (el: CodeElementItem): number => {
      let depth = 0;
      let curr: CodeElementItem | undefined = el;
      while (curr?.parentElementId && depth < 6) {
        curr = byId.get(curr.parentElementId);
        depth += 1;
      }
      return depth;
    };
    for (const el of fileDetails.elements) {
      map.set(el.id, computeDepth(el));
    }
    return map;
  }, [fileDetails]);

  if (files.length === 0) {
    return (
      <EmptyState
        icon={FileCode2}
        title="No parsed source files available"
        description="Supported source files (Python, JavaScript, TypeScript, Java) appear here after Tree-sitter parsing completes."
      />
    );
  }

  return (
    <div className="grid gap-4 lg:grid-cols-12">
      <Card className="lg:col-span-5">
        <CardHeader
          title="Parsed Source Files"
          description={`${filteredFiles.length} of ${files.length} files`}
        />
        <CardContent className="space-y-3">
          <div className="flex gap-2">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[#667389]" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Filter by file path..."
                className="w-full rounded-lg border border-[#2b364d] bg-[#07090d] py-1.5 pl-8 pr-2.5 font-mono text-xs text-[#eef2f8] placeholder-[#667389] focus:border-cyan-500/60 focus:outline-none"
              />
            </div>
            <select
              value={languageFilter}
              onChange={(e) => setLanguageFilter(e.target.value)}
              className="rounded-lg border border-[#2b364d] bg-[#07090d] px-2.5 py-1.5 text-xs text-[#eef2f8] focus:border-cyan-500/60 focus:outline-none"
            >
              {languages.map((lang) => (
                <option key={lang} value={lang}>
                  {lang === "ALL" ? "All Languages" : lang}
                </option>
              ))}
            </select>
          </div>

          <div className="max-h-[520px] divide-y divide-[#1e2636] overflow-y-auto rounded-lg border border-[#1e2636] bg-[#07090d]">
            {filteredFiles.map((file) => {
              const active = file.id === selectedFileId;
              return (
                <button
                  key={file.id}
                  type="button"
                  onClick={() => setSelectedFileId(file.id)}
                  className={`flex w-full items-center justify-between gap-2 px-3 py-2.5 text-left transition-colors ${
                    active
                      ? "bg-[#111928] text-[#eef2f8]"
                      : "text-[#9aa7bd] hover:bg-[#0d1118] hover:text-[#eef2f8]"
                  }`}
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5">
                      <FileCode2 className="h-3.5 w-3.5 shrink-0 text-cyan-400" />
                      <span className="truncate font-mono text-xs">
                        {file.filePath}
                      </span>
                      {file.hasSyntaxErrors ? (
                        <AlertTriangle
                          className="h-3 w-3 shrink-0 text-amber-400"
                          aria-label="Syntax errors detected"
                        />
                      ) : null}
                    </div>
                    <p className="mt-1 font-mono text-[10px] text-[#667389]">
                      {file.language} &middot; {file.codeLines} LOC &middot;{" "}
                      {file.classCount} classes &middot; {file.functionCount} fn
                    </p>
                  </div>
                  <ChevronRight className="h-3.5 w-3.5 shrink-0 text-[#667389]" />
                </button>
              );
            })}
          </div>
        </CardContent>
      </Card>

      <Card className="lg:col-span-7">
        <CardHeader
          title={fileDetails ? fileDetails.filePath : "File Structure"}
          description={
            fileDetails
              ? `${fileDetails.language} · ${fileDetails.lineCount} total lines (${fileDetails.codeLines} code, ${fileDetails.commentLines} comments)`
              : "Select a file from the left panel to inspect AST elements and imports."
          }
          action={
            fileDetails?.hasSyntaxErrors ? (
              <Badge variant="warning">Syntax Errors Detected</Badge>
            ) : fileDetails ? (
              <Badge variant="cyan">{fileDetails.language}</Badge>
            ) : null
          }
        />
        <CardContent className="space-y-5">
          {loadingDetails ? (
            <div className="flex items-center justify-center gap-2 py-12 text-xs text-[#9aa7bd]">
              <Loader2 className="h-4 w-4 animate-spin text-cyan-400" />
              <span>Loading AST symbols &amp; imports...</span>
            </div>
          ) : fileDetails ? (
            <>
              <div>
                <h3 className="mb-2 font-mono text-[11px] uppercase tracking-wider text-[#9aa7bd]">
                  Classes, Functions &amp; Methods ({fileDetails.elements.length})
                </h3>
                {fileDetails.elements.length === 0 ? (
                  <p className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3 text-xs text-[#667389]">
                    No classes or functions extracted from this file.
                  </p>
                ) : (
                  <div className="max-h-64 space-y-1 overflow-y-auto rounded-lg border border-[#1e2636] bg-[#07090d] p-2">
                    {fileDetails.elements.map((el) => {
                      const depth = elementDepthMap.get(el.id) ?? 0;
                      const isClassLike =
                        el.elementType === "CLASS" ||
                        el.elementType === "INTERFACE" ||
                        el.elementType === "ENUM";
                      return (
                        <div
                          key={el.id}
                          style={{ paddingLeft: `${depth * 18 + 10}px` }}
                          className="flex items-center justify-between gap-2 rounded-md px-2.5 py-1.5 text-xs hover:bg-[#101622]"
                        >
                          <div className="flex min-w-0 items-center gap-2">
                            {isClassLike ? (
                              <Box className="h-3.5 w-3.5 shrink-0 text-blue-400" />
                            ) : (
                              <FunctionSquare className="h-3.5 w-3.5 shrink-0 text-cyan-400" />
                            )}
                            <span className="truncate font-mono text-[#eef2f8]">
                              {el.name}
                            </span>
                            <Badge variant={isClassLike ? "blue" : "neutral"}>
                              {el.elementType}
                            </Badge>
                            {el.exported ? (
                              <Badge variant="cyan">Exported</Badge>
                            ) : null}
                          </div>
                          <span className="shrink-0 font-mono text-[11px] text-[#667389]">
                            L{el.startLine}–L{el.endLine}
                          </span>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              <div>
                <h3 className="mb-2 font-mono text-[11px] uppercase tracking-wider text-[#9aa7bd]">
                  Imports ({fileDetails.imports.length})
                </h3>
                {fileDetails.imports.length === 0 ? (
                  <p className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-3 text-xs text-[#667389]">
                    No import statements in this file.
                  </p>
                ) : (
                  <div className="max-h-48 divide-y divide-[#1e2636] overflow-y-auto rounded-lg border border-[#1e2636] bg-[#07090d]">
                    {fileDetails.imports.map((imp) => (
                      <div
                        key={imp.id}
                        className="flex items-center justify-between gap-3 px-3 py-2 text-xs"
                      >
                        <div className="flex min-w-0 items-center gap-2">
                          <Package className="h-3.5 w-3.5 shrink-0 text-[#667389]" />
                          <span className="truncate font-mono text-[#eef2f8]">
                            {imp.sourceModule}
                          </span>
                          {imp.importedSymbols ? (
                            <span className="truncate font-mono text-[11px] text-[#9aa7bd]">
                              ({imp.importedSymbols})
                            </span>
                          ) : null}
                        </div>
                        <div className="flex shrink-0 items-center gap-2">
                          <Badge variant="neutral">{imp.importKind}</Badge>
                          <span className="font-mono text-[11px] text-[#667389]">
                            L{imp.lineNumber}
                          </span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {fileDetails.exports.length > 0 ? (
                <div>
                  <h3 className="mb-2 font-mono text-[11px] uppercase tracking-wider text-[#9aa7bd]">
                    Exports ({fileDetails.exports.length})
                  </h3>
                  <div className="flex flex-wrap gap-2">
                    {fileDetails.exports.map((exp) => (
                      <Badge key={exp.id} variant="cyan">
                        {exp.exportName} ({exp.exportKind}) · L{exp.lineNumber}
                      </Badge>
                    ))}
                  </div>
                </div>
              ) : null}
            </>
          ) : null}
        </CardContent>
      </Card>
    </div>
  );
}
