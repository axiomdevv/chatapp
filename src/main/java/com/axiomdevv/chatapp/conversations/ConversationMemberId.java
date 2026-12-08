package com.axiomdevv.chatapp.conversations;

import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record ConversationMemberId(Long conversationId , Long userId) implements Serializable {}
