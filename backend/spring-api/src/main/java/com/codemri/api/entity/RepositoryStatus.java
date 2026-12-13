package com.codemri.api.entity;

public enum RepositoryStatus {
    REGISTERED,
    ANALYSING,
    INGESTED,
    ANALYSED,
    PARTIAL,
    PIPELINE_NOT_IMPLEMENTED,
    ANALYSIS_ENGINE_UNAVAILABLE,
    COMPLETED,
    FAILED
}
