package com.codemri.api.dto;

import java.util.UUID;

public record SourceFileSummaryResponse(
        UUID id,
        String filePath,
        String language,
        int lineCount,
        int codeLines,
        int commentLines,
        int functionCount,
        int classCount,
        int importCount,
        int exportCount,
        boolean hasSyntaxErrors,
        String parseErrorMessage
) {
}
