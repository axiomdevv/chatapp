package com.axiomdevv.chatapp.conversations;

import java.time.Instant;

public record ConversationResponse(Long id , ConversationType type , Instant createdAt) {
}
