package com.climbers.hub.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.mail")
public record ReservationMailProperties(boolean enabled, String from, String frontendBaseUrl) {
}
