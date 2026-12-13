import {
  ApiErrorResponse,
  HealthResponse,
  RepositoryDetailsResponse,
  RepositoryStatusResponse,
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
  repositoryUrl: string
): Promise<RepositoryStatusResponse> {
  return requestJson<RepositoryStatusResponse>("/repositories", {
    method: "POST",
    body: JSON.stringify({ repositoryUrl }),
  });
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
