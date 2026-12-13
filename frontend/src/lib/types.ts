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
  dependencyStatus?: string;
  architectureStatus?: string;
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

export interface ArchitectureComponentSummaryDto {
  id: string;
  componentName: string;
  componentType: string;
  confidence: number;
  supportingEvidence: string[];
  moduleCount: number;
  fileCount: number;
  dependsOnComponents: string[];
  dependedOnByComponents: string[];
  fanIn: number;
  fanOut: number;
  internalDependencyCount: number;
  externalDependencyCount: number;
  unresolvedDependencyCount: number;
  couplingBetweenComponents: number;
  structuralCentrality: number;
  circular: boolean;
}

export interface ArchitectureOverviewResponse {
  repositoryId: string;
  analysisRunId: string | null;
  architectureStatus: string;
  dependencyStatus: string;
  totalComponents: number;
  totalModules: number;
  totalFiles: number;
  internalDependencyCount: number;
  externalDependencyCount: number;
  unresolvedDependencyCount: number;
  totalFunctionCalls: number;
  circularDependencyCount: number;
  classificationCounts: Record<string, number>;
  circularComponentGroups: string[][];
  components: ArchitectureComponentSummaryDto[];
}

export interface ComponentFileRefDto {
  fileId: string;
  filePath: string;
  moduleName: string;
  language: string;
}

export interface ArchitectureComponentDetailResponse {
  repositoryId: string;
  analysisRunId: string;
  id: string;
  componentName: string;
  componentType: string;
  confidence: number;
  supportingEvidence: string[];
  modules: Array<{
    moduleName: string;
    files: ComponentFileRefDto[];
  }>;
  files: ComponentFileRefDto[];
  dependsOnComponents: string[];
  dependedOnByComponents: string[];
  fanIn: number;
  fanOut: number;
  internalDependencyCount: number;
  externalDependencyCount: number;
  unresolvedDependencyCount: number;
  couplingBetweenComponents: number;
  structuralCentrality: number;
  circular: boolean;
}

export interface DependencyEdgeDto {
  id: string;
  sourceFileId: string;
  sourceFilePath: string;
  targetFileId: string | null;
  targetIdentifier: string;
  importedSymbol: string;
  rawStatement: string | null;
  language: string;
  dependencyType: string;
  resolutionStatus: "INTERNAL" | "EXTERNAL" | "UNRESOLVED" | string;
  confidence: number;
  evidence: string | null;
  lineNumber: number;
}

export interface DependencyListResponse {
  repositoryId: string;
  analysisRunId: string | null;
  totalCount: number;
  internalCount: number;
  externalCount: number;
  unresolvedCount: number;
  edges: DependencyEdgeDto[];
}

export interface GraphNodeDto {
  id: string;
  fileId: string | null;
  label: string;
  nodeType: "FILE" | "EXTERNAL_PACKAGE" | string;
  language: string | null;
  componentName: string | null;
  inDegree: number;
  outDegree: number;
  fanIn: number;
  fanOut: number;
  isCircular: boolean;
}

export interface GraphEdgeDto {
  id: string;
  source: string;
  target: string;
  relationshipType: "IMPORT" | "FUNCTION_CALL" | string;
  resolutionStatus: string;
  language: string | null;
  label: string;
  confidence: number;
}

export interface DependencyGraphResponse {
  repositoryId: string;
  analysisRunId: string | null;
  nodes: GraphNodeDto[];
  edges: GraphEdgeDto[];
  stronglyConnectedComponents: string[][];
  circularDependencyGroups: string[][];
}

export interface FunctionCallDto {
  id: string;
  callerFileId: string;
  callerFilePath: string;
  callerFunction: string;
  calleeFileId: string | null;
  calleeFilePath: string | null;
  calleeFunction: string;
  callType: string;
  resolutionStatus: string;
  confidence: number;
  evidence: string | null;
  lineNumber: number;
  callCount: number;
}

export interface UnresolvedDependencyItemDto {
  id: string;
  sourceFileId: string;
  sourceFilePath: string;
  sourceModule: string;
  importedSymbol: string;
  rawStatement: string | null;
  language: string;
  dependencyType: string;
  reason: string | null;
  lineNumber: number;
}

export interface UnresolvedCallItemDto {
  id: string;
  callerFileId: string;
  callerFilePath: string;
  callerFunction: string;
  calleeExpression: string;
  callType: string;
  reason: string | null;
  lineNumber: number;
}

export interface DependencyMetricItemDto {
  id: string;
  sourceFileId: string;
  filePath: string;
  language: string;
  inDegree: number;
  outDegree: number;
  fanIn: number;
  fanOut: number;
  internalDependencyCount: number;
  externalDependencyCount: number;
  unresolvedDependencyCount: number;
  dependencyDepth: number;
  dependencyConcentration: number;
  structuralCentrality: number;
  sccId: number;
  circular: boolean;
}

export interface FileDependencyDetailsResponse {
  repositoryId: string;
  analysisRunId: string;
  fileId: string;
  filePath: string;
  language: string;
  componentName: string | null;
  moduleName: string | null;
  outgoingDependencies: DependencyEdgeDto[];
  incomingDependencies: DependencyEdgeDto[];
  outgoingFunctionCalls: FunctionCallDto[];
  incomingFunctionCalls: FunctionCallDto[];
  unresolvedDependencies: UnresolvedDependencyItemDto[];
  unresolvedCalls: UnresolvedCallItemDto[];
  metrics: DependencyMetricItemDto | null;
}

export interface FunctionCallsResponse {
  repositoryId: string;
  analysisRunId: string | null;
  totalResolvedOrExternal: number;
  totalUnresolved: number;
  resolvedSameFileCount: number;
  resolvedCrossFileCount: number;
  externalCount: number;
  calls: FunctionCallDto[];
  unresolvedCalls: UnresolvedCallItemDto[];
}

export interface DependencyMetricsResponse {
  repositoryId: string;
  analysisRunId: string | null;
  circularFileCount: number;
  sccCount: number;
  circularDependencyGroups: string[][];
  fileMetrics: DependencyMetricItemDto[];
  componentMetrics: ArchitectureComponentSummaryDto[];
}

export interface UnresolvedDependenciesResponse {
  repositoryId: string;
  analysisRunId: string | null;
  unresolvedImportCount: number;
  unresolvedCallCount: number;
  unresolvedDependencies: UnresolvedDependencyItemDto[];
  unresolvedCalls: UnresolvedCallItemDto[];
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}
