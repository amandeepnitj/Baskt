package com.avee.baskt.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    AdminSeeder(UserRepository users, PasswordEncoder encoder,
                @Value("${app.admin.email}") String email,
                @Value("${app.admin.password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.info("Admin seeding skipped: ADMIN_EMAIL or ADMIN_PASSWORD not set");
            return;
        }
        if (users.existsByEmail(email)) {
            log.info("Admin seeding skipped: admin already exists ({})", email);
            return;
        }
        users.save(new User(email, encoder.encode(password), Role.ADMIN));
        log.info("Admin user created: {}", email);
    }
}