package com.axiomdevv.chatapp.conversations;


import com.axiomdevv.chatapp.common.error.BadRequestException;

public class CannotChatWithYourselfException extends BadRequestException {
    public CannotChatWithYourselfException() {
        super("You can't start a conversation with yourself.");
    }
}
