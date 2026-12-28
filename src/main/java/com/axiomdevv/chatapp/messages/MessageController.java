package com.axiomdevv.chatapp.messages;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
public class MessageController {
    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse send(Authentication auth ,@Valid @RequestBody SendMessageRequest request ,@PathVariable Long conversationId){
        return messageService.send(Long.valueOf(auth.getName()),conversationId,request.content());
    }
}
