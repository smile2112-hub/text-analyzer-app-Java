package com.techmiss.textanalyzer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record TextSubmissionRequest(
        @NotNull @Size(min = 10, max = 10) List<String> texts
) {
}
