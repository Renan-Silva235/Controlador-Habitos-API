package com.habito_controle.DailyLog;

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

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import java.time.YearMonth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DailyLogIntegrationTest {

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

    private String createUserAndGetAccessToken(String email) throws Exception {
        User user = new User();
        user.setName("Renan Silva");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String loginBody = """
                {
                  "email": "%s",
                  "password": "123456",
                  "deviceName": "Samsung Galaxy",
                  "notificationToken": "token-fcm"
                }
                """.formatted(email);

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(loginResponse, "$.accessToken");
    }

    private String createHabitAndGetId(String accessToken) throws Exception {
        String response = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Redes sociais"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.id");
    }

    @Test
    void create_shouldReturnCreatedLog_whenRequestIsValid() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String body = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.date").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.status").value("TRANQUILO"));
    }

    @Test
    void create_shouldReturnUnprocessableEntity_whenDateIsInTheFuture() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String body = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void create_shouldReturnConflict_whenLogAlreadyExistsForDate() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String body = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void create_shouldReturnUnprocessableEntity_whenHabitIsArchived() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        String body = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void create_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = createUserAndGetAccessToken("renan@email.com");
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");
        String habitId = createHabitAndGetId(accessTokenA);

        String body = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessTokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        String body = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/habits/" + UUID.randomUUID() + "/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_shouldReturnBadRequest_whenStatusIsInvalid() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String body = """
                {
                  "date": "%s",
                  "status": "INVALIDO"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_shouldChangeStatusOnly_whenRequestIsValid() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String createBody = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        String createResponse = mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String logId = JsonPath.read(createResponse, "$.id");

        String updateBody = """
                {
                  "status": "RECAIDA"
                }
                """;

        mockMvc.perform(put("/habits/" + habitId + "/logs/" + logId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(logId))
                .andExpect(jsonPath("$.date").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.status").value("RECAIDA"));
    }

    @Test
    void update_shouldReturnUnprocessableEntity_whenHabitIsArchived() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String createBody = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        String createResponse = mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String logId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        String updateBody = """
                {
                  "status": "RECAIDA"
                }
                """;

        mockMvc.perform(put("/habits/" + habitId + "/logs/" + logId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void update_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = createUserAndGetAccessToken("renan@email.com");
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");
        String habitId = createHabitAndGetId(accessTokenA);

        String createBody = """
                {
                  "date": "%s",
                  "status": "TRANQUILO"
                }
                """.formatted(LocalDate.now());

        String createResponse = mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String logId = JsonPath.read(createResponse, "$.id");

        String updateBody = """
                {
                  "status": "RECAIDA"
                }
                """;

        mockMvc.perform(put("/habits/" + habitId + "/logs/" + logId)
                        .header("Authorization", "Bearer " + accessTokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_shouldReturnNotFound_whenLogDoesNotExist() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        String updateBody = """
                {
                  "status": "RECAIDA"
                }
                """;

        mockMvc.perform(put("/habits/" + habitId + "/logs/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        String updateBody = """
                {
                  "status": "RECAIDA"
                }
                """;

        mockMvc.perform(put("/habits/" + UUID.randomUUID() + "/logs/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listByMonth_shouldReturnOnlyLogsFromRequestedMonth_inDateOrder() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        LocalDate today = LocalDate.now();

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "%s",
                                  "status": "TRANQUILO"
                                }
                                """.formatted(today)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/habits/" + habitId + "/logs")
                        .param("month", YearMonth.from(today).toString())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].date").value(today.toString()))
                .andExpect(jsonPath("$[0].status").value("TRANQUILO"));

        mockMvc.perform(get("/habits/" + habitId + "/logs")
                        .param("month", YearMonth.from(today).minusMonths(1).toString())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listByMonth_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = createUserAndGetAccessToken("renan@email.com");
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");
        String habitId = createHabitAndGetId(accessTokenA);

        mockMvc.perform(get("/habits/" + habitId + "/logs")
                        .param("month", YearMonth.now().toString())
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void listByMonth_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits/" + UUID.randomUUID() + "/logs")
                        .param("month", YearMonth.now().toString()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listByMonth_shouldReturnBadRequest_whenMonthIsMissing() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(get("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isBadRequest());
    }
}