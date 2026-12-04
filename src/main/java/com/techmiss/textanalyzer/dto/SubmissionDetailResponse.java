package com.techmiss.textanalyzer.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record SubmissionDetailResponse(
        Long id,
        OffsetDateTime createdAt,
        List<ItemResponse> items,
        AnalysisResponse analysis
) {
    public record ItemResponse(int position, String content, int wordCount) {
    }

    public record AnalysisResponse(
            String text,
            int wordCount,
            String modelUsed,
            OffsetDateTime createdAt
    ) {
    }
}
