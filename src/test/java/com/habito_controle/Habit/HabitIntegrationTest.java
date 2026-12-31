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
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import java.time.LocalDate;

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

    private String createUserAndGetAccessToken(String email) throws Exception {
        User user = new User();
        user.setName("Outro Usuario");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setEmailVerified(true);
        userRepository.save(user);

        String loginBody = """
                {
                  "email": "%s",
                  "password": "123456",
                  "deviceName": "Motorola Edge",
                  "notificationToken": "token-fcm-2"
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

    @Test
    void list_shouldReturnUserHabits_inRecentOrderByDefault() throws Exception {
        String accessToken = loginAndGetAccessToken();

        for (String name : new String[]{"Primeiro", "Segundo"}) {
            String body = """
                    {
                      "name": "%s"
                    }
                    """.formatted(name);

            mockMvc.perform(post("/habits")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Segundo"))
                .andExpect(jsonPath("$[1].name").value("Primeiro"));
    }

    @Test
    void list_shouldReturnHabitsInAlphabeticalOrder_whenSortIsAz() throws Exception {
        String accessToken = loginAndGetAccessToken();

        for (String name : new String[]{"Cigarro", "álcool", "Bebida"}) {
            String body = """
                    {
                      "name": "%s"
                    }
                    """.formatted(name);

            mockMvc.perform(post("/habits")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/habits")
                        .param("sort", "az")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("álcool"))
                .andExpect(jsonPath("$[1].name").value("Bebida"))
                .andExpect(jsonPath("$[2].name").value("Cigarro"));
    }

    @Test
    void list_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_shouldNotReturnHabitsFromOtherUsers() throws Exception {
        String accessTokenA = loginAndGetAccessToken();
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");

        String body = """
                {
                  "name": "Habito do A"
                }
                """;

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void findById_shouldReturnHabit_whenHabitBelongsToUser() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String body = """
                {
                  "name": "Redes sociais"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(get("/habits/" + habitId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(habitId))
                .andExpect(jsonPath("$.name").value("Redes sociais"))
                .andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    void findById_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = loginAndGetAccessToken();
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");

        String body = """
                {
                  "name": "Habito do A"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(get("/habits/" + habitId)
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_shouldReturnNotFound_whenHabitDoesNotExist() throws Exception {
        String accessToken = loginAndGetAccessToken();

        mockMvc.perform(get("/habits/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void findById_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits/" + UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void update_shouldChangeNameOnly_whenRequestIsValid() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createBody = """
                {
                  "name": "Nome antigo"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        String createdAtFromDatabase = JsonPath.read(
                mockMvc.perform(get("/habits/" + habitId)
                                .header("Authorization", "Bearer " + accessToken))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.createdAt");

        String updateBody = """
                {
                  "name": "Nome novo"
                }
                """;

        mockMvc.perform(put("/habits/" + habitId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(habitId))
                .andExpect(jsonPath("$.name").value("Nome novo"))
                .andExpect(jsonPath("$.createdAt").value(createdAtFromDatabase))
                .andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    void update_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = loginAndGetAccessToken();
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");

        String createBody = """
                {
                  "name": "Habito do A"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        String updateBody = """
                {
                  "name": "Tentando editar"
                }
                """;

        mockMvc.perform(put("/habits/" + habitId)
                        .header("Authorization", "Bearer " + accessTokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_shouldReturnBadRequest_whenNameIsBlank() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createBody = """
                {
                  "name": "Nome antigo"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        String updateBody = """
                {
                  "name": "   "
                }
                """;

        mockMvc.perform(put("/habits/" + habitId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        String updateBody = """
                {
                  "name": "Nome novo"
                }
                """;

        mockMvc.perform(put("/habits/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void archive_shouldArchiveHabitAndRemoveItFromList_whenHabitBelongsToUser() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createBody = """
                {
                  "name": "Redes sociais"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(habitId))
                .andExpect(jsonPath("$.archived").value(true));

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void archive_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = loginAndGetAccessToken();
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");

        String createBody = """
                {
                  "name": "Habito do A"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void archive_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(post("/habits/" + UUID.randomUUID() + "/archive"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void restore_shouldRestoreHabitAndShowItInList_whenHabitIsArchived() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createBody = """
                {
                  "name": "Redes sociais"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/habits/" + habitId + "/restore")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(habitId))
                .andExpect(jsonPath("$.archived").value(false));

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(habitId));
    }

    @Test
    void restore_shouldReturnNotFound_whenHabitBelongsToAnotherUser() throws Exception {
        String accessTokenA = loginAndGetAccessToken();
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");

        String createBody = """
                {
                  "name": "Habito do A"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessTokenA))
                .andExpect(status().isOk());

        mockMvc.perform(post("/habits/" + habitId + "/restore")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void restore_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(post("/habits/" + UUID.randomUUID() + "/restore"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listArchived_shouldReturnOnlyArchivedHabits_mostRecentlyArchivedFirst() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String[] ids = new String[3];
        String[] names = {"Primeiro", "Segundo", "Ativo"};

        for (int i = 0; i < names.length; i++) {
            String body = """
                    {
                      "name": "%s"
                    }
                    """.formatted(names[i]);

            String response = mockMvc.perform(post("/habits")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            ids[i] = JsonPath.read(response, "$.id");
        }

        mockMvc.perform(post("/habits/" + ids[0] + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/habits/" + ids[1] + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/habits/archived")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Segundo"))
                .andExpect(jsonPath("$[1].name").value("Primeiro"))
                .andExpect(jsonPath("$[0].archivedAt").isNotEmpty());
    }

    @Test
    void listArchived_shouldNotReturnArchivedHabitsFromOtherUsers() throws Exception {
        String accessTokenA = loginAndGetAccessToken();
        String accessTokenB = createUserAndGetAccessToken("outro@email.com");

        String createBody = """
                {
                  "name": "Habito do A"
                }
                """;

        String createResponse = mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessTokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/habits/archived")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listArchived_shouldReturnUnauthorized_whenAccessTokenIsMissing() throws Exception {
        mockMvc.perform(get("/habits/archived"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_shouldReturnStreaksAndLastLogStatus_whenHabitHasLogs() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createResponse = mockMvc.perform(post("/habits")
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

        String habitId = JsonPath.read(createResponse, "$.id");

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

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].currentStreak").value(1))
                .andExpect(jsonPath("$[0].longestStreak").value(1))
                .andExpect(jsonPath("$[0].lastLogStatus").value("DIFICULDADE"));
    }

    @Test
    void list_shouldReturnZeroStreaksAndNullLastLogStatus_whenHabitHasNoLogs() throws Exception {
        String accessToken = loginAndGetAccessToken();

        mockMvc.perform(post("/habits")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Redes sociais"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].currentStreak").value(0))
                .andExpect(jsonPath("$[0].longestStreak").value(0))
                .andExpect(jsonPath("$[0].lastLogStatus").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void list_shouldCalculateStreaksSeparatelyPerHabit_whenUserHasSeveralHabits() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String[] names = {"Primeiro", "Segundo"};
        String[] statuses = {"RECAIDA", "TRANQUILO"};

        for (int i = 0; i < names.length; i++) {
            String createResponse = mockMvc.perform(post("/habits")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": "%s"
                                    }
                                    """.formatted(names[i])))
                    .andExpect(status().isCreated())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            String habitId = JsonPath.read(createResponse, "$.id");

            mockMvc.perform(post("/habits/" + habitId + "/logs")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "date": "%s",
                                      "status": "%s"
                                    }
                                    """.formatted(LocalDate.now(), statuses[i])))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/habits")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Segundo"))
                .andExpect(jsonPath("$[0].currentStreak").value(1))
                .andExpect(jsonPath("$[0].longestStreak").value(1))
                .andExpect(jsonPath("$[0].lastLogStatus").value("TRANQUILO"))
                .andExpect(jsonPath("$[1].name").value("Primeiro"))
                .andExpect(jsonPath("$[1].currentStreak").value(0))
                .andExpect(jsonPath("$[1].longestStreak").value(0))
                .andExpect(jsonPath("$[1].lastLogStatus").value("RECAIDA"));
    }

    @Test
    void listArchived_shouldReturnLongestStreakAndRelapseCount_whenArchivedHabitHasLogs() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createResponse = mockMvc.perform(post("/habits")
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

        String habitId = JsonPath.read(createResponse, "$.id");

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

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/habits/archived")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(habitId))
                .andExpect(jsonPath("$[0].archivedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].longestStreak").value(0))
                .andExpect(jsonPath("$[0].relapseCount").value(1));
    }

    @Test
    void listArchived_shouldReturnZeroStreakAndRelapses_whenArchivedHabitHasNoLogs() throws Exception {
        String accessToken = loginAndGetAccessToken();

        String createResponse = mockMvc.perform(post("/habits")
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

        String habitId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(post("/habits/" + habitId + "/archive")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/habits/archived")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].longestStreak").value(0))
                .andExpect(jsonPath("$[0].relapseCount").value(0));
    }
}