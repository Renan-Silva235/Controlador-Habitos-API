package com.habito_controle.Auth.service;

import com.habito_controle.Auth.entity.VerificationCode;
import com.habito_controle.Auth.repository.VerificationCodeRepository;
import com.habito_controle.Common.enums.VerificationCodeType;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.BusinessException;
import com.habito_controle.Exceptions.TooManyAttemptsException;
import com.habito_controle.User.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationCodeServiceTest {

    @Mock
    private VerificationCodeRepository verificationCodeRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private VerificationCodeService verificationCodeService;

    @Test
    @DisplayName("Deve gerar código de 6 dígitos, salvar hash e retornar o código puro quando não há código ativo.")
    void shouldGenerateCodeSuccessfully() {
        User user = new User();
        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded_code");

        String code = verificationCodeService.generateCode(user, VerificationCodeType.EMAIL_VERIFICATION);

        assertNotNull(code);
        assertEquals(6, code.length());
        assertTrue(code.matches("\\d{6}"));

        verify(verificationCodeRepository, times(1))
                .findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION);
        verify(passwordEncoder, times(1)).encode(code);
        verify(verificationCodeRepository, times(1)).save(any(VerificationCode.class));
    }

    @Test
    @DisplayName("Deve desativar código anterior ativo ao gerar um novo código.")
    void shouldDeactivatePreviousActiveCodeWhenGeneratingNewOne() {
        User user = new User();

        VerificationCode previousCode = new VerificationCode();
        previousCode.setActive(true);

        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(previousCode));
        when(passwordEncoder.encode(anyString())).thenReturn("encoded_code");

        String newCode = verificationCodeService.generateCode(user, VerificationCodeType.EMAIL_VERIFICATION);

        assertNotNull(newCode);
        assertFalse(previousCode.isActive());

        verify(verificationCodeRepository, times(1)).save(previousCode);
        verify(verificationCodeRepository, times(1)).save(argThat(code -> code != previousCode));
    }

    @Test
    @DisplayName("Deve validar código válido, desativá-lo e salvar quando estiver dentro do prazo e sem exceder tentativas.")
    void shouldValidateCodeSuccessfully() {
        User user = new User();
        String plainCode = "123456";

        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setActive(true);
        verificationCode.setAttempts(0);
        verificationCode.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        verificationCode.setCodeHash("encoded_123456");

        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(verificationCode));
        when(passwordEncoder.matches(plainCode, "encoded_123456")).thenReturn(true);

        assertDoesNotThrow(() ->
                verificationCodeService.validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, plainCode)
        );

        assertFalse(verificationCode.isActive());
        verify(verificationCodeRepository, times(1)).save(verificationCode);
    }

    @Test
    @DisplayName("Deve lançar BusinessException com INVALID_CODE quando não existir código ativo.")
    void shouldThrowInvalidCodeWhenNoActiveCodeExists() {
        User user = new User();
        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
                verificationCodeService.validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "123456")
        );

        assertEquals(Codes.INVALID_CODE, exception.getCode());
        verify(verificationCodeRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Deve desativar, salvar e lançar BusinessException com EXPIRED_CODE quando o código estiver expirado.")
    void shouldThrowExpiredCodeWhenCodeIsExpired() {
        User user = new User();

        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setActive(true);
        verificationCode.setAttempts(0);
        verificationCode.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        verificationCode.setCodeHash("encoded_123456");

        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(verificationCode));

        BusinessException exception = assertThrows(BusinessException.class, () ->
                verificationCodeService.validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "123456")
        );

        assertEquals(Codes.EXPIRED_CODE, exception.getCode());
        assertFalse(verificationCode.isActive());
        verify(verificationCodeRepository, times(1)).save(verificationCode);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Deve desativar, salvar e lançar TooManyAttemptsException quando atingir o limite máximo de tentativas.")
    void shouldThrowTooManyAttemptsWhenMaxAttemptsReached() {
        User user = new User();

        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setActive(true);
        verificationCode.setAttempts(5);
        verificationCode.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        verificationCode.setCodeHash("encoded_123456");

        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(verificationCode));

        TooManyAttemptsException exception = assertThrows(TooManyAttemptsException.class, () ->
                verificationCodeService.validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "123456")
        );

        assertEquals(Codes.TOO_MANY_ATTEMPTS, exception.getCode());
        assertFalse(verificationCode.isActive());
        verify(verificationCodeRepository, times(1)).save(verificationCode);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Deve incrementar tentativas, salvar e lançar BusinessException com INVALID_CODE quando o código não corresponder ao hash.")
    void shouldIncrementAttemptsAndThrowInvalidCodeWhenCodeDoesNotMatch() {
        User user = new User();

        VerificationCode verificationCode = new VerificationCode();
        verificationCode.setActive(true);
        verificationCode.setAttempts(2);
        verificationCode.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        verificationCode.setCodeHash("encoded_123456");

        when(verificationCodeRepository.findByUserAndTypeAndActiveTrue(user, VerificationCodeType.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(verificationCode));
        when(passwordEncoder.matches("999999", "encoded_123456")).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class, () ->
                verificationCodeService.validateCode(user, VerificationCodeType.EMAIL_VERIFICATION, "999999")
        );

        assertEquals(Codes.INVALID_CODE, exception.getCode());
        assertEquals(3, verificationCode.getAttempts());
        assertTrue(verificationCode.isActive());
        verify(verificationCodeRepository, times(1)).save(verificationCode);
    }
}