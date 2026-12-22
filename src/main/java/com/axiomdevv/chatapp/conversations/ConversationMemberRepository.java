package com.axiomdevv.chatapp.conversations;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

interface ConversationMemberRepository extends JpaRepository<ConversationMember , ConversationMemberId> {

    //--We can always use SQL instead of JPQL--

    //    @Query(nativeQuery = true , value =
//        """
//    SELECT m1.conversation_id
//    FROM conversation_members m1, conversation_members m2, conversations c
//    WHERE m1.conversation_id = m2.conversation_id
//    AND c.id = m1.conversation_id
//    AND c.type = :type
//    AND m1.user_id = :user1
//    AND m2.user_id = :user2
//            """
//    )

    @Query(
            " SELECT m1.id.conversationId " +
                    "FROM ConversationMember m1, ConversationMember m2, Conversation c " +
                    "WHERE m1.id.conversationId = m2.id.conversationId " +
                    "AND m1.id.conversationId = c.id " +
                    "AND c.type = :type " +
                    "AND m1.id.userId = :user1 " +
                    "AND m2.id.userId = :user2 "

    )
    Optional<Long> findSharedConversationId(@Param("type") ConversationType type , @Param("user1") Long userId1 , @Param("user2") Long userId2);


    List<ConversationMember> findByIdUserId(Long userId);

    List<ConversationMember> findByIdConversationIdIn(List<Long> conversationIds);


}
