package com.axiomdevv.chatapp.messages;

import com.axiomdevv.chatapp.conversations.ConversationNotFoundException;
import com.axiomdevv.chatapp.conversations.ConversationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService {
    private final MessageRepository messageRepository;
    private final ConversationService conversationService;

    public MessageService(MessageRepository messageRepository , ConversationService conversationService){
        this.messageRepository = messageRepository;
        this.conversationService = conversationService;
    }

    @Transactional
    public MessageResponse send(Long myId , Long conversationId , String content){
        if (!conversationService.isMember(conversationId,myId)){
            throw new ConversationNotFoundException(conversationId);
        }
        Message messageSaved = messageRepository.save(new Message(conversationId,myId,content));

        return toResponse(messageSaved);
    }

    private MessageResponse toResponse(Message message){
        return new MessageResponse(message.getId(),message.getConversationId(),message.getSenderId(),message.getContent(),message.getCreatedAt());

    }

}
