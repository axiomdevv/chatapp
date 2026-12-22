package com.axiomdevv.chatapp.conversations;

import java.time.Instant;

public record ConversationSummary(Long id, ConversationType type, String title, Instant createdAt) {
}
