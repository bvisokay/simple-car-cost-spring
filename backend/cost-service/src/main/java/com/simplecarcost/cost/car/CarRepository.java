package com.simplecarcost.cost.car;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/// Every query is limited to one owner, so another user's car looks the same as a missing one.
@Repository
class CarRepository {
    private static final String COLUMNS = "id, description, price, miles, link, created_at";
    private final JdbcClient db;

    CarRepository(JdbcClient db) {
        this.db = db;
    }

    List<Car> findAll(UUID ownerId) {
        return db.sql("SELECT " + COLUMNS + " FROM cars WHERE owner_id = ? ORDER BY created_at, id")
                .param(ownerId).query(Car.class).list();
    }

    Optional<Car> find(UUID ownerId, UUID id) {
        return db.sql("SELECT " + COLUMNS + " FROM cars WHERE owner_id = ? AND id = ?")
                .param(ownerId).param(id).query(Car.class).optional();
    }

    Car insert(UUID ownerId, CarInput car) {
        return db.sql("INSERT INTO cars (owner_id, description, price, miles, link) VALUES (?, ?, ?, ?, ?) RETURNING " + COLUMNS)
                .param(ownerId).param(car.description()).param(car.price()).param(car.miles()).param(car.link())
                .query(Car.class).single();
    }

    Optional<Car> update(UUID ownerId, UUID id, CarInput car) {
        return db.sql("""
                UPDATE cars SET description = ?, price = ?, miles = ?, link = ?, updated_at = now()
                WHERE owner_id = ? AND id = ? RETURNING\s""" + COLUMNS)
                .param(car.description()).param(car.price()).param(car.miles()).param(car.link())
                .param(ownerId).param(id)
                .query(Car.class).optional();
    }

    Optional<Car> delete(UUID ownerId, UUID id) {
        return db.sql("DELETE FROM cars WHERE owner_id = ? AND id = ? RETURNING " + COLUMNS)
                .param(ownerId).param(id).query(Car.class).optional();
    }
}
