package com.axiomdevv.chatapp.messages;

import com.axiomdevv.chatapp.conversations.ConversationNotFoundException;
import com.axiomdevv.chatapp.conversations.ConversationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    @Transactional(readOnly = true)
    public List<MessageResponse> findLatest(Long myId , Long conversationId,Long before){
        if (!conversationService.isMember(conversationId,myId)){
            throw new ConversationNotFoundException(conversationId);
        }

        List<Message> messages;
        if(before != null){
            messages = messageRepository.findTop50ByConversationIdAndIdLessThanOrderByIdDesc(conversationId,before);
        }else{
            messages = messageRepository.findTop50ByConversationIdOrderByIdDesc(conversationId);
        }

        return messages
                .stream()
                .map(message -> toResponse(message))
                .toList();
    }

    private MessageResponse toResponse(Message message){
        return new MessageResponse(message.getId(),message.getConversationId(),message.getSenderId(),message.getContent(),message.getCreatedAt());

    }

}
