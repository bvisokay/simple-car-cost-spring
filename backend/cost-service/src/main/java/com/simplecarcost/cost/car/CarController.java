package com.simplecarcost.cost.car;

import java.math.BigDecimal;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.simplecarcost.cost.activity.ActivityEvent.Type;
import com.simplecarcost.cost.activity.ActivityLog;
import com.simplecarcost.cost.user.Settings;
import com.simplecarcost.cost.user.UserRepository;
import com.simplecarcost.cost.web.InvalidFieldException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class CarController {

    record CarView(UUID id, String description, int price, int miles, String link, OffsetDateTime createdAt,
                   Integer remainingMonths, BigDecimal costPerRemainingMonth) {
        static CarView of(Car car, Settings settings) {
            var estimate = CostEstimate.of(car.price(), car.miles(), settings);
            return new CarView(car.id(), car.description(), car.price(), car.miles(), car.link(), car.createdAt(),
                    estimate.remainingMonths(), estimate.costPerRemainingMonth());
        }
    }

    record EstimateView(String description, int price, int miles, String link,
                        Integer remainingMonths, BigDecimal costPerRemainingMonth) {}

    record ImportLine(@NotBlank String line) {}

    private final CarRepository cars;
    private final UserRepository users;
    private final Validator validator;
    private final ActivityLog activity;

    CarController(CarRepository cars, UserRepository users, Validator validator, ActivityLog activity) {
        this.cars = cars;
        this.users = users;
        this.validator = validator;
        this.activity = activity;
    }

    /// The test drive: calculates with the default settings and stores nothing.
    @PostMapping("/api/v1/estimates")
    EstimateView estimate(@Valid @RequestBody CarInput car) {
        var estimate = CostEstimate.of(car.price(), car.miles(), Settings.DEFAULT);
        return new EstimateView(car.description(), car.price(), car.miles(), car.link(),
                estimate.remainingMonths(), estimate.costPerRemainingMonth());
    }

    @GetMapping("/api/v1/cars")
    List<CarView> list(@AuthenticationPrincipal Jwt jwt) {
        var settings = settings(jwt);
        return cars.findAll(owner(jwt)).stream().map(car -> CarView.of(car, settings)).toList();
    }

    @GetMapping("/api/v1/cars/{id}")
    CarView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return CarView.of(cars.find(owner(jwt), id).orElseThrow(CarController::notFound), settings(jwt));
    }

    @PostMapping("/api/v1/cars")
    ResponseEntity<CarView> add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CarInput input) {
        var settings = settings(jwt);
        var car = cars.insert(owner(jwt), input);
        activity.record(owner(jwt), Type.CAR_ADDED, car.description());
        return ResponseEntity.created(URI.create("/api/v1/cars/" + car.id())).body(CarView.of(car, settings));
    }

    /// Quick import: one `description, price, miles, link` line, where the link is optional.
    @PostMapping("/api/v1/cars/import")
    ResponseEntity<CarView> importLine(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ImportLine body) {
        // Limit of 4, so a comma inside the link stays part of the link.
        var parts = body.line().split(",", 4);
        if (parts.length < 3) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "line", "Expected: description, price, miles, link");
        }
        var input = new CarInput(parts[0], number("price", parts[1]), number("miles", parts[2]), parts.length > 3 ? parts[3] : null);
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return add(jwt, input);
    }

    @PutMapping("/api/v1/cars/{id}")
    CarView update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CarInput input) {
        var car = cars.update(owner(jwt), id, input).orElseThrow(CarController::notFound);
        activity.record(owner(jwt), Type.CAR_UPDATED, car.description());
        return CarView.of(car, settings(jwt));
    }

    @DeleteMapping("/api/v1/cars/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var car = cars.delete(owner(jwt), id).orElseThrow(CarController::notFound);
        activity.record(owner(jwt), Type.CAR_REMOVED, car.description());
    }

    private Settings settings(Jwt jwt) {
        return users.findSettings(owner(jwt))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue"));
    }

    private static UUID owner(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private static Integer number(String field, String text) {
        try {
            return Integer.valueOf(text.strip());
        } catch (NumberFormatException _) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, field, "must be a whole number");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Car not found");
    }
}
