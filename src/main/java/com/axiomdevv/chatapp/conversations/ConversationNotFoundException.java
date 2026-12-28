package com.axiomdevv.chatapp.conversations;

import com.axiomdevv.chatapp.common.error.NotFoundException;

public class ConversationNotFoundException extends NotFoundException {
    public ConversationNotFoundException(Long conversationId) {
        super("Conversation " +conversationId+ " not found" );
    }
}
