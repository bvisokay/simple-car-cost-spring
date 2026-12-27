package com.simplecarcost.cost.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

import com.simplecarcost.cost.Limits;
import com.simplecarcost.cost.activity.ActivityEvent.Type;
import com.simplecarcost.cost.activity.ActivityLog;
import com.simplecarcost.cost.web.InvalidFieldException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/users")
class UserController {
    private static final int BCRYPT_MAX_BYTES = 72;

    record Registration(
            @NotNull @Size(min = Limits.USERNAME_MIN, max = Limits.USERNAME_MAX)
            @Pattern(regexp = "[a-z0-9]*", message = "can only contain letters and numbers") String username,
            @NotBlank @Email @Size(max = Limits.EMAIL_MAX) String email,
            @NotNull @Size(min = Limits.PASSWORD_MIN, max = Limits.PASSWORD_MAX) String password) {
        Registration {
            username = normalize(username);
            email = normalize(email);
        }

        // Records print every field by default; keep passwords out of logs.
        @Override
        public String toString() {
            return "Registration[username=" + username + "]";
        }
    }

    record PasswordChange(
            @NotNull String oldPassword,
            @NotNull @Size(min = Limits.PASSWORD_MIN, max = Limits.PASSWORD_MAX) String newPassword) {
        @Override
        public String toString() {
            return "PasswordChange[]";
        }
    }

    record UserView(UUID id, String username) {}

    record Availability(boolean available) {}

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final ActivityLog activity;

    UserController(UserRepository users, PasswordEncoder passwords, ActivityLog activity) {
        this.users = users;
        this.passwords = passwords;
        this.activity = activity;
    }

    static String normalize(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserView register(@Valid @RequestBody Registration body) {
        rejectTooManyBytes("password", body.password());
        try {
            var id = users.insert(body.username(), body.email(), passwords.encode(body.password()));
            activity.record(id, Type.REGISTERED, null);
            return new UserView(id, body.username());
        } catch (DuplicateKeyException ex) {
            // The database decides, so two simultaneous registrations cannot both succeed.
            throw String.valueOf(ex.getMessage()).contains("users_email_key")
                    ? new InvalidFieldException(HttpStatus.CONFLICT, "email", "That email is already registered")
                    : new InvalidFieldException(HttpStatus.CONFLICT, "username", "That username is already taken");
        }
    }

    @GetMapping("/availability")
    Availability availability(@RequestParam(required = false) String username, @RequestParam(required = false) String email) {
        if ((username == null) == (email == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give either username or email");
        }
        return new Availability(username != null
                ? !users.usernameExists(normalize(username))
                : !users.emailExists(normalize(email)));
    }

    @GetMapping("/me")
    UserView me(@AuthenticationPrincipal Jwt jwt) {
        var user = current(jwt);
        return new UserView(user.id(), user.username());
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PasswordChange body) {
        var user = current(jwt);
        rejectTooManyBytes("newPassword", body.newPassword());
        if (!passwords.matches(body.oldPassword(), user.passwordHash())) {
            throw new InvalidFieldException(HttpStatus.FORBIDDEN, "oldPassword", "Old password is incorrect");
        }
        if (body.oldPassword().equals(body.newPassword())) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "newPassword", "New and old password cannot match");
        }
        users.updatePassword(user.id(), passwords.encode(body.newPassword()));
        activity.record(user.id(), Type.PASSWORD_CHANGED, null);
    }

    @GetMapping("/me/settings")
    Settings settings(@AuthenticationPrincipal Jwt jwt) {
        return users.findSettings(userId(jwt)).orElseThrow(UserController::unknownUser);
    }

    @PutMapping("/me/settings")
    Settings updateSettings(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Settings body) {
        var user = current(jwt);
        users.updateSettings(user.id(), body);
        activity.record(user.id(), Type.SETTINGS_UPDATED, null);
        return body;
    }

    private User current(Jwt jwt) {
        return users.findById(userId(jwt)).orElseThrow(UserController::unknownUser);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    /// A valid cookie for a user who no longer exists, e.g. after a database reset.
    private static ResponseStatusException unknownUser() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
    }

    private static void rejectTooManyBytes(String field, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, field, "is too long");
        }
    }
}
