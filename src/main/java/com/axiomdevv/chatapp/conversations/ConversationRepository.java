package com.axiomdevv.chatapp.conversations;

import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface ConversationRepository extends JpaRepository<Conversation,Long> {
}
