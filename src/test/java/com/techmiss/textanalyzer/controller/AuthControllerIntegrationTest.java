package com.techmiss.textanalyzer.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.techmiss.textanalyzer.dto.SubmissionDetailResponse;
import com.techmiss.textanalyzer.dto.SubmissionSummaryResponse;
import com.techmiss.textanalyzer.dto.TextSubmissionRequest;
import com.techmiss.textanalyzer.service.GeminiAnalysisService;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:textanalyzer;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "app.cookie.secure=false",
        "app.gemini.api-key="
})
class AuthControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoBean
    private GeminiAnalysisService geminiAnalysisService;

    @Test
    void signupSetsHttpOnlyCookieAndLogoutClearsIt() {
        assertEquals(200, restTemplate.getForEntity("/v3/api-docs", String.class).getStatusCode().value());
        assertEquals(401, restTemplate.getForEntity("/api/submissions", String.class).getStatusCode().value());

        HttpHeaders signupHeaders = new HttpHeaders();
        signupHeaders.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> signupRequest = new HttpEntity<>(
                "{\"email\":\"reader@example.com\",\"password\":\"safe-password-123\"}",
                signupHeaders
        );

        ResponseEntity<String> signup = restTemplate.postForEntity("/api/auth/signup", signupRequest, String.class);
        assertEquals(201, signup.getStatusCode().value());
        String setCookie = signup.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Strict"));
        String cookie = setCookie.split(";", 2)[0];

        HttpHeaders authenticatedHeaders = new HttpHeaders();
        authenticatedHeaders.add(HttpHeaders.COOKIE, cookie);
        ResponseEntity<String> currentUser = restTemplate.exchange(
                "/api/auth/me",
                HttpMethod.GET,
                new HttpEntity<>(authenticatedHeaders),
                String.class
        );
        assertEquals(200, currentUser.getStatusCode().value());
        assertTrue(currentUser.getBody().contains("reader@example.com"));

        String text = String.join(" ", Collections.nCopies(150, "word"));
        List<String> texts = Collections.nCopies(10, text);
        when(geminiAnalysisService.analyze(texts))
                .thenReturn(new GeminiAnalysisService.AnalysisResult("A shared theme emerges.", 4, "test-model"));
        ResponseEntity<SubmissionDetailResponse> submitted = restTemplate.exchange(
                "/api/submissions",
                HttpMethod.POST,
                new HttpEntity<>(new TextSubmissionRequest(texts), authenticatedHeaders),
                SubmissionDetailResponse.class
        );
        assertEquals(201, submitted.getStatusCode().value());
        assertEquals(10, submitted.getBody().items().size());
        assertEquals(4, submitted.getBody().analysis().wordCount());
        Long submissionId = submitted.getBody().id();

        ResponseEntity<List<SubmissionSummaryResponse>> history = restTemplate.exchange(
                "/api/submissions",
                HttpMethod.GET,
                new HttpEntity<>(authenticatedHeaders),
                new ParameterizedTypeReference<>() {
                }
        );
        assertEquals(200, history.getStatusCode().value());
        assertEquals(1, history.getBody().size());
        assertEquals(submissionId, history.getBody().get(0).id());

        HttpHeaders secondUserHeaders = new HttpHeaders();
        secondUserHeaders.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> secondSignup = restTemplate.postForEntity(
                "/api/auth/signup",
                new HttpEntity<>(
                        "{\"email\":\"another@example.com\",\"password\":\"safe-password-456\"}",
                        secondUserHeaders
                ),
                String.class
        );
        assertEquals(201, secondSignup.getStatusCode().value());
        secondUserHeaders.add(HttpHeaders.COOKIE, secondSignup.getHeaders().getFirst(HttpHeaders.SET_COOKIE)
                .split(";", 2)[0]);
        ResponseEntity<String> otherUserSubmission = restTemplate.exchange(
                "/api/submissions/" + submissionId,
                HttpMethod.GET,
                new HttpEntity<>(secondUserHeaders),
                String.class
        );
        assertEquals(404, otherUserSubmission.getStatusCode().value());

        ResponseEntity<Void> logout = restTemplate.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(authenticatedHeaders),
                Void.class
        );
        assertEquals(204, logout.getStatusCode().value());
        assertTrue(logout.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("Max-Age=0"));
    }
}
