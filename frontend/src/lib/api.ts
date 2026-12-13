import {
  AnalysisStatusResponse,
  ApiErrorResponse,
  CoChangeResponse,
  CommitHistoryResponse,
  ContributorResponse,
  HealthResponse,
  RepositoryDetailsResponse,
  RepositoryStatusResponse,
  RepositorySummaryResponse,
  SourceFileStructureResponse,
  SourceFileSummaryResponse,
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
