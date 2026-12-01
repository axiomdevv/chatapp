package com.axiomdevv.chatapp.identity;

import com.axiomdevv.chatapp.identity.dto.RegisterRequest;
import com.axiomdevv.chatapp.identity.dto.RegisterResponse;
import com.axiomdevv.chatapp.users.User;
import com.axiomdevv.chatapp.users.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder){
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    public RegisterResponse register(RegisterRequest request){
        User user = userService.createUser(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password())
        );

        return new RegisterResponse(user.getId(),user.getUsername(),user.getEmail());
    }



}
