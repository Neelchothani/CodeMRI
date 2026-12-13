package com.codemri.api.dto;

import java.util.UUID;

public record FunctionCallDto(
        UUID id,
        UUID callerFileId,
        String callerFilePath,
        String callerFunction,
        UUID calleeFileId,
        String calleeFilePath,
        String calleeFunction,
        String callType,
        String resolutionStatus,
        double confidence,
        String evidence,
        int lineNumber,
        int callCount
) {
}
