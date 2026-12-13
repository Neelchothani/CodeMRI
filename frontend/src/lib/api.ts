import {
  AnalysisStatusResponse,
  ApiErrorResponse,
  ArchitectureComponentDetailResponse,
  ArchitectureComponentSummaryDto,
  ArchitectureOverviewResponse,
  CoChangeResponse,
  CommitHistoryResponse,
  ContributorResponse,
  DependencyGraphResponse,
  DependencyListResponse,
  DependencyMetricsResponse,
  FileDependencyDetailsResponse,
  FunctionCallsResponse,
  HealthResponse,
  RepositoryDetailsResponse,
  RepositoryStatusResponse,
  RepositorySummaryResponse,
  SourceFileStructureResponse,
  SourceFileSummaryResponse,
  UnresolvedDependenciesResponse,
} from "./types";

export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/$/, "") || "http://localhost:8080/api";

export class ApiClientError extends Error {
  statusCode: number;

  constructor(message: string, statusCode = 0) {
    super(message);
    this.name = "ApiClientError";
    this.statusCode = statusCode;
  }
}

async function requestJson<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...init,
      headers: {
        "Content-Type": "application/json",
        ...(init?.headers ?? {}),
      },
      cache: "no-store",
    });
  } catch {
    throw new ApiClientError(
      `Unable to reach Spring Boot API at ${API_BASE_URL}. Verify that the backend service is running.`
    );
  }

  if (!response.ok) {
    let errorMessage = `Request failed with status ${response.status}`;
    try {
      const errBody = (await response.json()) as Partial<ApiErrorResponse>;
      if (errBody?.message) {
        errorMessage = errBody.message;
      }
    } catch {
      // Ignore JSON parsing failure for non-JSON error responses
    }
    throw new ApiClientError(errorMessage, response.status);
  }

  return (await response.json()) as T;
}

export async function fetchHealth(): Promise<HealthResponse> {
  return requestJson<HealthResponse>("/health");
}

export async function listRepositories(): Promise<RepositoryStatusResponse[]> {
  return requestJson<RepositoryStatusResponse[]>("/repositories");
}

export async function submitRepository(
  repositoryUrl: string,
  options?: { historyDepth?: number; fullHistory?: boolean }
): Promise<RepositoryStatusResponse> {
  return requestJson<RepositoryStatusResponse>("/repositories", {
    method: "POST",
    body: JSON.stringify({
      repositoryUrl,
      historyDepth: options?.historyDepth ?? null,
      fullHistory: options?.fullHistory ?? false,
    }),
  });
}

export async function reanalyzeRepository(
  id: string,
  options?: { historyDepth?: number; fullHistory?: boolean }
): Promise<RepositoryStatusResponse> {
  return requestJson<RepositoryStatusResponse>(
    `/repositories/${encodeURIComponent(id)}/analyze`,
    {
      method: "POST",
      body: JSON.stringify({
        historyDepth: options?.historyDepth ?? null,
        fullHistory: options?.fullHistory ?? false,
      }),
    }
  );
}

export async function getRepositoryStatus(
  id: string
): Promise<RepositoryStatusResponse> {
  return requestJson<RepositoryStatusResponse>(`/repositories/${encodeURIComponent(id)}`);
}

export async function getRepositoryDetails(
  id: string
): Promise<RepositoryDetailsResponse> {
  return requestJson<RepositoryDetailsResponse>(
    `/repositories/${encodeURIComponent(id)}/details`
  );
}

export async function getAnalysisStatus(
  id: string
): Promise<AnalysisStatusResponse> {
  return requestJson<AnalysisStatusResponse>(
    `/repositories/${encodeURIComponent(id)}/analysis-status`
  );
}

export async function getRepositorySummary(
  id: string
): Promise<RepositorySummaryResponse> {
  return requestJson<RepositorySummaryResponse>(
    `/repositories/${encodeURIComponent(id)}/summary`
  );
}

export async function getRepositoryFiles(
  id: string,
  params?: { language?: string; search?: string }
): Promise<SourceFileSummaryResponse[]> {
  const qs = new URLSearchParams();
  if (params?.language) qs.set("language", params.language);
  if (params?.search) qs.set("search", params.search);
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return requestJson<SourceFileSummaryResponse[]>(
    `/repositories/${encodeURIComponent(id)}/files${suffix}`
  );
}

export async function getSourceFileDetails(
  id: string,
  fileId: string
): Promise<SourceFileStructureResponse> {
  return requestJson<SourceFileStructureResponse>(
    `/repositories/${encodeURIComponent(id)}/files/${encodeURIComponent(fileId)}`
  );
}

export async function getCommitHistory(
  id: string,
  limit = 100
): Promise<CommitHistoryResponse> {
  return requestJson<CommitHistoryResponse>(
    `/repositories/${encodeURIComponent(id)}/commits?limit=${limit}`
  );
}

export async function getContributors(
  id: string
): Promise<ContributorResponse[]> {
  return requestJson<ContributorResponse[]>(
    `/repositories/${encodeURIComponent(id)}/contributors`
  );
}

export async function getCoChanges(
  id: string,
  limit = 100
): Promise<CoChangeResponse[]> {
  return requestJson<CoChangeResponse[]>(
    `/repositories/${encodeURIComponent(id)}/co-changes?limit=${limit}`
  );
}

export async function getArchitectureOverview(
  id: string
): Promise<ArchitectureOverviewResponse> {
  return requestJson<ArchitectureOverviewResponse>(
    `/repositories/${encodeURIComponent(id)}/architecture`
  );
}

export async function getArchitectureComponents(
  id: string
): Promise<ArchitectureComponentSummaryDto[]> {
  return requestJson<ArchitectureComponentSummaryDto[]>(
    `/repositories/${encodeURIComponent(id)}/components`
  );
}

export async function getArchitectureComponentDetails(
  id: string,
  componentId: string
): Promise<ArchitectureComponentDetailResponse> {
  return requestJson<ArchitectureComponentDetailResponse>(
    `/repositories/${encodeURIComponent(id)}/components/${encodeURIComponent(componentId)}`
  );
}

export async function getDependencies(
  id: string,
  params?: { language?: string; resolutionStatus?: string }
): Promise<DependencyListResponse> {
  const qs = new URLSearchParams();
  if (params?.language && params.language !== "ALL") {
    qs.set("language", params.language);
  }
  if (params?.resolutionStatus && params.resolutionStatus !== "ALL") {
    qs.set("resolutionStatus", params.resolutionStatus);
  }
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return requestJson<DependencyListResponse>(
    `/repositories/${encodeURIComponent(id)}/dependencies${suffix}`
  );
}

export async function getDependencyGraph(
  id: string,
  params?: { language?: string; relationshipType?: string }
): Promise<DependencyGraphResponse> {
  const qs = new URLSearchParams();
  if (params?.language && params.language !== "ALL") {
    qs.set("language", params.language);
  }
  if (params?.relationshipType && params.relationshipType !== "ALL") {
    qs.set("relationshipType", params.relationshipType);
  }
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return requestJson<DependencyGraphResponse>(
    `/repositories/${encodeURIComponent(id)}/dependencies/graph${suffix}`
  );
}

export async function getFileDependencies(
  id: string,
  fileId: string
): Promise<FileDependencyDetailsResponse> {
  return requestJson<FileDependencyDetailsResponse>(
    `/repositories/${encodeURIComponent(id)}/files/${encodeURIComponent(fileId)}/dependencies`
  );
}

export async function getFunctionCalls(
  id: string,
  resolutionStatus?: string
): Promise<FunctionCallsResponse> {
  const qs = new URLSearchParams();
  if (resolutionStatus && resolutionStatus !== "ALL") {
    qs.set("resolutionStatus", resolutionStatus);
  }
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return requestJson<FunctionCallsResponse>(
    `/repositories/${encodeURIComponent(id)}/function-calls${suffix}`
  );
}

export async function getDependencyMetrics(
  id: string
): Promise<DependencyMetricsResponse> {
  return requestJson<DependencyMetricsResponse>(
    `/repositories/${encodeURIComponent(id)}/dependency-metrics`
  );
}

export async function getUnresolvedDependencies(
  id: string
): Promise<UnresolvedDependenciesResponse> {
  return requestJson<UnresolvedDependenciesResponse>(
    `/repositories/${encodeURIComponent(id)}/unresolved-dependencies`
  );
}
