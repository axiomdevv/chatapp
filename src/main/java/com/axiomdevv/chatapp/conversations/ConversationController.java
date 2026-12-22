package com.axiomdevv.chatapp.conversations;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;


    public ConversationController(ConversationService conversationService){
        this.conversationService = conversationService;
    }

    @PostMapping("/direct")
    public ConversationResponse startDirectConversation(Authentication auth , @Valid @RequestBody StartDirectConversationRequest request){
        return conversationService.startDirectConversation(Long.valueOf(auth.getName()),request.userId());
    }

    @GetMapping
    public List<ConversationSummary> myConversations(Authentication auth){
        return conversationService.findMyConversations(Long.valueOf(auth.getName()));
    }
}
