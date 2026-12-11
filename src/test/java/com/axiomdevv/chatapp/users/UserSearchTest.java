package com.axiomdevv.chatapp.users;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests of GET /api/users?query=... */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserSearchTest {

    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void findsPartialMatchesIgnoringCaseInAlphabeticalOrder() throws Exception {
        register("Naystar");
        register("Nayla");
        register("ali_99");
        String token = loginAndGetToken("ali_99");

        mockMvc.perform(get("/api/users").param("query", "NAY")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].username", is("Nayla")))
                .andExpect(jsonPath("$[1].username", is("Naystar")));
    }

    @Test
    void resultsContainIdAndUsernameButNoEmail() throws Exception {
        register("Naystar");
        String token = loginAndGetToken("Naystar");

        mockMvc.perform(get("/api/users").param("query", "nay")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].username", is("Naystar")))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHashed").doesNotExist());
    }

    @Test
    void noMatchReturnsAnEmptyList() throws Exception {
        register("Naystar");
        String token = loginAndGetToken("Naystar");

        mockMvc.perform(get("/api/users").param("query", "zzz")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void returnsAtMost15Results() throws Exception {
        for (int i = 1; i <= 16; i++) {
            register("user%02d".formatted(i));
        }
        String token = loginAndGetToken("user01");

        mockMvc.perform(get("/api/users").param("query", "user")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(15)));
    }

    @Test
    void queryShorterThan2CharactersReturns400() throws Exception {
        register("Naystar");
        String token = loginAndGetToken("Naystar");

        mockMvc.perform(get("/api/users").param("query", "n")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.query").exists());
    }

    @Test
    void missingQueryReturns400() throws Exception {
        register("Naystar");
        String token = loginAndGetToken("Naystar");

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users").param("query", "nay"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private void register(String username) throws Exception {
        String body = """
                {"username": "%s", "email": "%s@example.com", "password": "%s"}
                """.formatted(username, username, PASSWORD);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private String loginAndGetToken(String username) throws Exception {
        String body = """
                {"username": "%s", "password": "%s"}
                """.formatted(username, PASSWORD);
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }
}