package com.techmiss.textanalyzer.dto;

import java.time.OffsetDateTime;

public record SubmissionSummaryResponse(
        Long id,
        OffsetDateTime createdAt,
        String analysisText,
        int analysisWordCount,
        String modelUsed
) {
}
