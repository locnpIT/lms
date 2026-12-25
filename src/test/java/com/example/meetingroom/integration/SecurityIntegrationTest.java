package com.example.meetingroom.integration;

import com.example.meetingroom.domain.entity.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Real tokens through the real security filters. Skipped automatically when Docker is not available.
 */
@SpringBootTest(properties = {
        "app.admin.email=" + SecurityIntegrationTest.ADMIN_EMAIL,
        "app.admin.password=" + SecurityIntegrationTest.PASSWORD})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class SecurityIntegrationTest {

    static final String ADMIN_EMAIL = "admin@example.com";
    static final String PASSWORD = "password123";

    @Container
    @ServiceConnection
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String adminToken;
    private String userEmail;
    private int userId;
    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login(ADMIN_EMAIL);
        userEmail = uniqueEmail();
        userId = register(userEmail);
        userToken = login(userEmail);
    }

    @Test
    void registrationAlwaysCreatesPlainUserAndHidesPassword() throws Exception {
        String body = """
                {"email": "%s", "fullName": "Eve", "password": "%s", "role": "ADMIN"}
                """.formatted(uniqueEmail(), PASSWORD);

        send(post("/api/auth/register"), null, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() throws Exception {
        send(post("/api/auth/register"), null, registerBody(userEmail.toUpperCase()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        send(post("/api/auth/login"), null, loginBody(userEmail, "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void requiresValidToken() throws Exception {
        send(get("/api/rooms"), null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        send(get("/api/rooms"), userToken + "tampered", null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void rejectsTokenOfDeletedUser() throws Exception {
        jdbcTemplate.update("delete from users where id = ?", userId);

        send(get("/api/users/me"), userToken, null).andExpect(status().isUnauthorized());
    }

    @Test
    void userCanReadButNotManage() throws Exception {
        String room = roomBody();
        send(get("/api/rooms"), userToken, null).andExpect(status().isOk());
        send(get("/api/users/me"), userToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(userEmail));

        send(post("/api/rooms"), userToken, room)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        send(put("/api/rooms/1"), userToken, room).andExpect(status().isForbidden());
        send(delete("/api/rooms/1"), userToken, null).andExpect(status().isForbidden());
        send(get("/api/users"), userToken, null).andExpect(status().isForbidden());
        send(post("/api/users"), userToken, "{}").andExpect(status().isForbidden());
        send(patch("/api/users/" + userId + "/role"), userToken, roleBody(Role.ADMIN))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesUserWithRole() throws Exception {
        String email = uniqueEmail();
        String body = """
                {"email": "%s", "fullName": "Second admin", "password": "%s", "role": "ADMIN"}
                """.formatted(email, PASSWORD);

        send(post("/api/users"), adminToken, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        send(get("/api/users"), login(email), null).andExpect(status().isOk());
    }

    @Test
    void roleChangeAppliesToTokensAlreadyIssued() throws Exception {
        changeRole(userId, Role.ADMIN).andExpect(status().isOk());
        send(get("/api/users"), userToken, null).andExpect(status().isOk());

        changeRole(userId, Role.USER).andExpect(status().isOk());
        send(get("/api/users"), userToken, null).andExpect(status().isForbidden());
    }

    @Test
    void adminCannotChangeOwnRole() throws Exception {
        int adminId = readId(send(get("/api/users/me"), adminToken, null));

        changeRole(adminId, Role.USER)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_CHANGE_OWN_ROLE"));
    }

    @Test
    void onlyOwnerOrAdminCancelsBooking() throws Exception {
        int roomId = readId(send(post("/api/rooms"), adminToken, roomBody()).andExpect(status().isCreated()));
        String otherEmail = uniqueEmail();
        register(otherEmail);

        int first = book(roomId, 10);
        send(patch("/api/bookings/" + first + "/cancel"), login(otherEmail), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BOOKING_ACCESS_DENIED"));
        send(patch("/api/bookings/" + first + "/cancel"), userToken, null).andExpect(status().isOk());

        int second = book(roomId, 11);
        send(patch("/api/bookings/" + second + "/cancel"), adminToken, null).andExpect(status().isOk());
    }

    private int book(int roomId, int day) throws Exception {
        String body = """
                {"roomId": %d, "title": "Demo", "startTime": "2099-01-%dT09:00:00", "endTime": "2099-01-%dT10:00:00"}
                """.formatted(roomId, day, day);
        return readId(send(post("/api/bookings"), userToken, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId)));
    }

    private ResultActions changeRole(int id, Role role) throws Exception {
        return send(patch("/api/users/" + id + "/role"), adminToken, roleBody(role));
    }

    private int register(String email) throws Exception {
        return readId(send(post("/api/auth/register"), null, registerBody(email)).andExpect(status().isCreated()));
    }

    private String login(String email) throws Exception {
        String response = send(post("/api/auth/login"), null, loginBody(email, PASSWORD))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private static int readId(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String registerBody(String email) {
        return """
                {"email": "%s", "fullName": "An", "password": "%s"}
                """.formatted(email, PASSWORD);
    }

    private static String loginBody(String email, String password) {
        return """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
    }

    private static String roleBody(Role role) {
        return "{\"role\": \"%s\"}".formatted(role);
    }

    private static String roomBody() {
        return "{\"name\": \"room-%s\", \"capacity\": 8}".formatted(UUID.randomUUID());
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }
}
