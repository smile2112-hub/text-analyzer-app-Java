package com.techmiss.textanalyzer.service;

import com.techmiss.textanalyzer.entity.User;
import com.techmiss.textanalyzer.exception.AppException;
import com.techmiss.textanalyzer.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User signup(String email, String password) {
        validatePasswordBytes(password);
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new AppException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        return userRepository.save(new User(normalizedEmail, passwordEncoder.encode(password)));
    }

    @Transactional(readOnly = true)
    public User login(String email, String password) {
        validatePasswordBytes(password);
        User user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        return user;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private void validatePasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes.");
        }
    }
}
