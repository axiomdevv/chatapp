package com.axiomdevv.chatapp.conversations;

import com.axiomdevv.chatapp.common.error.ConflictException;

public class ChatAlreadyExistsException extends ConflictException {
    public ChatAlreadyExistsException() {
        super("This chat already exists");
    }
}
