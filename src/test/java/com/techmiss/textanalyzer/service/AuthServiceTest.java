package com.techmiss.textanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.techmiss.textanalyzer.entity.User;
import com.techmiss.textanalyzer.exception.AppException;
import com.techmiss.textanalyzer.repository.UserRepository;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder);
    }

    @Test
    void signupNormalizesEmailAndStoresOnlyEncodedPassword() {
        when(userRepository.existsByEmail("reader@example.com")).thenReturn(false);
        when(passwordEncoder.encode("safe-password")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = authService.signup(" Reader@Example.com ", "safe-password");

        assertEquals("reader@example.com", user.getEmail());
        assertEquals("encoded-password", user.getPasswordHash());
        verify(passwordEncoder).encode("safe-password");
    }

    @Test
    void signupRejectsDuplicateEmailWithoutEncodingOrSaving() {
        when(userRepository.existsByEmail("reader@example.com")).thenReturn(true);

        AppException exception = assertThrows(
                AppException.class,
                () -> authService.signup("reader@example.com", "safe-password")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginUsesNormalizedEmailAndPasswordEncoder() {
        User user = new User("reader@example.com", "encoded-password");
        when(userRepository.findByEmail("reader@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("safe-password", "encoded-password")).thenReturn(true);

        assertSame(user, authService.login(" READER@example.com ", "safe-password"));
    }

    @Test
    void loginRejectsIncorrectPassword() {
        when(userRepository.findByEmail("reader@example.com"))
                .thenReturn(Optional.of(new User("reader@example.com", "encoded-password")));
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        AppException exception = assertThrows(
                AppException.class,
                () -> authService.login("reader@example.com", "wrong-password")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
    }

    @Test
    void rejectsPasswordsThatExceedBcryptUtf8Limit() {
        String password = IntStream.range(0, 25)
                .mapToObj(index -> "😀")
                .collect(Collectors.joining());

        AppException exception = assertThrows(
                AppException.class,
                () -> authService.signup("reader@example.com", password)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }
}
