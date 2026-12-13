export type RepositoryStatus =
  | "REGISTERED"
  | "ANALYSING"
  | "INGESTED"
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

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}
