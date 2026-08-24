package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.LoginRequestDTO;
import com.foxconn.smtchangeover.dto.LoginResponseDTO;
import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.exceptions.ApiAuthenticationException;
import com.foxconn.smtchangeover.model.Employee;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(noRollbackFor = ApiAuthenticationException.class)
    public LoginResponseDTO login(LoginRequestDTO loginRequestDto) {
        // username in request = matrícula = registrationNumber = PK of tabela users
        User user = userRepository.findByRegistrationNumberCaseSensitive(loginRequestDto.getUsername())
                .orElseThrow(() -> new ApiAuthenticationException("User or password is invalid"));

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new ApiAuthenticationException("Account is blocked due to too many failed login attempts. Please reset your password.", HttpStatus.FORBIDDEN);
        }

        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new ApiAuthenticationException("Account is inactive. Please contact your administrator.");
        }

        if (!passwordEncoder.matches(loginRequestDto.getPassword(), user.getPassword())) {
            if (user.getPassword() == null || user.getPassword().isBlank()) {
                throw new ApiAuthenticationException("User or password is invalid");
            }
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= 3) {
                user.setStatus(UserStatus.BLOCKED);
            }
            userRepository.save(user);
            throw new ApiAuthenticationException("User or password is invalid");
        }

        String jwt = jwtTokenProvider.generateToken(user.getRegistrationNumber());

        Employee employee = user.getEmployee();
        String fullName = employee != null ? employee.getFullName() : user.getRegistrationNumber();
        String email = employee != null ? employee.getCorporateEmail() : null;
        user.setFailedLoginAttempts(0);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        return new LoginResponseDTO(fullName, email, jwt);
    }

    public static boolean isAnonymous() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ||
                !auth.isAuthenticated() ||
                auth instanceof AnonymousAuthenticationToken;
    }

    /**
     * Retorna o registrationNumber (matrícula) do usuário autenticado.
     * Com User como principal, auth.getName() retorna User.getUsername() → registrationNumber.
     */
    public static String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return auth.getName();
        }
        return null;
    }
}
