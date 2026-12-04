package com.techmiss.textanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.techmiss.textanalyzer.exception.AppException;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiAnalysisServiceTest {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent?key=test-key";

    private RestClient.Builder restClientBuilder;
    private MockRestServiceServer server;
    private GeminiAnalysisService geminiAnalysisService;

    @BeforeEach
    void setUp() {
        restClientBuilder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com");
        server = MockRestServiceServer.bindTo(restClientBuilder).build();
        geminiAnalysisService = new GeminiAnalysisService(restClientBuilder.build(), "test-key", "test-model");
    }

    @AfterEach
    void verifyRequests() {
        server.verify();
    }

    @Test
    void sendsTextsToConfiguredModelAndEnforcesOneHundredWordLimit() {
        String generated = String.join(" ", Collections.nCopies(108, "insight"));
        String json = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + generated + "\"}]}}]}";

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("first text")))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        GeminiAnalysisService.AnalysisResult result =
                geminiAnalysisService.analyze(List.of("first text", "second text"));

        assertEquals(100, result.wordCount());
        assertEquals(100, WordCounter.count(result.text()));
        assertEquals("test-model", result.modelUsed());
    }

    @Test
    void mapsProviderErrorsToBadGateway() {
        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        AppException exception = assertThrows(
                AppException.class,
                () -> geminiAnalysisService.analyze(List.of("text"))
        );

        assertEquals(org.springframework.http.HttpStatus.BAD_GATEWAY, exception.getStatus());
    }

    @Test
    void rejectsMissingApiKeyBeforeSendingRequest() {
        GeminiAnalysisService unconfiguredService =
                new GeminiAnalysisService(restClientBuilder.build(), "", "test-model");

        AppException exception = assertThrows(
                AppException.class,
                () -> unconfiguredService.analyze(List.of("text"))
        );

        assertEquals(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
    }
}
