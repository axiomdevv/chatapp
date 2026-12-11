package com.axiomdevv.chatapp.conversations;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;


    public ConversationController(ConversationService conversationService){
        this.conversationService = conversationService;
    }

    @PostMapping("/direct")
    public ConversationResponse startDirectConversation(Authentication auth , @Valid @RequestBody StartDirectConversationRequest request){
        Long myId = Long.valueOf(auth.getName());
        return conversationService.startDirectConversation(myId,request.userId());
    }
}
