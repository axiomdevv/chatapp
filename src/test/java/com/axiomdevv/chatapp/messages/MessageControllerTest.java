package com.axiomdevv.chatapp.messages;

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

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageControllerTest {

    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;

    private record Account(Long id, String token) {}

    @Test
    void sendReturnsTheMessage() throws Exception {
        Account john = registerAndLogin("John");
        Account sara = registerAndLogin("Sara");

        Long chatId = startChat(john , sara);

        send(john , chatId , "Hello sara! How you doing")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content" , is("Hello sara! How you doing")))
                .andExpect(jsonPath("$.senderId" ,is(john.id().intValue())));
    }

    @Test
    void sendBlankContentReturns400() throws Exception {
        Account john = registerAndLogin("John");
        Account sara = registerAndLogin("Sara");

        Long chatId = startChat(john , sara);

        send(john , chatId , "    ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.content").exists());
    }

    @Test
    void sendToSomeoneElsesChatReturns404() throws Exception {
        Account john = registerAndLogin("John");
        Account sara = registerAndLogin("Sara");
        Account jack = registerAndLogin("Jack");

        Long chatId = startChat(john , sara);

        send(jack,chatId,"Not allowed")
                .andExpect(status().isNotFound());
    }

    @Test
    void readReturnNewestFirst() throws Exception {
        Account john = registerAndLogin("John");
        Account sara = registerAndLogin("Sara");

        Long chatId = startChat(john , sara);

        send(john,chatId,"First");
        send(sara,chatId,"Second");

        read(john , chatId)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].content", is("Second")))
                .andExpect(jsonPath("$[1].content", is("First")));
    }

    @Test
    void readSomeoneElsesChatReturn404() throws Exception {
        Account john = registerAndLogin("John");
        Account sara = registerAndLogin("Sara");
        Account jack = registerAndLogin("Jack");

        Long chatId = startChat(john , sara);

        send(john , chatId , "Hello sara! How you doing");

        read(jack,chatId)
                .andExpect(status().isNotFound());

    }

    @Test
    void readBeforeReturnsOnlyOlderMessages() throws Exception {
        Account john = registerAndLogin("John");
        Account sara = registerAndLogin("Sara");

        Long chatId = startChat(john , sara);

        send(john , chatId , "First");
        send(john , chatId , "Second");

        String third = send(john, chatId, "Third")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long thirdId = ((Number) JsonPath.read(third, "$.id")).longValue();

        read(john , chatId).andExpect(jsonPath("$" , hasSize(3)));

        readBefore(john , chatId , thirdId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$" , hasSize(2)))
                .andExpect(jsonPath("$[0].content", is("Second")))
                .andExpect(jsonPath("$[1].content", is("First")));

    }



// ---- Helpers to register,login,start a chat and send messages ----

    private Long register(String username) throws Exception {
        String response = mockMvc.perform(
                post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username" : "%s",
                                    "email" : "%s@example.com",
                                    "password" : "%s"
                                }
                                """.formatted(username, username , PASSWORD))
        ).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();    }

    private String login(String username) throws Exception{
        String response = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "username" : "%s",
                                    "password" : "%s"
                                }
                                """.formatted(username, PASSWORD))
                ).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response , "$.token");
    }

    private Account registerAndLogin(String username) throws Exception {
        return new Account(register(username),login(username));
    }

    private Long startChat(Account myAccount , Account otherAccount) throws Exception{
        String response = mockMvc.perform(
                        post("/api/conversations/direct")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization" , "Bearer " + myAccount.token())
                                .content("""
                                {
                                    "userId": %d
                                }
                                """.formatted(otherAccount.id()))
                ).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private ResultActions send(Account myAccount , Long conversationId , String content) throws Exception{
        return mockMvc.perform(
                post("/api/conversations/" + conversationId + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization" , "Bearer " + myAccount.token())
                        .content("""
                                {
                                    "content": "%s"
                                }
                                """.formatted(content))
        );
    }

    private ResultActions read(Account myAccount , Long conversationId) throws Exception {
        return mockMvc.perform(
                get("/api/conversations/" + conversationId + "/messages")
                        .header("Authorization" , "Bearer " + myAccount.token())
        );
    }

    private ResultActions readBefore(Account myAccount, Long conversationId, Long before) throws Exception {
        return mockMvc.perform(
                get("/api/conversations/" + conversationId + "/messages")
                        .header("Authorization" , "Bearer " + myAccount.token())
                        .param("before" , before.toString())
        );
    }
}