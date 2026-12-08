package com.axiomdevv.chatapp.identity;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests of the identity flow through real HTTP requests:
 * security config, validation, error mapping and JWT, all together.
 * Each test rolls back, so every test starts with an empty users table.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    private static final String USERNAME = "naystar";
    private static final String EMAIL = "naystar@example.com";
    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;

    // ---------- register ----------

    @Test
    void registerReturns201WithUserDataAndNoPassword() throws Exception {
        register(USERNAME, EMAIL, PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username", is(USERNAME)))
                .andExpect(jsonPath("$.email", is(EMAIL)))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHashed").doesNotExist());
    }

    @Test
    void registerWithTakenUsernameReturns409() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);

        register(USERNAME, "other@example.com", PASSWORD)
                .andExpect(status().isConflict());
    }

    @Test
    void registerWithTakenEmailReturns409() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);

        register("otheruser", EMAIL, PASSWORD)
                .andExpect(status().isConflict());
    }

    @Test
    void registerWithInvalidUsernameReturns400WithFieldError() throws Exception {
        register("9lives", EMAIL, PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists());
    }

    // ---------- login ----------

    @Test
    void loginWithCorrectCredentialsReturnsToken() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);

        login(USERNAME, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);

        login(USERNAME, "wrong-password")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownUserAndWrongPasswordGiveTheSameError() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);

        String wrongPassword = login(USERNAME, "wrong-password")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String unknownUser = login("nobody", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        // An attacker must not be able to tell which accounts exist.
        assertEquals(
                (String) JsonPath.read(wrongPassword, "$.detail"),
                (String) JsonPath.read(unknownUser, "$.detail"));
    }

    // ---------- /api/users/me ----------

    @Test
    void meWithValidTokenReturnsCurrentUser() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);
        String token = loginAndGetToken(USERNAME, PASSWORD);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is(USERNAME)))
                .andExpect(jsonPath("$.email", is(EMAIL)))
                .andExpect(jsonPath("$.passwordHashed").doesNotExist());
    }

    @Test
    void meWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithTamperedTokenReturns401() throws Exception {
        register(USERNAME, EMAIL, PASSWORD);
        String token = loginAndGetToken(USERNAME, PASSWORD);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + tamper(token)))
                .andExpect(status().isUnauthorized());
    }

    // ---------- case policy ----------

    @Test
    void registerWithUsernameDifferingOnlyByCaseReturns409() throws Exception {
        register("Naystar", EMAIL, PASSWORD);

        register("naystar", "other@example.com", PASSWORD)
                .andExpect(status().isConflict());
    }

    @Test
    void registerStoresEmailLowercase() throws Exception {
        register(USERNAME, "Naystar@Example.COM", PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is("naystar@example.com")));
    }

    @Test
    void loginIgnoresUsernameCaseAndMeShowsOriginalCase() throws Exception {
        register("Naystar", EMAIL, PASSWORD);
        String token = loginAndGetToken("NAYSTAR", PASSWORD);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("Naystar")));
    }

    // ---------- helpers ----------

    private ResultActions register(String username, String email, String password) throws Exception {
        String body = """
                {"username": "%s", "email": "%s", "password": "%s"}
                """.formatted(username, email, password);
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions login(String username, String password) throws Exception {
        String body = """
                {"username": "%s", "password": "%s"}
                """.formatted(username, password);
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String response = login(username, password)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    /** Changes one character in the middle of the payload, keeping the original signature. */
    private static String tamper(String token) {
        int i = token.indexOf('.') + 5;
        char replacement = token.charAt(i) == 'A' ? 'B' : 'A';
        return token.substring(0, i) + replacement + token.substring(i + 1);
    }
}