package com.krikbuzz.auth;

import com.krikbuzz.user.Role;
import com.krikbuzz.user.User;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "krikbuzz-test-secret-key-0123456789-abcdefgh";

    private JwtService jwtService() {
        return new JwtService(SECRET, 60);
    }

    private User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Aman");
        user.setEmail("aman@example.com");
        user.setRole(Role.FAN);
        return user;
    }

    @Test
    void generatesAndParsesValidToken() {
        JwtService jwtService = jwtService();
        User user = user();
        String token = jwtService.generateToken(user);

        var claims = jwtService.parse(token);
        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwtService.role(claims.get())).isEqualTo("FAN");
    }

    @Test
    void rejectsInvalidTokens() {
        JwtService jwtService = jwtService();
        assertThat(jwtService.parse("not-a-token")).isEmpty();
        assertThat(jwtService.parse("")).isEmpty();
    }

    @Test
    void rejectsTokensSignedWithAnotherKey() {
        JwtService other = new JwtService("another-secret-key-0123456789-abcdefgh-zz", 60);
        String token = other.generateToken(user());
        assertThat(jwtService().parse(token)).isEmpty();
    }
}
