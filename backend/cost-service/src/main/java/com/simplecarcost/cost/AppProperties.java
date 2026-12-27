package com.simplecarcost.cost;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(String jwtPrivateKeyPath, boolean cookieSecure, boolean activityEnabled) {}
