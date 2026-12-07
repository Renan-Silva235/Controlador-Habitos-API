package com.habito_controle.User;

import com.habito_controle.Enums.Codes;
import com.habito_controle.GenericDto.ApiResponse;
import com.habito_controle.TestcontainersConfiguration;
import com.habito_controle.User.controller.UserController;
import com.habito_controle.User.dto.request.UserRegisterDto;
import com.habito_controle.User.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class UserRegistrationIntegrationTest {

    @Autowired
    private UserController userController;

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldRegisterUser() {
        UserRegisterDto dto = new UserRegisterDto(
                "Renan Teste",
                "renan.teste@email.com",
                "123456"
        );

        ResponseEntity<ApiResponse<Void>> response = userController.register(dto);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(Codes.REGISTER_SUCCESS, response.getBody().code());
        assertTrue(userRepository.existsByEmail("renan.teste@email.com"));
        userRepository.findByEmail("renan.teste@email.com").ifPresent(userRepository::delete);
    }
}