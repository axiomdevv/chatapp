package com.axiomdevv.chatapp.users;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService){
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse me(Authentication auth){
        Long id = Long.valueOf(auth.getName());
        User user = userService.findById(id).orElseThrow(() -> new UserNotFoundException(id));

        return new UserResponse(user.getId(),user.getUsername(),user.getEmail());
    }

}
