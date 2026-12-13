package com.codemri.api.dto;

import java.time.Instant;
import java.util.UUID;

public record CoChangeResponse(
        UUID id,
        String fileA,
        String fileB,
        int coChangeCount,
        Instant firstSeenAt,
        Instant lastSeenAt
) {
}
