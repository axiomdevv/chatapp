package com.axiomdevv.chatapp.conversations;

import jakarta.validation.constraints.NotNull;

public record StartDirectConversationRequest(@NotNull Long userId ) {
}
