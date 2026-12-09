package com.habito_controle.Auth.service;

import com.habito_controle.Auth.dto.request.LoginDto;
import com.habito_controle.Device.repository.DeviceRepository;
import com.habito_controle.Exceptions.ApiException;
import com.habito_controle.Exceptions.TooManyAttemptsException;
import com.habito_controle.Exceptions.UnauthorizedException;
import com.habito_controle.Security.JwtService;
import com.habito_controle.Session.repository.SessionRepository;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.habito_controle.Auth.dto.response.LoginResponseDto;
import com.habito_controle.Device.entity.Device;
import com.habito_controle.Session.entity.Session;
import com.habito_controle.Auth.dto.request.RefreshTokenDto;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class AuthServiceLoginTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private SessionRepository sessionRepository;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationDays", 30L);
    }

    @InjectMocks
    private AuthService authService;

    @Test
    void login_shouldThrowUnauthorized_whenEmailDoesNotExist() {
        LoginDto loginDto = new LoginDto("naoexiste@email.com", "123456", "Samsung Galaxy", "token-fcm");

        when(userRepository.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> authService.login(loginDto));
    }

    @Test
    void login_shouldThrowUnauthorizedAndIncrementAttempts_whenPasswordIsWrong() {
        LoginDto loginDto = new LoginDto("renan@email.com", "senhaerrada", "Samsung Galaxy", "token-fcm");

        User user = new User();
        user.setPassword("password-hash");
        user.setLoginAttempts(0);

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senhaerrada", "password-hash")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> authService.login(loginDto));

        assertEquals(1, user.getLoginAttempts());
        verify(userRepository).save(user);
    }

    @Test
    void login_shouldThrowTooManyAttemptsAndLockUser_whenFifthWrongPassword() {
        LoginDto loginDto = new LoginDto("renan@email.com", "senhaerrada", "Samsung Galaxy", "token-fcm");

        User user = new User();
        user.setPassword("password-hash");
        user.setLoginAttempts(4);

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senhaerrada", "password-hash")).thenReturn(false);

        assertThrows(TooManyAttemptsException.class, () -> authService.login(loginDto));

        assertNotNull(user.getLockedUntil());
        assertEquals(0, user.getLoginAttempts());
        verify(userRepository).save(user);
    }

    @Test
    void login_shouldThrowTooManyAttempts_whenUserIsStillLocked() {
        LoginDto loginDto = new LoginDto("renan@email.com", "123456", "Samsung Galaxy", "token-fcm");

        User user = new User();
        user.setPassword("password-hash");
        user.setLockedUntil(LocalDateTime.now().plusMinutes(3));

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));

        assertThrows(TooManyAttemptsException.class, () -> authService.login(loginDto));
    }

    @Test
    void login_shouldThrowForbidden_whenEmailIsNotVerified() {
        LoginDto loginDto = new LoginDto("renan@email.com", "123456", "Samsung Galaxy", "token-fcm");

        User user = new User();
        user.setPassword("password-hash");
        user.setEmailVerified(false);

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "password-hash")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () -> authService.login(loginDto));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    @Test
    void login_shouldReturnTokensAndSaveDeviceAndSession_whenCredentialsAreValid() {
        LoginDto loginDto = new LoginDto("renan@email.com", "123456", "Samsung Galaxy", "token-fcm");

        User user = new User();
        user.setPassword("password-hash");
        user.setEmailVerified(true);
        user.setLoginAttempts(2);

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "password-hash")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh-token");
        when(jwtService.hashToken("refresh-token")).thenReturn("refresh-hash");

        LoginResponseDto response = authService.login(loginDto);

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals(0, user.getLoginAttempts());
        verify(deviceRepository).save(any(Device.class));
        verify(sessionRepository).save(any(Session.class));
    }

    @Test
    void refresh_shouldThrowUnauthorized_whenRefreshTokenIsInvalid() {
        RefreshTokenDto refreshTokenDto = new RefreshTokenDto("invalid-token");

        when(jwtService.validateRefreshToken("invalid-token")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> authService.refresh(refreshTokenDto));
    }

    @Test
    void refresh_shouldThrowUnauthorized_whenSessionIsNotFound() {
        RefreshTokenDto refreshTokenDto = new RefreshTokenDto("valid-token");

        when(jwtService.validateRefreshToken("valid-token")).thenReturn(Optional.of(UUID.randomUUID()));
        when(jwtService.hashToken("valid-token")).thenReturn("token-hash");
        when(sessionRepository.findByRefreshTokenHashAndActiveTrue("token-hash")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> authService.refresh(refreshTokenDto));
    }

    @Test
    void refresh_shouldDeactivateSessionAndThrowUnauthorized_whenSessionIsExpired() {
        RefreshTokenDto refreshTokenDto = new RefreshTokenDto("valid-token");

        User user = new User();
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());

        Session session = new Session();
        session.setUser(user);
        session.setExpiresAt(LocalDateTime.now().minusDays(1));

        when(jwtService.validateRefreshToken("valid-token")).thenReturn(Optional.of(user.getId()));
        when(jwtService.hashToken("valid-token")).thenReturn("token-hash");
        when(sessionRepository.findByRefreshTokenHashAndActiveTrue("token-hash")).thenReturn(Optional.of(session));

        assertThrows(UnauthorizedException.class, () -> authService.refresh(refreshTokenDto));

        assertFalse(session.isActive());
        verify(sessionRepository).save(session);
    }

    @Test
    void refresh_shouldReturnNewTokensAndUpdateSession_whenRefreshTokenIsValid() {
        RefreshTokenDto refreshTokenDto = new RefreshTokenDto("valid-token");

        User user = new User();
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());

        Session session = new Session();
        session.setUser(user);
        session.setExpiresAt(LocalDateTime.now().plusDays(10));

        when(jwtService.validateRefreshToken("valid-token")).thenReturn(Optional.of(user.getId()));
        when(jwtService.hashToken("valid-token")).thenReturn("old-hash");
        when(sessionRepository.findByRefreshTokenHashAndActiveTrue("old-hash")).thenReturn(Optional.of(session));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh-token");
        when(jwtService.hashToken("new-refresh-token")).thenReturn("new-hash");

        LoginResponseDto response = authService.refresh(refreshTokenDto);

        assertEquals("new-access-token", response.accessToken());
        assertEquals("new-refresh-token", response.refreshToken());
        assertEquals("new-hash", session.getRefreshTokenHash());
        assertNotNull(session.getLastAccessAt());
        verify(sessionRepository).save(session);
    }

    @Test
    void logout_shouldDeactivateSession_whenSessionExists() {
        RefreshTokenDto refreshTokenDto = new RefreshTokenDto("valid-token");

        Session session = new Session();

        when(jwtService.hashToken("valid-token")).thenReturn("token-hash");
        when(sessionRepository.findByRefreshTokenHashAndActiveTrue("token-hash")).thenReturn(Optional.of(session));

        authService.logout(refreshTokenDto);

        assertFalse(session.isActive());
        verify(sessionRepository).save(session);
    }

    @Test
    void logout_shouldDoNothing_whenSessionDoesNotExist() {
        RefreshTokenDto refreshTokenDto = new RefreshTokenDto("unknown-token");

        when(jwtService.hashToken("unknown-token")).thenReturn("token-hash");
        when(sessionRepository.findByRefreshTokenHashAndActiveTrue("token-hash")).thenReturn(Optional.empty());

        authService.logout(refreshTokenDto);

        verify(sessionRepository, never()).save(any(Session.class));
    }
}