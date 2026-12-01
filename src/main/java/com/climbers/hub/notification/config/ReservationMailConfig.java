package com.climbers.hub.notification.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ReservationMailProperties.class)
public class ReservationMailConfig {
}
