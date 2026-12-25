package com.example.meetingroom.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Provides a Clock so business logic does not depend on the server time zone and tests can fix "now".
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${app.time-zone}") ZoneId timeZone) {
        return Clock.system(timeZone);
    }
}
