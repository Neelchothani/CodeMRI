package com.codemri.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ReanalyzeRequest(
        @Min(value = 1, message = "historyDepth must be at least 1")
        @Max(value = 5000, message = "historyDepth must not exceed 5000")
        Integer historyDepth,
        Boolean fullHistory
) {
}
