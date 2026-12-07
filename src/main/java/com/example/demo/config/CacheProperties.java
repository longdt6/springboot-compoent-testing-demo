package com.example.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.cache")
public record CacheProperties(
        Duration greetingsTtl,
        Duration quotesTtl
) {
    public CacheProperties {
        if (greetingsTtl == null) {
            greetingsTtl = Duration.ofMinutes(5);
        }
        if (quotesTtl == null) {
            quotesTtl = Duration.ofMinutes(10);
        }
    }
}
