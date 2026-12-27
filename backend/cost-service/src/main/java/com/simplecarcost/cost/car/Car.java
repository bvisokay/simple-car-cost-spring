package com.simplecarcost.cost.car;

import java.time.OffsetDateTime;
import java.util.UUID;

record Car(UUID id, String description, int price, int miles, String link, OffsetDateTime createdAt) {}
