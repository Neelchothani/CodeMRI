export type RepositoryStatus =
  | "REGISTERED"
  | "ANALYSING"
  | "INGESTED"
  | "ANALYSED"
  | "PARTIAL"
  | "PIPELINE_NOT_IMPLEMENTED"
  | "ANALYSIS_ENGINE_UNAVAILABLE"
  | "COMPLETED"
  | "FAILED";

export type IngestionStatus = "PENDING" | "IN_PROGRESS" | "CLONED" | "FAILED";

export interface HealthResponse {
  service: string;
  status: "UP" | "DEGRADED" | "DOWN";
  timestamp: string;
  database: {
    status: "UP" | "DOWN";
    provider: string;
  };
  analysisEngine: {
    status: "UP" | "DOWN";
    url: string;
    pipelineStage: string;
  };
}

export interface RepositoryStatusResponse {
  id: string;
  repositoryUrl: string;
  owner: string;
  name: string;
  status: RepositoryStatus;
  analysisEngineStatus: string | null;
  analysisMessage: string | null;
  description: string | null;
  defaultBranch: string | null;
  primaryLanguage: string | null;
  starsCount: number | null;
  forksCount: number | null;
  openIssuesCount: number | null;
  repoSizeKb: number | null;
  repoCreatedAt: string | null;
  repoUpdatedAt: string | null;
  ingestionStatus: IngestionStatus | null;
  workspaceReference: string | null;
  clonedCommitSha: string | null;
  ingestedFileCount: number | null;
  ingestionStartedAt: string | null;
  ingestionCompletedAt: string | null;
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface RepositoryDetailsResponse extends RepositoryStatusResponse {
  pipelineStage: string;
  implementedModules: string[];
  pendingModules: string[];
}

export interface AnalysisStatusResponse {
  repositoryId: string;
  analysisRunId: string | null;
  repositoryStatus: RepositoryStatus;
  ingestionStatus: IngestionStatus | null;
  runStatus: string;
  parserStatus: string;
  miningStatus: string;
  historyDepthRequested: number | null;
  shallowHistory: boolean;
  historyNote: string | null;
  startedAt: string | null;
  completedAt: string | null;
  errorMessage: string | null;
}

export interface RepositorySummaryResponse {
  repositoryId: string;
  analysisRunId: string | null;
  owner: string;
  name: string;
  status: string;
  parserStatus: string;
  miningStatus: string;
  totalFilesScanned: number;
  supportedFilesParsed: number;
  unsupportedFilesCount: number;
  skippedFilesCount: number;
  syntaxErrorFilesCount: number;
  totalLinesOfCode: number;
  totalCommentLines: number;
  totalClasses: number;
  totalFunctions: number;
  totalImports: number;
  totalExports: number;
  totalCommitsAnalysed: number;
  uniqueContributors: number;
  totalCoChangePairs: number;
  shallowHistory: boolean;
  historyNote: string | null;
  languageDistribution: Record<string, number>;
  unsupportedLanguages: Record<string, number>;
  startedAt: string;
  completedAt: string | null;
}

export interface SourceFileSummaryResponse {
  id: string;
  filePath: string;
  language: string;
  lineCount: number;
  codeLines: number;
  commentLines: number;
  functionCount: number;
  classCount: number;
  importCount: number;
  exportCount: number;
  hasSyntaxErrors: boolean;
  parseErrorMessage: string | null;
}

export interface CodeElementItem {
  id: string;
  parentElementId: string | null;
  elementType: string;
  name: string;
  qualifiedName: string;
  startLine: number;
  endLine: number;
  exported: boolean;
}

export interface FileImportItem {
  id: string;
  sourceModule: string;
  importedSymbols: string;
  importKind: string;
  rawStatement: string;
  lineNumber: number;
}

export interface FileExportItem {
  id: string;
  exportName: string;
  exportKind: string;
  sourceModule: string | null;
  lineNumber: number;
}

export interface SourceFileStructureResponse {
  id: string;
  analysisRunId: string;
  filePath: string;
  language: string;
  lineCount: number;
  codeLines: number;
  commentLines: number;
  hasSyntaxErrors: boolean;
  parseErrorMessage: string | null;
  elements: CodeElementItem[];
  imports: FileImportItem[];
  exports: FileExportItem[];
}

export interface CommitHistoryResponse {
  repositoryId: string;
  analysisRunId: string | null;
  totalCommitsAnalysed: number;
  shallowHistory: boolean;
  historyNote: string | null;
  commits: Array<{
    id: string;
    commitSha: string;
    message: string;
    authorName: string;
    authorEmail: string;
    committedAt: string;
    filesChangedCount: number;
    totalInsertions: number;
    totalDeletions: number;
    files: Array<{
      filePath: string;
      insertions: number;
      deletions: number;
    }>;
  }>;
  frequentlyModifiedFiles: Array<{
    filePath: string;
    changeCount: number;
    totalInsertions: number;
    totalDeletions: number;
  }>;
  commitActivityOverTime: Array<{
    date: string;
    commitCount: number;
  }>;
}

export interface ContributorResponse {
  id: string;
  name: string;
  email: string;
  commitCount: number;
  totalInsertions: number;
  totalDeletions: number;
  firstCommitAt: string | null;
  lastCommitAt: string | null;
}

export interface CoChangeResponse {
  id: string;
  fileA: string;
  fileB: string;
  coChangeCount: number;
  firstSeenAt: string | null;
  lastSeenAt: string | null;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}
