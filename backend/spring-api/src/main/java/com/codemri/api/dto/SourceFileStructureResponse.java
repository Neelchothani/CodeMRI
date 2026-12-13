package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record SourceFileStructureResponse(
        UUID id,
        UUID analysisRunId,
        String filePath,
        String language,
        int lineCount,
        int codeLines,
        int commentLines,
        boolean hasSyntaxErrors,
        String parseErrorMessage,
        List<CodeElementItem> elements,
        List<FileImportItem> imports,
        List<FileExportItem> exports
) {
    public record CodeElementItem(
            UUID id,
            UUID parentElementId,
            String elementType,
            String name,
            String qualifiedName,
            int startLine,
            int endLine,
            boolean exported
    ) {
    }

    public record FileImportItem(
            UUID id,
            String sourceModule,
            String importedSymbols,
            String importKind,
            String rawStatement,
            int lineNumber
    ) {
    }

    public record FileExportItem(
            UUID id,
            String exportName,
            String exportKind,
            String sourceModule,
            int lineNumber
    ) {
    }
}
