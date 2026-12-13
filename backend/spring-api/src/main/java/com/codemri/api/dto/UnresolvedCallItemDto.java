package com.codemri.api.dto;

import java.util.UUID;

public record UnresolvedCallItemDto(
        UUID id,
        UUID callerFileId,
        String callerFilePath,
        String callerFunction,
        String calleeExpression,
        String callType,
        String reason,
        int lineNumber
) {
}
