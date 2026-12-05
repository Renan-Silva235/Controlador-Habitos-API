package com.habito_controle.Auth.service;

import com.habito_controle.Auth.dto.request.ResendCodeDto;
import com.habito_controle.Auth.dto.request.VerifyEmailDto;
import com.habito_controle.Common.enums.VerificationCodeType;
import com.habito_controle.Device.repository.DeviceRepository;
import com.habito_controle.Email.service.EmailService;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.BusinessException;
import com.habito_controle.Security.JwtService;
import com.habito_controle.Session.repository.SessionRepository;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private VerificationCodeService verificationCodeService;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private SessionRepository sessionRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Deve validar o código, marcar emailVerified como true e salvar o usuário.")
    void shouldVerifyEmailSuccessfully() {
        User user = new User();
        user.setEmail("renan@email.com");
        user.setEmailVerified(false);

        VerifyEmailDto dto = new VerifyEmailDto("renan@email.com", "123456");

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        doNothing().when(verificationCodeService)
                .validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "123456");

        assertDoesNotThrow(() -> authService.verifyEmail(dto));

        assertTrue(user.isEmailVerified());
        verify(verificationCodeService, times(1))
                .validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "123456");
        verify(userRepository, times(1)).save(user);
    }

    @Test
    @DisplayName("Deve lançar BusinessException com INVALID_CODE quando o e-mail não for encontrado.")
    void shouldThrowInvalidCodeWhenUserNotFoundOnVerifyEmail() {
        VerifyEmailDto dto = new VerifyEmailDto("naoexiste@email.com", "123456");

        when(userRepository.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
                authService.verifyEmail(dto)
        );

        assertEquals(Codes.INVALID_CODE, exception.getCode());
        verifyNoInteractions(verificationCodeService);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Não deve marcar emailVerified nem salvar usuário quando validateCode lançar exceção.")
    void shouldNotVerifyEmailWhenCodeValidationFails() {
        User user = new User();
        user.setEmail("renan@email.com");
        user.setEmailVerified(false);

        VerifyEmailDto dto = new VerifyEmailDto("renan@email.com", "000000");

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        doThrow(new BusinessException(Codes.INVALID_CODE))
                .when(verificationCodeService)
                .validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "000000");

        BusinessException exception = assertThrows(BusinessException.class, () ->
                authService.verifyEmail(dto)
        );

        assertEquals(Codes.INVALID_CODE, exception.getCode());
        assertFalse(user.isEmailVerified());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve gerar código e enviar e-mail quando o usuário existir e ainda não estiver verificado.")
    void shouldResendCodeWhenUserExistsAndNotVerified() {
        User user = new User();
        user.setEmail("renan@email.com");
        user.setEmailVerified(false);

        ResendCodeDto dto = new ResendCodeDto("renan@email.com");

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));
        when(verificationCodeService.generateCode(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn("654321");

        assertDoesNotThrow(() -> authService.resendCode(dto));

        verify(verificationCodeService, times(1))
                .generateCode(user, VerificationCodeType.EMAIL_VERIFICATION);
        verify(emailService, times(1))
                .sendVerificationCode("renan@email.com", "654321");
    }

    @Test
    @DisplayName("Não deve gerar código nem enviar e-mail quando o usuário não existir no resendCode.")
    void shouldNotResendCodeWhenUserNotFound() {
        ResendCodeDto dto = new ResendCodeDto("naoexiste@email.com");

        when(userRepository.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> authService.resendCode(dto));

        verifyNoInteractions(verificationCodeService, emailService);
    }

    @Test
    @DisplayName("Não deve gerar código nem enviar e-mail quando o e-mail já estiver verificado.")
    void shouldNotResendCodeWhenUserAlreadyVerified() {
        User user = new User();
        user.setEmail("renan@email.com");
        user.setEmailVerified(true);

        ResendCodeDto dto = new ResendCodeDto("renan@email.com");

        when(userRepository.findByEmail("renan@email.com")).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> authService.resendCode(dto));

        verifyNoInteractions(verificationCodeService, emailService);
    }
}