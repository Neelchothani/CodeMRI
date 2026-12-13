package com.codemri.api.dto;

import java.util.UUID;

public record UnresolvedDependencyItemDto(
        UUID id,
        UUID sourceFileId,
        String sourceFilePath,
        String sourceModule,
        String importedSymbol,
        String rawStatement,
        String language,
        String dependencyType,
        String reason,
        int lineNumber
) {
}
