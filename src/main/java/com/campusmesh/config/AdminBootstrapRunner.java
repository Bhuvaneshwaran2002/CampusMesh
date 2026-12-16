package com.campusmesh.config;

import com.campusmesh.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** One-time, environment-gated initial administrator provisioning. */
@Component
@ConditionalOnProperty(name = "app.bootstrap.admin.enabled", havingValue = "true")
public class AdminBootstrapRunner implements ApplicationRunner {
    private final UserService userService;
    private final String username;
    private final String password;
    private final String fullName;

    public AdminBootstrapRunner(
            UserService userService,
            @Value("${app.bootstrap.admin.username:}") String username,
            @Value("${app.bootstrap.admin.password:}") String password,
            @Value("${app.bootstrap.admin.full-name:}") String fullName) {
        this.userService = userService;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() || password.isBlank() || fullName.isBlank()) {
            throw new IllegalStateException(
                    "Admin bootstrap requires username, password, and full name environment settings");
        }
        if (userService.hasAdministrator()) return;
        int result = userService.createUser(username, password, fullName, "ADMIN");
        if (result != 1) {
            throw new IllegalStateException(
                    "Admin bootstrap did not create an account; verify settings and that the username is unused");
        }
    }
}
