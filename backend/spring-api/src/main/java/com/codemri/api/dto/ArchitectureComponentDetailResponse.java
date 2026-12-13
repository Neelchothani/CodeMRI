package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record ArchitectureComponentDetailResponse(
        UUID repositoryId,
        UUID analysisRunId,
        UUID id,
        String componentName,
        String componentType,
        double confidence,
        List<String> supportingEvidence,
        List<ComponentModuleDto> modules,
        List<ComponentFileRefDto> files,
        List<String> dependsOnComponents,
        List<String> dependedOnByComponents,
        int fanIn,
        int fanOut,
        int internalDependencyCount,
        int externalDependencyCount,
        int unresolvedDependencyCount,
        int couplingBetweenComponents,
        double structuralCentrality,
        boolean circular
) {
    public record ComponentModuleDto(
            String moduleName,
            List<ComponentFileRefDto> files
    ) {
    }

    public record ComponentFileRefDto(
            UUID fileId,
            String filePath,
            String moduleName,
            String language
    ) {
    }
}
