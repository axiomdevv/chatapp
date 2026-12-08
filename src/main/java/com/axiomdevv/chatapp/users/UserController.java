package com.axiomdevv.chatapp.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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

    @GetMapping("")
    public List<UserSummary> search(@RequestParam
                                        @NotBlank
                                        @Size(min = 2 , max = 50)
                                        String query){
        return userService.findByQuery(query);
    }
}
