package com.avee.baskt.auth;

import com.avee.baskt.common.ConflictException;
import com.avee.baskt.common.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;
    @InjectMocks AuthService service;

    @Test
    void register_duplicateEmail_throwsConflict() {
        when(users.existsByEmail("a@test.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequest("a@test.com", "password123", Role.CUSTOMER)))
                .isInstanceOf(ConflictException.class);

        verify(users, never()).save(any());
    }

    @Test
    void register_adminRole_isRejected() {
        assertThatThrownBy(() -> service.register(
                new RegisterRequest("a@test.com", "password123", Role.ADMIN)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(users, never()).save(any());
    }

    @Test
    void register_success_savesHashedPassword() {
        when(users.existsByEmail("a@test.com")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("HASHED");

        service.register(new RegisterRequest("a@test.com", "password123", Role.STORE_OWNER));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("HASHED");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.STORE_OWNER);
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        User user = new User("a@test.com", "HASHED", Role.CUSTOMER);
        when(users.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(encoder.matches("wrong", "HASHED")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("a@test.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void login_unknownEmail_givesSameMessageAsWrongPassword() {
        when(users.findByEmail("nobody@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@test.com", "x")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void login_success_returnsToken() {
        User user = new User("a@test.com", "HASHED", Role.CUSTOMER);
        when(users.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(encoder.matches("password123", "HASHED")).thenReturn(true);
        when(jwt.createToken(user)).thenReturn("TOKEN");

        TokenResponse response = service.login(new LoginRequest("a@test.com", "password123"));

        assertThat(response.token()).isEqualTo("TOKEN");
    }
}