package com.axiomdevv.chatapp.identity.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record LoginRequest(@NotBlank
                           @Size(max = 50)
                           String username ,
                           @NotBlank @Size(max = 72)
                           String password)
{
    @Override
    public String toString(){

        return  "LoginRequest[" +
                "Username : " + username +
                " password : " + "******" + " ]";
    }

    @AssertTrue(message = "Password is too long")
    public boolean isPasswordWithinBcryptLimit(){
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
