package com.codemri.api.dto;

import java.util.List;

public record ArchitectureComponentSummaryDto(
        java.util.UUID id,
        String componentName,
        String componentType,
        double confidence,
        List<String> supportingEvidence,
        int moduleCount,
        int fileCount,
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
}
