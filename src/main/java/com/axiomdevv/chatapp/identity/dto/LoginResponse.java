package com.axiomdevv.chatapp.identity.dto;

import java.time.Duration;

public record LoginResponse (String token , String tokenType ,Long expiresIn) {}
