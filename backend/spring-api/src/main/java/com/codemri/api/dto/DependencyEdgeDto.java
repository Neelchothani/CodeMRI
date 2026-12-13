package com.codemri.api.dto;

import java.util.UUID;

public record DependencyEdgeDto(
        UUID id,
        UUID sourceFileId,
        String sourceFilePath,
        UUID targetFileId,
        String targetIdentifier,
        String importedSymbol,
        String rawStatement,
        String language,
        String dependencyType,
        String resolutionStatus,
        double confidence,
        String evidence,
        int lineNumber
) {
}
