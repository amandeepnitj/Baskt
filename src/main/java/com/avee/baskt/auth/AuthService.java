package com.avee.baskt.auth;

import com.avee.baskt.common.ConflictException;
import com.avee.baskt.common.UnauthorizedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public void register(RegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw new IllegalArgumentException("Invalid role");
        }
        if (users.existsByEmail(req.email())) {
            throw new ConflictException("Email already registered");
        }
        users.save(new User(req.email(), encoder.encode(req.password()), req.role()));
    }

    public TokenResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return new TokenResponse(jwt.createToken(user));
    }
}