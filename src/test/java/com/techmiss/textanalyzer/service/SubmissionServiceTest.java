package com.techmiss.textanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.techmiss.textanalyzer.entity.Submission;
import com.techmiss.textanalyzer.entity.User;
import com.techmiss.textanalyzer.exception.AppException;
import com.techmiss.textanalyzer.repository.SubmissionRepository;
import com.techmiss.textanalyzer.repository.UserRepository;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private SubmissionRepository submissionRepository;

    @Mock
    private GeminiAnalysisService geminiAnalysisService;

    private SubmissionService submissionService;

    @BeforeEach
    void setUp() {
        submissionService = new SubmissionService(userRepository, submissionRepository, geminiAnalysisService);
    }

    @Test
    void acceptsTenTextsAtBothWordCountBoundaries() {
        List<String> texts = List.of(
                words(150), words(250), words(150), words(250), words(200),
                words(200), words(200), words(200), words(200), words(200)
        );
        User user = new User("reader@example.com", "hashed-password");
        when(userRepository.findByEmail("reader@example.com")).thenReturn(Optional.of(user));
        when(geminiAnalysisService.analyze(texts))
                .thenReturn(new GeminiAnalysisService.AnalysisResult("A short analysis.", 3, "test-model"));
        when(submissionRepository.save(any(Submission.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = submissionService.create("reader@example.com", texts);

        assertEquals(10, result.items().size());
        assertEquals(150, result.items().get(0).wordCount());
        assertEquals(250, result.items().get(1).wordCount());
        assertEquals(3, result.analysis().wordCount());
        verify(geminiAnalysisService).analyze(texts);
    }

    @Test
    void rejectsWrongItemCountAndOutOfRangeTextsBeforeCallingAi() {
        assertThrows(AppException.class,
                () -> submissionService.create("reader@example.com", List.of(words(200))));
        assertThrows(AppException.class,
                () -> submissionService.create("reader@example.com", tenTexts(149)));
        assertThrows(AppException.class,
                () -> submissionService.create("reader@example.com", tenTexts(251)));

        verifyNoInteractions(userRepository, submissionRepository, geminiAnalysisService);
    }

    private List<String> tenTexts(int wordCount) {
        return Collections.nCopies(10, words(wordCount));
    }

    private String words(int wordCount) {
        return String.join(" ", Collections.nCopies(wordCount, "word"));
    }
}
