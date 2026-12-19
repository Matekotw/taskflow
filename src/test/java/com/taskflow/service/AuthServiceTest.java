package com.taskflow.service;

import com.taskflow.dto.LoginRequest;
import com.taskflow.dto.LoginResponse;
import com.taskflow.dto.RegisterRequest;
import com.taskflow.dto.UserResponse;
import com.taskflow.entity.User;
import com.taskflow.exception.ConflictException;
import com.taskflow.exception.UnauthorizedException;
import com.taskflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtEncoder jwtEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtEncoder, 60);
    }

    @Test
    void registerSavesUserWithHashedPassword() {
        RegisterRequest request = new RegisterRequest("anna", "anna@example.com", "haslo1234");
        when(userRepository.existsByUsername("anna")).thenReturn(false);
        when(userRepository.existsByEmail("anna@example.com")).thenReturn(false);
        when(passwordEncoder.encode("haslo1234")).thenReturn("zahaszowane-haslo");

        UserResponse response = authService.register(request);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals("zahaszowane-haslo", savedUser.getValue().getPassword());
        assertEquals("anna", response.username());
    }

    @Test
    void registerThrowsWhenUsernameIsTaken() {
        RegisterRequest request = new RegisterRequest("anna", "anna@example.com", "haslo1234");
        when(userRepository.existsByUsername("anna")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginThrowsWhenUserDoesNotExist() {
        when(userRepository.findByUsername("nikt")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("nikt", "haslo1234")));
    }

    @Test
    void loginThrowsWhenPasswordIsWrong() {
        User user = new User("anna", "anna@example.com", "zahaszowane-haslo");
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("zlehaslo", "zahaszowane-haslo")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("anna", "zlehaslo")));
    }

    @Test
    void loginReturnsTokenForCorrectPassword() {
        User user = new User("anna", "anna@example.com", "zahaszowane-haslo");
        ReflectionTestUtils.setField(user, "id", 1L);
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("haslo1234", "zahaszowane-haslo")).thenReturn(true);

        Jwt jwt = Jwt.withTokenValue("token-123").header("alg", "HS256").claim("sub", "1").build();
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);

        LoginResponse response = authService.login(new LoginRequest("anna", "haslo1234"));

        assertEquals("token-123", response.token());
    }
}
