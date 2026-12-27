package com.simplecarcost.cost.user;

import java.util.Map;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.simplecarcost.cost.activity.ActivityEvent.Type;
import com.simplecarcost.cost.activity.ActivityLog;
import com.simplecarcost.cost.security.SessionCookie;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class AuthController {
    record Login(@NotNull String username, @NotNull String password) {
        // Records print every field by default; keep the password out of logs.
        @Override
        public String toString() {
            return "Login[username=" + username + "]";
        }
    }

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final SessionCookie cookies;
    private final ActivityLog activity;
    private final RSAKey signingKey;
    private final String unknownUserHash;

    AuthController(UserRepository users, PasswordEncoder passwords, SessionCookie cookies, ActivityLog activity, RSAKey signingKey) {
        this.users = users;
        this.passwords = passwords;
        this.cookies = cookies;
        this.activity = activity;
        this.signingKey = signingKey;
        this.unknownUserHash = passwords.encode("no such user");
    }

    @PostMapping("/api/v1/auth/login")
    ResponseEntity<Void> login(@Valid @RequestBody Login body) {
        var user = users.findByUsername(UserController.normalize(body.username()));
        // Always run bcrypt, so response time does not reveal which usernames exist.
        var matches = passwords.matches(body.password(), user.map(User::passwordHash).orElse(unknownUserHash));
        if (user.isEmpty() || !matches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect username or password");
        }
        var id = user.get().id();
        activity.record(id, Type.SIGNED_IN, null);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookies.signIn(id).toString()).build();
    }

    @PostMapping("/api/v1/auth/logout")
    ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookies.signOut().toString()).build();
    }

    /// Public key only. insights-service uses it to verify sign-in cookies.
    @GetMapping("/.well-known/jwks.json")
    Map<String, Object> jwks() {
        return new JWKSet(signingKey.toPublicJWK()).toJSONObject();
    }
}
