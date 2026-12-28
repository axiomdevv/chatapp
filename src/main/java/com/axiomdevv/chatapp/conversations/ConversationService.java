package com.axiomdevv.chatapp.conversations;

import com.axiomdevv.chatapp.users.UserNotFoundException;
import com.axiomdevv.chatapp.users.UserService;
import com.axiomdevv.chatapp.users.UserSummary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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

        String directKey = myId < otherUserId ? ( myId + "_" + otherUserId) : (otherUserId  + "_" + myId) ;

        Conversation conversation = null;
        conversation = new Conversation(ConversationType.DIRECT,directKey);

        try {
            conversationRepository.saveAndFlush(conversation);
        } catch (DataIntegrityViolationException e) {
            throw new ChatAlreadyExistsException() ;
        }

        ConversationMember conversationMember1 =  new ConversationMember(conversation.getId(),myId);
        ConversationMember conversationMember2 =  new ConversationMember(conversation.getId(),otherUserId);

        conversationMemberRepository.saveAll(List.of(conversationMember1 , conversationMember2));

        return toResponse(conversation);
    }

    private ConversationResponse toResponse( Conversation conversation){
        return new ConversationResponse(conversation.getId() , conversation.getType() , conversation.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<ConversationSummary> findMyConversations(Long myId){
        List<Long> conversationIds = conversationMemberRepository.findByIdUserId(myId)
                .stream()
                .map(member -> member.getId().conversationId())
                .toList();

        if (conversationIds.isEmpty()) return List.of();

        Map<Long, Long> otherUserByConversation = conversationMemberRepository.findByIdConversationIdIn(conversationIds)
                .stream()
                .filter(member -> !member.getId().userId().equals(myId))
                .collect(
                Collectors.toMap(
                        member -> member.getId().conversationId(),
                        member -> member.getId().userId())
        );

        Map<Long, String> usernames = userService.findSummariesByIds(otherUserByConversation.values())
               .stream()
               .collect(
                       Collectors.toMap(UserSummary::id,
                               UserSummary::username)
               );

        List<Conversation> conversationsSorted = conversationRepository.findByIdInOrderByCreatedAtDesc(conversationIds);

        return conversationsSorted
                .stream()
                .map(conversation -> new ConversationSummary(
                        conversation.getId(),
                        conversation.getType(),
                        usernames.get(otherUserByConversation.get(conversation.getId())),
                        conversation.getCreatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isMember(Long conversationId ,Long userId){
        return conversationMemberRepository.existsById(new ConversationMemberId(conversationId,userId));
    }
}
