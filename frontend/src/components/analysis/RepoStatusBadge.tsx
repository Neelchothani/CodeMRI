import React from "react";
import { RepositoryStatus } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";

export function RepoStatusBadge({ status }: { status: RepositoryStatus }) {
  switch (status) {
    case "COMPLETED":
      return <Badge variant="success">Completed</Badge>;
    case "ANALYSING":
      return <Badge variant="blue">Analysing</Badge>;
    case "PIPELINE_NOT_IMPLEMENTED":
      return <Badge variant="cyan">Pipeline Not Implemented</Badge>;
    case "ANALYSIS_ENGINE_UNAVAILABLE":
      return <Badge variant="warning">Engine Unavailable</Badge>;
    case "FAILED":
      return <Badge variant="danger">Failed</Badge>;
    case "REGISTERED":
    default:
      return <Badge variant="neutral">Registered</Badge>;
  }
}
