package com.habito_controle.Statistics;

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
import java.time.YearMonth;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class StatisticsIntegrationTest {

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
    void summary_shouldReturnCountsAndStreaks_whenHabitHasLogs() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "%s",
                                  "status": "TRANQUILO"
                                }
                                """.formatted(LocalDate.now())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/habits/" + habitId + "/statistics/summary")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.longestStreak").value(1))
                .andExpect(jsonPath("$.calmCount").value(1))
                .andExpect(jsonPath("$.struggleCount").value(0))
                .andExpect(jsonPath("$.relapseCount").value(0));
    }

    @Test
    void summary_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = createUserAndGetAccessToken("renan@email.com");
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");
        String habitId = createHabitAndGetId(accessTokenA);

        mockMvc.perform(get("/habits/" + habitId + "/statistics/summary")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void summary_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits/" + UUID.randomUUID() + "/statistics/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void summary_shouldReturnZeros_whenHabitHasNoLogs() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(get("/habits/" + habitId + "/statistics/summary")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(0))
                .andExpect(jsonPath("$.longestStreak").value(0))
                .andExpect(jsonPath("$.calmCount").value(0))
                .andExpect(jsonPath("$.struggleCount").value(0))
                .andExpect(jsonPath("$.relapseCount").value(0));
    }

    @Test
    void weekly_shouldReturnWeeksWithCounts_whenMonthIsCurrentMonth() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "%s",
                                  "status": "DIFICULDADE"
                                }
                                """.formatted(LocalDate.now())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/habits/" + habitId + "/statistics/weekly")
                        .param("month", YearMonth.now().toString())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startDate").value(YearMonth.now().atDay(1).toString()))
                .andExpect(jsonPath("$[?(@.struggleCount == 1)]").isNotEmpty());
    }

    @Test
    void weekly_shouldReturnUnprocessableEntity_whenMonthIsInTheFuture() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(get("/habits/" + habitId + "/statistics/weekly")
                        .param("month", YearMonth.now().plusMonths(1).toString())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void weekly_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = createUserAndGetAccessToken("renan@email.com");
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");
        String habitId = createHabitAndGetId(accessTokenA);

        mockMvc.perform(get("/habits/" + habitId + "/statistics/weekly")
                        .param("month", YearMonth.now().toString())
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void weekly_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits/" + UUID.randomUUID() + "/statistics/weekly")
                        .param("month", YearMonth.now().toString()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void monthly_shouldReturnCurrentMonthWithCounts_whenHabitIsNew() throws Exception {
        String accessToken = createUserAndGetAccessToken("renan@email.com");
        String habitId = createHabitAndGetId(accessToken);

        mockMvc.perform(post("/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "%s",
                                  "status": "RECAIDA"
                                }
                                """.formatted(LocalDate.now())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/habits/" + habitId + "/statistics/monthly")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].month").value(YearMonth.now().toString()))
                .andExpect(jsonPath("$[0].relapseCount").value(1))
                .andExpect(jsonPath("$[0].calmCount").value(0));
    }

    @Test
    void monthly_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = createUserAndGetAccessToken("renan@email.com");
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");
        String habitId = createHabitAndGetId(accessTokenA);

        mockMvc.perform(get("/habits/" + habitId + "/statistics/monthly")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void monthly_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits/" + UUID.randomUUID() + "/statistics/monthly"))
                .andExpect(status().isUnauthorized());
    }
}