package com.axiomdevv.chatapp.conversations;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests of POST /api/conversations/direct.
 * Each test registers its own users and rolls back afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ConversationControllerTest {

    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private ConversationMemberRepository conversationMemberRepository;

    /** A registered user: their id and a valid token. */
    private record Account(Long id, String token) {}

    // ---------- happy path ----------

    @Test
    void startDirectConversationReturnsADirectConversation() throws Exception {
        Account naystar = registerAndLogin("naystar");
        Account ali = registerAndLogin("ali_99");

        startDirect(naystar, ali.id())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type", is("DIRECT")))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createsOneConversationWithExactlyTwoMembers() throws Exception {
        Account naystar = registerAndLogin("naystar");
        Account ali = registerAndLogin("ali_99");

        startDirect(naystar, ali.id()).andExpect(status().isOk());

        assertEquals(1, conversationRepository.count());
        assertEquals(2, conversationMemberRepository.count());
    }

    // ---------- one chat per pair ----------

    @Test
    void startingTheSameChatTwiceReturnsTheSameConversation() throws Exception {
        Account naystar = registerAndLogin("naystar");
        Account ali = registerAndLogin("ali_99");

        Long first = conversationId(startDirect(naystar, ali.id()));
        Long second = conversationId(startDirect(naystar, ali.id()));

        assertEquals(first, second);
        assertEquals(1, conversationRepository.count());
        assertEquals(2, conversationMemberRepository.count());
    }

    @Test
    void theOtherUserGetsTheSameConversation() throws Exception {
        Account naystar = registerAndLogin("naystar");
        Account ali = registerAndLogin("ali_99");

        Long startedByNaystar = conversationId(startDirect(naystar, ali.id()));
        Long startedByAli = conversationId(startDirect(ali, naystar.id()));

        assertEquals(startedByNaystar, startedByAli);
    }

    @Test
    void differentPairsGetDifferentConversations() throws Exception {
        Account naystar = registerAndLogin("naystar");
        Account ali = registerAndLogin("ali_99");
        Account sara = registerAndLogin("sara");

        startDirect(naystar, ali.id()).andExpect(status().isOk());
        startDirect(naystar, sara.id()).andExpect(status().isOk());

        assertEquals(2, conversationRepository.count());
        assertEquals(4, conversationMemberRepository.count());
    }

    // ---------- errors ----------

    @Test
    void chatWithYourselfReturns400() throws Exception {
        Account naystar = registerAndLogin("naystar");

        startDirect(naystar, naystar.id())
                .andExpect(status().isBadRequest());

        assertEquals(0, conversationRepository.count());
    }

    @Test
    void chatWithUnknownUserReturns404() throws Exception {
        Account naystar = registerAndLogin("naystar");

        startDirect(naystar, 999_999L)
                .andExpect(status().isNotFound());

        assertEquals(0, conversationRepository.count());
    }

    @Test
    void missingUserIdReturns400WithFieldError() throws Exception {
        Account naystar = registerAndLogin("naystar");

        mockMvc.perform(post("/api/conversations/direct")
                        .header("Authorization", "Bearer " + naystar.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.userId").exists());
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/conversations/direct")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": 1}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private ResultActions startDirect(Account me, Long otherUserId) throws Exception {
        return mockMvc.perform(post("/api/conversations/direct")
                .header("Authorization", "Bearer " + me.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\": " + otherUserId + "}"));
    }

    private Long conversationId(ResultActions result) throws Exception {
        String body = result.andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private Account registerAndLogin(String username) throws Exception {
        String registerBody = """
                {"username": "%s", "email": "%s@example.com", "password": "%s"}
                """.formatted(username, username, PASSWORD);
        String registered = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = ((Number) JsonPath.read(registered, "$.id")).longValue();

        String loginBody = """
                {"username": "%s", "password": "%s"}
                """.formatted(username, PASSWORD);
        String loggedIn = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(loggedIn, "$.token");

        return new Account(id, token);
    }
}