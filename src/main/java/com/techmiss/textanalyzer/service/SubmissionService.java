package com.techmiss.textanalyzer.service;

import com.techmiss.textanalyzer.dto.SubmissionDetailResponse;
import com.techmiss.textanalyzer.dto.SubmissionSummaryResponse;
import com.techmiss.textanalyzer.entity.Submission;
import com.techmiss.textanalyzer.entity.SubmissionItem;
import com.techmiss.textanalyzer.entity.User;
import com.techmiss.textanalyzer.exception.AppException;
import com.techmiss.textanalyzer.repository.SubmissionRepository;
import com.techmiss.textanalyzer.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmissionService {

    private static final int MIN_WORDS = 150;
    private static final int MAX_WORDS = 250;
    private static final int MAX_TEXT_CHARACTERS = 12_000;

    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;
    private final GeminiAnalysisService geminiAnalysisService;

    public SubmissionService(
            UserRepository userRepository,
            SubmissionRepository submissionRepository,
            GeminiAnalysisService geminiAnalysisService
    ) {
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.geminiAnalysisService = geminiAnalysisService;
    }

    @Transactional
    public SubmissionDetailResponse create(String email, List<String> texts) {
        List<Integer> wordCounts = validateTexts(texts);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
        GeminiAnalysisService.AnalysisResult analysis = geminiAnalysisService.analyze(texts);

        Submission submission = new Submission(user, texts, wordCounts);
        submission.addAnalysis(analysis.text(), analysis.wordCount(), analysis.modelUsed());
        return toDetail(submissionRepository.save(submission));
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummaryResponse> history(String email) {
        return submissionRepository.findTop25ByUser_EmailOrderByCreatedAtDesc(email).stream()
                .map(submission -> new SubmissionSummaryResponse(
                        submission.getId(),
                        submission.getCreatedAt(),
                        submission.getAnalysis().getAnalysisText(),
                        submission.getAnalysis().getWordCount(),
                        submission.getAnalysis().getModelUsed()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public SubmissionDetailResponse getById(String email, Long id) {
        Submission submission = submissionRepository.findByIdAndUser_Email(id, email)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Submission was not found."));
        return toDetail(submission);
    }

    private List<Integer> validateTexts(List<String> texts) {
        if (texts == null || texts.size() != 10) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Exactly 10 text entries are required.");
        }
        List<Integer> wordCounts = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            String text = texts.get(i);
            int count = WordCounter.count(text);
            if (text == null || text.isBlank()) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Text " + (i + 1) + " is required.");
            }
            if (text.length() > MAX_TEXT_CHARACTERS) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Text " + (i + 1) + " is too long.");
            }
            if (count < MIN_WORDS || count > MAX_WORDS) {
                throw new AppException(
                        HttpStatus.BAD_REQUEST,
                        "Text " + (i + 1) + " must contain between 150 and 250 words; received " + count + "."
                );
            }
            wordCounts.add(count);
        }
        return wordCounts;
    }

    private SubmissionDetailResponse toDetail(Submission submission) {
        List<SubmissionDetailResponse.ItemResponse> items = submission.getItems().stream()
                .map(this::toItemResponse)
                .toList();
        return new SubmissionDetailResponse(
                submission.getId(),
                submission.getCreatedAt(),
                items,
                new SubmissionDetailResponse.AnalysisResponse(
                        submission.getAnalysis().getAnalysisText(),
                        submission.getAnalysis().getWordCount(),
                        submission.getAnalysis().getModelUsed(),
                        submission.getAnalysis().getCreatedAt()
                )
        );
    }

    private SubmissionDetailResponse.ItemResponse toItemResponse(SubmissionItem item) {
        return new SubmissionDetailResponse.ItemResponse(
                item.getPosition(),
                item.getContent(),
                item.getWordCount()
        );
    }
}
