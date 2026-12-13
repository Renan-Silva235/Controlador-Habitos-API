package com.habito_controle.Habit;

import com.habito_controle.TestcontainersConfiguration;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class HabitIntegrationTest {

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

    private String loginAndGetAccessToken() throws Exception {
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

        return JsonPath.read(loginResponse, "$.accessToken");
    }

    @Test
    void create_shouldReturnCreatedHabit_whenRequestIsValid() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String body = """
                {
                  "name": "Redes sociais"
                }
                """;

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Redes sociais"))
                .andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    void create_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        String body = """
                {
                  "name": "Redes sociais"
                }
                """;

        mockMvc.perform(post("/habits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_shouldReturnBadRequest_whenNameIsBlank() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String body = """
                {
                  "name": "   "
                }
                """;

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_shouldReturnBadRequest_whenNameIsLongerThan100Characters() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String longName = "a".repeat(101);

        String body = """
                {
                  "name": "%s"
                }
                """.formatted(longName);

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_shouldAllowDuplicateNames_forSameUser() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String body = """
                {
                  "name": "Redes sociais"
                }
                """;

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}