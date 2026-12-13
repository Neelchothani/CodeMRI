package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record FunctionCallsResponse(
        UUID repositoryId,
        UUID analysisRunId,
        int totalResolvedOrExternal,
        int totalUnresolved,
        int resolvedSameFileCount,
        int resolvedCrossFileCount,
        int externalCount,
        List<FunctionCallDto> calls,
        List<UnresolvedCallItemDto> unresolvedCalls
) {
}
