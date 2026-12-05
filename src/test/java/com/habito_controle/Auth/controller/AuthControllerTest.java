package com.habito_controle.Auth.controller;

import com.habito_controle.Auth.dto.request.ResendCodeDto;
import com.habito_controle.Auth.dto.request.VerifyEmailDto;
import com.habito_controle.Auth.service.AuthService;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.BusinessException;
import com.habito_controle.Security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @DisplayName("Deve retornar 400 quando VerifyEmailDto tiver campos inválidos.")
    void shouldReturn400WhenVerifyEmailDtoIsInvalid() throws Exception {
        String invalidJson = """
                {
                    "email": "",
                    "code": ""
                }
                """;

        mockMvc.perform(post("/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("Deve retornar 201 quando VerifyEmailDto for válido.")
    void shouldReturn201WhenVerifyEmailDtoIsValid() throws Exception {
        String validJson = """
                {
                    "email": "renan@email.com",
                    "code": "123456"
                }
                """;

        mockMvc.perform(post("/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andDo(print())
                .andExpect(status().isCreated());

        verify(authService, times(1)).verifyEmail(any(VerifyEmailDto.class));
    }

    @Test
    @DisplayName("Deve chamar authService.verifyEmail e propagar BusinessException quando o código for inválido.")
    void shouldPropagateBusinessExceptionWhenVerifyEmailFails() throws Exception {
        String validJson = """
                {
                    "email": "renan@email.com",
                    "code": "999999"
                }
                """;

        doThrow(new BusinessException(Codes.INVALID_CODE))
                .when(authService).verifyEmail(any(VerifyEmailDto.class));

        mockMvc.perform(post("/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andDo(print());

        verify(authService, times(1)).verifyEmail(any(VerifyEmailDto.class));
    }

    @Test
    @DisplayName("Deve retornar 200 quando ResendCodeDto for válido.")
    void shouldReturn200WhenResendCodeDtoIsValid() throws Exception {
        String validJson = """
                {
                    "email": "renan@email.com"
                }
                """;

        mockMvc.perform(post("/auth/resend-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andDo(print())
                .andExpect(status().isOk());

        verify(authService, times(1)).resendCode(any(ResendCodeDto.class));
    }
}