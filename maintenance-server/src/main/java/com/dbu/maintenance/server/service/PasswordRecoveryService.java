package com.dbu.maintenance.server.service;

import com.dbu.maintenance.application.dto.Requests.ForgotPasswordRequest;
import com.dbu.maintenance.application.dto.Requests.VerifyResetCodeRequest;
import com.dbu.maintenance.application.dto.Requests.ResetPasswordRequest;
import com.dbu.maintenance.server.persistence.PasswordResetCodeEntity;
import com.dbu.maintenance.server.persistence.PasswordResetCodeRepository;
import com.dbu.maintenance.server.persistence.UserEntity;
import com.dbu.maintenance.server.persistence.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional
public class PasswordRecoveryService {

    private static final int CODE_EXPIRY_MINUTES = 10;
    private static final int RESET_TOKEN_EXPIRY_MINUTES = 10;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_FAILED_ATTEMPTS = 5;

    private static final String GENERIC_REQUEST_MESSAGE =
            "If an account exists for that email, a verification code has been sent.";

    private static final String INVALID_CODE_MESSAGE =
            "Verification code is invalid or expired.";

    private final UserRepository users;
    private final PasswordResetCodeRepository resetCodes;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${app.password-recovery.from:}")
    private String fromAddress;

    public PasswordRecoveryService(
            UserRepository users,
            PasswordResetCodeRepository resetCodes,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender
    ) {
        this.users = users;
        this.resetCodes = resetCodes;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
    }

    public Map<String, Object> requestCode(ForgotPasswordRequest request) {
        String email = normalizeEmail(request == null ? null : request.email());

        if (email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please enter your registered email address."
            );
        }

        if (smtpHost == null || smtpHost.isBlank()
                || fromAddress == null || fromAddress.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured. Please contact the system administrator."
            );
        }

        UserEntity user = users.findByEmailIgnoreCase(email)
                .filter(account -> account.active)
                .orElse(null);

        if (user == null) {
            return Map.of("message", GENERIC_REQUEST_MESSAGE);
        }

        Instant now = Instant.now();

        PasswordResetCodeEntity reset = resetCodes
                .findByEmailIgnoreCase(email)
                .orElseGet(PasswordResetCodeEntity::new);

        if (reset.createdAt != null) {
            long secondsSinceLastRequest =
                    Duration.between(reset.createdAt, now).getSeconds();

            if (secondsSinceLastRequest >= 0
                    && secondsSinceLastRequest < RESEND_COOLDOWN_SECONDS) {
                return Map.of("message", GENERIC_REQUEST_MESSAGE);
            }
        }

        String code = String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        reset.email = email;
        reset.codeHash = passwordEncoder.encode(code);
        reset.resetTokenHash = null;
        reset.createdAt = now;
        reset.expiresAt = now.plusSeconds(CODE_EXPIRY_MINUTES * 60L);
        reset.failedAttempts = 0;
        reset.verified = false;
        reset.used = false;

        resetCodes.save(reset);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(user.email);
        message.setSubject("Campus Maintenance - Password Recovery");
        message.setText(
                "Hello " + user.fullName + ",\n\n"
                + "We received a request to reset your Campus Maintenance account password.\n\n"
                + "Your verification code is: " + code + "\n\n"
                + "This code expires in " + CODE_EXPIRY_MINUTES + " minutes "
                + "and can only be used once.\n\n"
                + "If you did not request this, you can ignore this email.\n\n"
                + "Campus Maintenance Support"
        );

        mailSender.send(message);

        return Map.of("message", GENERIC_REQUEST_MESSAGE);
    }

    public Map<String, Object> verifyCode(VerifyResetCodeRequest request) {
        String email = normalizeEmail(request == null ? null : request.email());
        String code = request == null || request.code() == null
                ? ""
                : request.code().trim();

        if (email.isBlank() || !code.matches("\\d{6}")) {
            return Map.of("message", INVALID_CODE_MESSAGE);
        }

        PasswordResetCodeEntity reset = resetCodes
                .findByEmailIgnoreCase(email)
                .orElse(null);

        Instant now = Instant.now();

        if (reset == null
                || reset.used
                || reset.verified
                || reset.failedAttempts >= MAX_FAILED_ATTEMPTS
                || reset.expiresAt == null
                || !reset.expiresAt.isAfter(now)) {
            return Map.of("message", INVALID_CODE_MESSAGE);
        }

        if (!passwordEncoder.matches(code, reset.codeHash)) {
            reset.failedAttempts++;

            if (reset.failedAttempts >= MAX_FAILED_ATTEMPTS) {
                reset.expiresAt = now;
            }

            resetCodes.save(reset);
            return Map.of("message", INVALID_CODE_MESSAGE);
        }

        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);

        String resetToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tokenBytes);

        reset.verified = true;
        reset.resetTokenHash = passwordEncoder.encode(resetToken);
        reset.expiresAt = now.plusSeconds(RESET_TOKEN_EXPIRY_MINUTES * 60L);

        resetCodes.save(reset);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Verification successful. You may now reset your password.");
        response.put("resetToken", resetToken);

        return response;
    }

    public Map<String, Object> resetPassword(ResetPasswordRequest request) {
        String email = normalizeEmail(request == null ? null : request.email());
        String resetToken = request == null || request.resetToken() == null
                ? ""
                : request.resetToken().trim();
        String newPassword = request == null || request.newPassword() == null
                ? ""
                : request.newPassword();

        if (email.isBlank() || resetToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password reset verification is invalid or expired."
            );
        }

        int passwordBytes = newPassword.getBytes(StandardCharsets.UTF_8).length;

        if (newPassword.length() < 8 || passwordBytes > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters and be no longer than 72 UTF-8 bytes."
            );
        }

        PasswordResetCodeEntity reset = resetCodes
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Password reset verification is invalid or expired."
                ));

        Instant now = Instant.now();

        if (!reset.verified
                || reset.used
                || reset.resetTokenHash == null
                || reset.expiresAt == null
                || !reset.expiresAt.isAfter(now)
                || !passwordEncoder.matches(resetToken, reset.resetTokenHash)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password reset verification is invalid or expired."
            );
        }

        UserEntity user = users.findByEmailIgnoreCase(email)
                .filter(account -> account.active)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Password reset verification is invalid or expired."
                ));

        user.passwordHash = passwordEncoder.encode(newPassword);
        users.save(user);

        reset.used = true;
        reset.resetTokenHash = null;
        reset.codeHash = "";
        resetCodes.save(reset);

        return Map.of("message", "Your password has been reset successfully. You can now sign in.");
    }

    private String normalizeEmail(String email) {
        return email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);
    }
}