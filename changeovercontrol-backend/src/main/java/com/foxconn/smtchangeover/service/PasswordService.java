package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.MailLangContentDTO;
import com.foxconn.smtchangeover.enums.TokenType;
import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.FirstAccessRequiredException;
import com.foxconn.smtchangeover.exceptions.RateLimitException;
import com.foxconn.smtchangeover.model.Employee;
import com.foxconn.smtchangeover.model.PasswordResetToken;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.EmployeeRepository;
import com.foxconn.smtchangeover.repository.PasswordResetTokenRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final Environment environment;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    @Getter
    @Value("${app.frontend-url}")
    private String frontendUrl;

    private static final List<String> BLACKLISTED_PASSWORDS = List.of(
            "senha123", "password123", "abcd1234", "qwerty123",
            "1234abcd", "admin123", "foxconn123", "producao1",
            "setup123", "manutencao1", "123456789"
    );

    // -------------------------------------------------------------------------
    // Async email triggers
    // -------------------------------------------------------------------------

    @Async
    @Transactional
    public void sendRegistrationEmailAsync(String registrationNumber) {
        try {
            sendRegistrationEmail(registrationNumber);
        } catch (Exception e) {
            log.error("Failed to send registration email to {}: {}", registrationNumber, e.getMessage());
        }
    }

    @Transactional
    public void sendRegistrationEmail(String registrationNumber) {
        Employee employee = employeeRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + registrationNumber));

        tokenRepository.invalidateAllByRegistrationNumberAndType(registrationNumber, TokenType.REGISTRATION);
        PasswordResetToken token = createToken(registrationNumber, TokenType.REGISTRATION);

        String link = baseUrl + "/api/auth/password/validate/" + token.getToken();
        if (isDevProfile()) {
            log.info("[DEV] Magic link de registro para {}: {}", registrationNumber, link);
        }

        MailLangContentDTO ptContent = buildRegistrationDTO("pt", employee.getFullName(), link);
        MailLangContentDTO enContent = buildRegistrationDTO("en", employee.getFullName(), link);

        try {
            mailService.sendTemplateEmail(
                    employee.getCorporateEmail(),
                    String.format("%s – Cadastro / Registration", emailSubjectPrefix),
                    ptContent,
                    enContent,
                    Optional.of(link)
            );
        } catch (Exception e) {
            log.error("Failed to send registration email to {}: {}", registrationNumber, e.getMessage());
            if (!isDevProfile()) {
                tokenRepository.delete(token);
                throw e;
            }
        }
    }

    // -------------------------------------------------------------------------
    // Forgot password
    // -------------------------------------------------------------------------

    @Transactional
    public void sendForgotPasswordEmail(String registrationNumber) {
        // Validation calls
        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));

        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new FirstAccessRequiredException("Cadastre sua primeira senha via link recebido no e-mail ou contate o admin.");
        }

        Employee employee = employeeRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + registrationNumber));

        tokenRepository.findTopByRegistrationNumberAndTokenTypeOrderByCreatedAtDesc(registrationNumber, TokenType.RESET_PASSWORD)
                .ifPresent(last -> {
                    if (last.getCreatedAt().plusMinutes(1).isAfter(LocalDateTime.now())) {
                        throw new RateLimitException("Aguarde 1 minuto antes de solicitar um novo link de recuperação.");
                    }
                });

        tokenRepository.invalidateAllByRegistrationNumberAndType(registrationNumber, TokenType.RESET_PASSWORD);
        PasswordResetToken token = createToken(registrationNumber, TokenType.RESET_PASSWORD);

        String link = baseUrl + "/api/auth/password/validate/" + token.getToken();
        if (isDevProfile()) {
            log.info("[DEV] Magic link for password recovery for {}: {}", registrationNumber, link);
        }

        // Build DTOs for PT and EN
        MailLangContentDTO ptContent = buildForgotPasswordDTO("pt", employee.getFullName(), link);
        MailLangContentDTO enContent = buildForgotPasswordDTO("en", employee.getFullName(), link);

        try {
            mailService.sendTemplateEmail(
                    employee.getCorporateEmail(),
                    String.format("%s – Recuperação de Senha / Password Recovery", emailSubjectPrefix),
                    ptContent,
                    enContent,
                    Optional.of(link)
            );
        } catch (Exception e) {
            log.error("Failed to send forgot-password email to {}: {}", registrationNumber, e.getMessage());
            if (!isDevProfile()) {
                throw e;
            }
        }
    }

    // -------------------------------------------------------------------------
    // Token validation (magic link click)
    // -------------------------------------------------------------------------

    public String validateTokenAndGetRedirectUrl(String tokenValue) {
        Optional<PasswordResetToken> tokenOpt = tokenRepository.findByToken(tokenValue);

        // If token not found, redirect to invalid-link without context info
        if (tokenOpt.isEmpty()) {
            return frontendUrl + "/invalid-link?context=unknown";
        }

        PasswordResetToken token = tokenOpt.get();

        // If token is found (valid or invalid state), use type to determine context
        String contextType = switch (token.getTokenType()) {
            case REGISTRATION -> "signup";
            case RESET_PASSWORD -> "reset-password";
        };

        // Check validity
        if (token.isUsed()) {
            return frontendUrl + "/invalid-link?context=" + contextType;
        }
        if (token.isExpired()) {
            return frontendUrl + "/invalid-link?context=" + contextType;
        }

        // Token is valid - redirect to appropriate form with token
        return switch (token.getTokenType()) {
            case REGISTRATION -> frontendUrl + "/signup?token=" + tokenValue;
            case RESET_PASSWORD -> frontendUrl + "/reset-password?token=" + tokenValue;
        };
    }

    // -------------------------------------------------------------------------
    // Define / reset password
    // -------------------------------------------------------------------------

    @Transactional
    public void definePassword(String tokenValue, String newPassword) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid token."));

        if (token.isUsed()) {
            throw new IllegalArgumentException("This link has already been used.");
        }
        if (token.isExpired()) {
            throw new IllegalArgumentException("This link has expired.");
        }

        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        String registrationNumber = token.getRegistrationNumber();

        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));

        Employee employee = employeeRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + registrationNumber));

        validatePassword(newPassword, employee.getCorporateEmail());

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        if (user.getStatus() == UserStatus.BLOCKED) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);

        token.setUsed(true);
        tokenRepository.save(token);

        sendPasswordChangedConfirmationEmail(registrationNumber, token.getTokenType());
    }

    // -------------------------------------------------------------------------
    // Manual resend
    // -------------------------------------------------------------------------

    @Transactional
    public void resendRegistrationEmail(String registrationNumber) {
        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));

        if (user.getPasswordHash() != null && !user.getPasswordHash().isBlank()) {
            throw new IllegalStateException("User already has a password set. Use the forgot-password flow instead.");
        }

        sendRegistrationEmail(registrationNumber);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void validatePassword(String password, String email) {
        if (password.chars().noneMatch(Character::isDigit)) {
            throw new IllegalArgumentException("A senha deve conter ao menos um número.");
        }
        if (password.chars().noneMatch(Character::isUpperCase)) {
            throw new IllegalArgumentException("A senha deve conter ao menos uma letra maiúscula.");
        }

        String lower = password.toLowerCase();

        for (String blocked : BLACKLISTED_PASSWORDS) {
            if (lower.contains(blocked)) {
                throw new IllegalArgumentException("This password is too common. Please choose a different one.");
            }
        }

        String lowerEmail = email.toLowerCase();
        String localPart = lowerEmail.contains("@") ? lowerEmail.substring(0, lowerEmail.indexOf('@')) : lowerEmail;

        if (lower.equals(lowerEmail) || lower.contains(localPart)) {
            throw new IllegalArgumentException("Password must not contain sequences from your email address.");
        }

        if (localPart.length() >= 3) {
            for (int i = 0; i <= localPart.length() - 3; i++) {
                String sequence = localPart.substring(i, i + 3);
                if (lower.contains(sequence)) {
                    throw new IllegalArgumentException("Password must not contain sequences from your email address.");
                }
            }
        }
    }

    private boolean isDevProfile() {
        return Arrays.asList(environment.getActiveProfiles()).contains("dev");
    }

    private PasswordResetToken createToken(String registrationNumber, TokenType type) {
        PasswordResetToken token = PasswordResetToken.builder()
                .token(UUID.randomUUID().toString())
                .registrationNumber(registrationNumber)
                .tokenType(type)
                .expiresAt(LocalDateTime.now().plusHours(4)) // Note: adjusted to match the 4 hours text logic
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();
        return tokenRepository.save(token);
    }

    @Async
    protected void sendPasswordChangedConfirmationEmail(String registrationNumber, TokenType tokenType) {
        try {
            Employee employee = employeeRepository.findById(registrationNumber)
                    .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + registrationNumber));

            boolean isFirstTime = tokenType == TokenType.REGISTRATION;

            // Build DTOs for PT and EN
            MailLangContentDTO ptContent = buildPasswordChangedDTO("pt", employee.getFullName(), isFirstTime);
            MailLangContentDTO enContent = buildPasswordChangedDTO("en", employee.getFullName(), isFirstTime);

            String subject = isFirstTime
                    ? String.format("%s – Senha cadastrada com sucesso / Password set successfully", emailSubjectPrefix)
                    : String.format("%s – Senha alterada com sucesso / Password changed successfully", emailSubjectPrefix);

            mailService.sendTemplateEmail(employee.getCorporateEmail(), subject, ptContent, enContent, Optional.empty());
        } catch (Exception e) {
            log.error("Failed to send password confirmation email to {}: {}", registrationNumber, e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // DTO Builders for Thymeleaf Templates
    // -------------------------------------------------------------------------

    private MailLangContentDTO buildRegistrationDTO(String lang, String fullName, String link) {
        String subject = lang.equals("pt") ? String.format("%s - Bem-vindo ao Change Over Control", emailSubjectPrefix) : String.format("%s - Welcome to Change Over Control", emailSubjectPrefix);
        String fallbackMsg = lang.equals("pt") ? "Caso o botão não funcione, copie e cole o endereço abaixo no seu navegador:"
                : "If the button does not work, copy and paste the address below into your browser:";
        
        String body = lang.equals("pt")
                ? "<div style=\"font-size: 20px; font-weight: bold; color: #333333; margin-bottom: 15px; font-family: Arial, sans-serif;\" >Bem-vindo ao Change Over Control</div>"+
                "<p>Olá, <strong>" + fullName + "</strong>!</p>" +
                "<p>Você foi registrado no sistema <strong>Change Over Control</strong>. Para acessá-lo, você precisa cadastrar sua senha.</p>" +
                "<p>Clique no botão abaixo para definir sua senha. O link é válido por <strong>4 horas</strong>.</p>" +
                "<div style='text-align: center; margin: 32px 0;'>" +
                "<a href='" + link + "' style='background-color: #1976d2; color: white; padding: 12px 28px; text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;'>Cadastrar Senha</a>" +
                "</div>" +
                "<p style=\"margin: 0; font-size: 11px; color: #999999;\">" + fallbackMsg + "<br/> <span style=\"word-break: break-all;\">" + link + "</span> </p>" +
                "<p style='color: #888; font-size: 12px;'>Se você não reconhece este e-mail, ignore-o.</p>"
                : "<div style=\"font-size: 20px; font-weight: bold; color: #333333; margin-bottom: 15px; font-family: Arial, sans-serif;\" >Wellcome to Change Over Control</div>"+
                "<p>Hello, <strong>" + fullName + "</strong>!</p>" +
                "<p>You have been registered in the <strong>Change Over Control</strong> system. To access it, you need to set your password.</p>" +
                "<p>Click the button below to set your password. The link is valid for <strong>4 hours</strong>.</p>" +
                "<div style='text-align: center; margin: 32px 0;'>" +
                "<a href='" + link + "' style='background-color: #1976d2; color: white; padding: 12px 28px; text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;'>Set Password</a>" +
                "</div>" +
                "<p style=\"margin: 0; font-size: 11px; color: #999999;\">" + fallbackMsg + "<br/> <span style=\"word-break: break-all;\">" + link + "</span> </p>" +
                "<p style='color: #888; font-size: 12px;'>If you do not recognize this email, please ignore it.</p>";


        return new MailLangContentDTO(subject, body, frontendUrl);
    }

    private MailLangContentDTO buildForgotPasswordDTO(String lang, String fullName, String link) {
        String subject = lang.equals("pt") ? "Recuperação de Senha" : "Password Recovery";
        String fallbackMsg = lang.equals("pt") ? "Caso o botão não funcione, copie e cole o endereço abaixo no seu navegador:"
                : "If the button does not work, copy and paste the address below into your browser:";

        String body = lang.equals("pt")
                ? "<div style=\"font-size: 20px; font-weight: bold; color: #333333; margin-bottom: 15px; font-family: Arial, sans-serif;\" >Recuperação de Senha</div>"+
                "<p>Olá, <strong>" + fullName + "</strong>!</p>" +
                "<p>Caro Colaborador, você solicitou o reset de senha no sistema <strong>Change Over Control</strong>.</p>" +
                "<p>Clique no link abaixo para cadastrar sua nova senha. O link é válido por <strong>4 horas</strong>.</p>" +
                "<div style='text-align: center; margin: 32px 0;'>" +
                "<a href='" + link + "' style='background-color: #1976d2; color: white; padding: 12px 28px; text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;'>Redefinir Senha</a>" +
                "</div>" +
                "<p style=\"margin: 0; font-size: 11px; color: #999999;\">" + fallbackMsg + "<br/> <span style=\"word-break: break-all;\">" + link + "</span> </p>" +
                "<p style='color: #888; font-size: 12px;'>Se você não solicitou a recuperação de senha, ignore este e-mail.</p>"
                : "<div style=\"font-size: 20px; font-weight: bold; color: #333333; margin-bottom: 15px; font-family: Arial, sans-serif;\" >Password Recovery</div>"+
                "<p>Hello, <strong>" + fullName + "</strong>!</p>" +
                "<p>We received a password recovery request for your <strong>Change Over Control</strong> account.</p>" +
                "<p>Click the button below to reset your password. The link is valid for <strong>4 hours</strong>.</p>" +
                "<div style='text-align: center; margin: 32px 0;'>" +
                "<a href='" + link + "' style='background-color: #1976d2; color: white; padding: 12px 28px; text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;'>Reset Password</a>" +
                "</div>" +
                "<p style=\"margin: 0; font-size: 11px; color: #999999;\">" + fallbackMsg + "<br/> <span style=\"word-break: break-all;\">" + link + "</span> </p>" +
                "<p style='color: #888; font-size: 12px; padding-bottom: 0; margin-bottom: 0;'>If you did not request a password recovery, please ignore this email.</p>";

        return new MailLangContentDTO(subject, body, frontendUrl);
    }

    private MailLangContentDTO buildPasswordChangedDTO(String lang, String fullName, boolean isFirstTime) {
        String actionPt = isFirstTime ? "cadastrada" : "alterada";
        String actionEn = isFirstTime ? "set" : "changed";

        String subject = lang.equals("pt") ?
                String.format("%s - Senha %s com sucesso", emailSubjectPrefix, actionEn)
                : String.format("%s - Password %s successfully", emailSubjectPrefix, actionEn);
//        String subject = lang.equals("pt") ? "Senha " + actionPt + " com sucesso" : "Password " + actionEn + " successfully";

        String body = lang.equals("pt")
                ? "<p>Olá, <strong>" + fullName + "</strong>!</p>" +
                "<p>Sua senha no <strong>Change Over Control</strong> foi " + actionPt + " com sucesso.</p>" +
                "<p>Se você não realizou esta ação, entre em contato com o administrador imediatamente.</p>"
                : "<p>Hello, <strong>" + fullName + "</strong>!</p>" +
                "<p>Your password in the <strong>Change Over Control</strong> system was " + actionEn + " successfully.</p>" +
                "<p>If you did not perform this action, please contact the administrator immediately.</p>";

        return new MailLangContentDTO(subject, body, frontendUrl);
    }
}