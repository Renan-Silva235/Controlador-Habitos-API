package com.habito_controle.Auth;

import com.habito_controle.TestcontainersConfiguration;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AuthLoginIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void login_shouldReturnTokens_whenCredentialsAreValid() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String body = """
                {
                  "email": "renan@email.com",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void login_shouldReturnUnauthorized_whenPasswordIsWrong() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String body = """
                {
                  "email": "renan@email.com",
                  "password": "senhaerrada",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_shouldReturnForbidden_whenEmailIsNotVerified() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(false);
        userRepository.save(user);

        String body = """
                {
                  "email": "renan@email.com",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_shouldReturnTooManyRequests_afterFiveWrongPasswords() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String body = """
                {
                  "email": "renan@email.com",
                  "password": "senhaerrada",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void refresh_shouldReturnNewTokens_whenRefreshTokenIsValid() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String loginBody = """
                {
                  "email": "renan@email.com",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String refreshToken = JsonPath.read(loginResponse, "$.refreshToken");

        String refreshBody = """
                {
                  "refreshToken": "%s"
                }
                """.formatted(refreshToken);

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void refresh_shouldReturnUnauthorized_whenOldRefreshTokenIsReused() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String loginBody = """
                {
                  "email": "renan@email.com",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String oldRefreshToken = JsonPath.read(loginResponse, "$.refreshToken");

        String refreshBody = """
                {
                  "refreshToken": "%s"
                }
                """.formatted(oldRefreshToken);

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_shouldInvalidateRefreshToken_whenSessionExists() throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail("renan@email.com");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String loginBody = """
                {
                  "email": "renan@email.com",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String accessToken = JsonPath.read(loginResponse, "$.accessToken");
        String refreshToken = JsonPath.read(loginResponse, "$.refreshToken");

        String tokenBody = """
                {
                  "refreshToken": "%s"
                }
                """.formatted(refreshToken);

        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tokenBody))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tokenBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        String body = """
                {
                  "refreshToken": "qualquer-token"
                }
                """;

        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_shouldReturnUnauthorized_whenEmailDoesNotExist() throws Exception {
        String body = """
                {
                  "email": "naoexiste@email.com",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_shouldReturnBadRequest_whenEmailFormatIsInvalid() throws Exception {
        String body = """
                {
                  "email": "email-invalido",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}