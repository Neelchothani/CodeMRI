import React from "react";
import { IngestionStatus, RepositoryStatus } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";

export function RepoStatusBadge({ status }: { status: RepositoryStatus }) {
  switch (status) {
    case "INGESTED":
      return <Badge variant="cyan">Ingested</Badge>;
    case "COMPLETED":
      return <Badge variant="success">Completed</Badge>;
    case "ANALYSING":
      return <Badge variant="blue">Analysing</Badge>;
    case "PIPELINE_NOT_IMPLEMENTED":
      return <Badge variant="neutral">Pipeline Pending</Badge>;
    case "ANALYSIS_ENGINE_UNAVAILABLE":
      return <Badge variant="warning">Engine Unavailable</Badge>;
    case "FAILED":
      return <Badge variant="danger">Failed</Badge>;
    case "REGISTERED":
    default:
      return <Badge variant="neutral">Registered</Badge>;
  }
}

export function IngestionStatusBadge({
  status,
}: {
  status: IngestionStatus | null | undefined;
}) {
  switch (status) {
    case "CLONED":
      return <Badge variant="success">Cloned</Badge>;
    case "IN_PROGRESS":
      return <Badge variant="blue">In Progress</Badge>;
    case "FAILED":
      return <Badge variant="danger">Failed</Badge>;
    case "PENDING":
    default:
      return <Badge variant="neutral">Pending</Badge>;
  }
}
