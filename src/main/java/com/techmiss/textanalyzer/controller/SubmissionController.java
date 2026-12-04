package com.techmiss.textanalyzer.controller;

import com.techmiss.textanalyzer.dto.SubmissionDetailResponse;
import com.techmiss.textanalyzer.dto.SubmissionSummaryResponse;
import com.techmiss.textanalyzer.dto.TextSubmissionRequest;
import com.techmiss.textanalyzer.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/submissions")
@SecurityRequirement(name = "sessionCookie")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit 10 texts and receive a combined AI analysis")
    public SubmissionDetailResponse create(
            @Valid @RequestBody TextSubmissionRequest request,
            Authentication authentication
    ) {
        return submissionService.create(authentication.getName(), request.texts());
    }

    @GetMapping
    @Operation(summary = "List the signed-in user's recent analyses")
    public List<SubmissionSummaryResponse> history(Authentication authentication) {
        return submissionService.history(authentication.getName());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a submission, its 10 texts, and its analysis")
    public SubmissionDetailResponse getById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return submissionService.getById(authentication.getName(), id);
    }
}
