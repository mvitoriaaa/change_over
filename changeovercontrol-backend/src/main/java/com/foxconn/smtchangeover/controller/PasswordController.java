package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IPasswordController;
import com.foxconn.smtchangeover.dto.PasswordDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.FirstAccessRequiredException;
import com.foxconn.smtchangeover.exceptions.RateLimitException;
import com.foxconn.smtchangeover.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/auth/password")
@RequiredArgsConstructor
public class PasswordController implements IPasswordController {

    private final PasswordService passwordService;

    @GetMapping("/validate/{token}")
    public ResponseEntity<Void> validateToken(@PathVariable String token) {
        String redirectUrl;
        try {
            redirectUrl = passwordService.validateTokenAndGetRedirectUrl(token);
        } catch (Exception e) {
            redirectUrl = passwordService.getFrontendUrl() + "/invalid-link?context=password";
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(redirectUrl))
                .build();
    }

    @PostMapping("/define")
    public ResponseEntity<Void> definePassword(@Valid @RequestBody PasswordDTO.DefineRequest request) {
        passwordService.definePassword(request.getToken(), request.getPassword());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/forgot")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody PasswordDTO.ForgotRequest request) {
        try {
            passwordService.sendForgotPasswordEmail(request.getRegistrationNumber());
        } catch (RateLimitException | EntityNotFoundException | FirstAccessRequiredException e) {
            throw e;
        } catch (Exception e) {
            // silently ignore to prevent user enumeration
        }
        return ResponseEntity.ok().build();
    }
}
