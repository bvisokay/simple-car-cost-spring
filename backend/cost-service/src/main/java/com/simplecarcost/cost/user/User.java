package com.simplecarcost.cost.user;

import java.util.UUID;

record User(UUID id, String username, String passwordHash) {}
