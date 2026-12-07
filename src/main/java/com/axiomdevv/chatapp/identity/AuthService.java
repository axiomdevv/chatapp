package com.axiomdevv.chatapp.identity;

import com.axiomdevv.chatapp.common.error.InvalidCredentialsException;
import com.axiomdevv.chatapp.identity.dto.LoginRequest;
import com.axiomdevv.chatapp.identity.dto.LoginResponse;
import com.axiomdevv.chatapp.identity.dto.RegisterRequest;
import com.axiomdevv.chatapp.identity.dto.RegisterResponse;
import com.axiomdevv.chatapp.identity.security.TokenService;
import com.axiomdevv.chatapp.users.User;
import com.axiomdevv.chatapp.users.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder, TokenService tokenService){
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public RegisterResponse register(RegisterRequest request){
        User user = userService.createUser(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password())
        );

        return new RegisterResponse(user.getId(),user.getUsername(),user.getEmail());
    }

    public LoginResponse login(LoginRequest request){
        User user = userService.findByUsername(request.username())
                .filter( userFound ->passwordEncoder.matches(request.password(),userFound.getPasswordHashed()))
                .orElseThrow(InvalidCredentialsException::new);


        return new LoginResponse(tokenService.generateToken(user.getId(),user.getUsername()), "Bearer" , tokenService.expiresIn());

    }



}
