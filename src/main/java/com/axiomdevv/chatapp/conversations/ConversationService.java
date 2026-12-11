package com.axiomdevv.chatapp.conversations;

import com.axiomdevv.chatapp.users.UserNotFoundException;
import com.axiomdevv.chatapp.users.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationMemberRepository conversationMemberRepository;
    private final UserService userService;

    public ConversationService(ConversationRepository conversationRepository, ConversationMemberRepository conversationMemberRepository, UserService userService){
        this.conversationRepository = conversationRepository;
        this.conversationMemberRepository = conversationMemberRepository;
        this.userService = userService;
    }

    @Transactional
    public ConversationResponse startDirectConversation(Long myId , Long otherUserId){

        if (myId.equals(otherUserId)) {
            throw new CannotChatWithYourselfException();
        }

        if(!userService.existsById(otherUserId)){
            throw new UserNotFoundException(otherUserId);
        }

        Optional<Long> existingId = conversationMemberRepository.findSharedConversationId(ConversationType.DIRECT , myId , otherUserId);

        if(existingId.isPresent()) {
            return toResponse(conversationRepository.findById(existingId.get()).orElseThrow());
        }

        Conversation conversation = new Conversation(ConversationType.DIRECT);
        conversationRepository.saveAndFlush(conversation);

        ConversationMember conversationMember1 =  new ConversationMember(conversation.getId(),myId);
        ConversationMember conversationMember2 =  new ConversationMember(conversation.getId(),otherUserId);

        conversationMemberRepository.saveAll(List.of(conversationMember1 , conversationMember2));

        return toResponse(conversation);
    }

    private ConversationResponse toResponse( Conversation conversation){
        return new ConversationResponse(conversation.getId() , conversation.getType() , conversation.getCreatedAt());
    }
}
