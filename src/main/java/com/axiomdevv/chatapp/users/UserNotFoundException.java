package com.axiomdevv.chatapp.users;

import com.axiomdevv.chatapp.common.error.NotFoundException;

public class UserNotFoundException extends NotFoundException {
    public UserNotFoundException(Long id) {
        super("User " + id + " not found");
    }
}
