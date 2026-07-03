package io.deep.chronotrace.demo.controller;

import io.deep.chronotrace.core.annotation.ChronoSensitive;
import io.deep.chronotrace.demo.model.UserAccount;
import io.deep.chronotrace.demo.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public UserService.LoginResult login(@RequestBody LoginRequest request) {
        return service.login(request.email(), request.password());
    }

    @GetMapping("/users")
    public List<UserAccount> users() {
        return service.all();
    }

    @PostMapping("/users")
    public UserAccount create(@RequestBody UserService.CreateUserRequest request) {
        return service.create(request);
    }

    public record LoginRequest(String email, @ChronoSensitive String password) {
    }
}
