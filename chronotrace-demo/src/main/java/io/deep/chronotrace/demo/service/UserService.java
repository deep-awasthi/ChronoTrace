package io.deep.chronotrace.demo.service;

import io.deep.chronotrace.core.annotation.ChronoSensitive;
import io.deep.chronotrace.demo.model.UserAccount;
import io.deep.chronotrace.demo.repository.UserAccountRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {
    private final UserAccountRepository repository;

    public UserService(UserAccountRepository repository) {
        this.repository = repository;
    }

    public LoginResult login(String email, @ChronoSensitive String password) {
        UserAccount account = repository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Unknown user " + email));
        if (!account.getPassword().endsWith(password)) {
            throw new IllegalArgumentException("Invalid password");
        }
        return new LoginResult(account.getId(), account.getEmail(), "demo-jwt-token-for-" + account.getId());
    }

    public List<UserAccount> all() {
        return repository.findAll();
    }

    public UserAccount create(CreateUserRequest request) {
        return repository.save(new UserAccount(null, request.email(), request.displayName(), "{noop}" + request.password()));
    }

    public record LoginResult(Long userId, String email, @ChronoSensitive String token) {
    }

    public record CreateUserRequest(String email, String displayName, @ChronoSensitive String password) {
    }
}
