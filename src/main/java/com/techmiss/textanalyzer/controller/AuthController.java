package com.techmiss.textanalyzer.controller;

import com.techmiss.textanalyzer.dto.AuthRequest;
import com.techmiss.textanalyzer.dto.AuthResponse;
import com.techmiss.textanalyzer.entity.User;
import com.techmiss.textanalyzer.security.JwtService;
import com.techmiss.textanalyzer.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final boolean secureCookie;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            @Value("${app.cookie.secure:false}") boolean secureCookie
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/signup")
    @Operation(summary = "Create an account")
    public ResponseEntity<AuthResponse> signup(
            @Valid @RequestBody AuthRequest request,
            HttpServletResponse response
    ) {
        User user = authService.signup(request.email(), request.password());
        setSessionCookie(response, jwtService.createToken(user.getEmail()), JwtService.TOKEN_LIFETIME);
        return ResponseEntity.status(201).body(new AuthResponse(user.getEmail()));
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in")
    public AuthResponse login(@Valid @RequestBody AuthRequest request, HttpServletResponse response) {
        User user = authService.login(request.email(), request.password());
        setSessionCookie(response, jwtService.createToken(user.getEmail()), JwtService.TOKEN_LIFETIME);
        return new AuthResponse(user.getEmail());
    }

    @PostMapping("/logout")
    @Operation(summary = "Sign out")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        setSessionCookie(response, "", Duration.ZERO);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get the signed-in user")
    public AuthResponse me(Authentication authentication) {
        return new AuthResponse(authentication.getName());
    }

    private void setSessionCookie(HttpServletResponse response, String token, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(JwtService.COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
