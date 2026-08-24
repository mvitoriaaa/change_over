package com.foxconn.smtchangeover.login;

import com.foxconn.smtchangeover.dto.LoginRequestDTO;
import com.foxconn.smtchangeover.dto.LoginResponseDTO;
import com.foxconn.smtchangeover.exceptions.ApiAuthenticationException;
import com.foxconn.smtchangeover.model.Employee;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.security.JwtTokenProvider;
import com.foxconn.smtchangeover.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private LoginRequestDTO validRequest;
    private User validUser;
    private Employee validEmployee;

    @BeforeEach
    void setUp() {
        validRequest = new LoginRequestDTO("validId", "validPassword");
        
        validEmployee = new Employee();
        validEmployee.setFullName("Valid Name");
        validEmployee.setCorporateEmail("valid@email.com");
        
        validUser = new User();
        validUser.setRegistrationNumber("validId");
        validUser.setPasswordHash("encodedPassword");
        validUser.setEmployee(validEmployee);
    }

    @Test
    void shouldLoginSuccessfully() {
        when(userRepository.findById(validRequest.getUsername())).thenReturn(Optional.of(validUser));
        when(passwordEncoder.matches(validRequest.getPassword(), validUser.getPasswordHash())).thenReturn(true);
        when(jwtTokenProvider.generateToken(validUser.getRegistrationNumber())).thenReturn("mockJwtToken");

        LoginResponseDTO response = authService.login(validRequest);

        assertNotNull(response);
        assertEquals("Valid Name", response.getName());
        assertEquals("valid@email.com", response.getEmail());
        assertEquals("mockJwtToken", response.getToken());
        verify(userRepository).save(validUser);
    }

    @Test
    void shouldThrowApiAuthenticationExceptionWhenCredentialsAreInvalid() {
        when(userRepository.findById(validRequest.getUsername())).thenReturn(Optional.of(validUser));
        when(passwordEncoder.matches(validRequest.getPassword(), validUser.getPasswordHash())).thenReturn(false);

        ApiAuthenticationException exception = assertThrows(
                ApiAuthenticationException.class,
                () -> authService.login(validRequest)
        );
        
        assertEquals("User or password is invalid", exception.getMessage());
    }

    @Test
    void shouldThrowApiAuthenticationExceptionWhenUserNotFound() {
        when(userRepository.findById(validRequest.getUsername())).thenReturn(Optional.empty());

        ApiAuthenticationException exception = assertThrows(
                ApiAuthenticationException.class,
                () -> authService.login(validRequest)
        );
        assertEquals("User or password is invalid", exception.getMessage());
    }

    @Test
    void shouldHandleJwtTokenGenerationFailure() {
        when(userRepository.findById(validRequest.getUsername())).thenReturn(Optional.of(validUser));
        when(passwordEncoder.matches(validRequest.getPassword(), validUser.getPasswordHash())).thenReturn(true);
        when(jwtTokenProvider.generateToken(anyString())).thenThrow(new RuntimeException("JWT generation failed"));

        assertThrows(RuntimeException.class, () -> authService.login(validRequest));
    }


}
