package com.codemri.api.entity;

public enum RepositoryStatus {
    REGISTERED,
    ANALYSING,
    INGESTED,
    PIPELINE_NOT_IMPLEMENTED,
    ANALYSIS_ENGINE_UNAVAILABLE,
    COMPLETED,
    FAILED
}
