package com.codemri.api.dto;

public record AnalysisEngineCallResult(
        Outcome outcome,
        AnalysisEngineResponse response,
        int httpStatus,
        String errorMessage
) {
    public enum Outcome {
        SUCCESS,
        UNREACHABLE,
        FAILED
    }

    public static AnalysisEngineCallResult success(AnalysisEngineResponse response) {
        return new AnalysisEngineCallResult(Outcome.SUCCESS, response, 200, null);
    }

    public static AnalysisEngineCallResult unreachable(String message) {
        return new AnalysisEngineCallResult(Outcome.UNREACHABLE, null, 503, message);
    }

    public static AnalysisEngineCallResult failed(int httpStatus, String message) {
        return new AnalysisEngineCallResult(Outcome.FAILED, null, httpStatus, message);
    }
}
