package com.example.demo.unit.greeting;

import com.example.demo.greeting.Greeting;
import com.example.demo.greeting.GreetingDtos.GreetingResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class GreetingDtosTest {

    @Test
    @DisplayName("GreetingResponse.from() maps all fields from Greeting entity")
    void shouldMapEntityToGreetingResponse() {
        Instant createdAt = Instant.parse("2026-12-04T12:30:00Z");
        Greeting entity = new Greeting("Alice", "Hello DTO");
        ReflectionTestUtils.setField(entity, "id", 15L);
        ReflectionTestUtils.setField(entity, "createdAt", createdAt);

        GreetingResponse response = GreetingResponse.from(entity);

        assertThat(response.id()).isEqualTo(15L);
        assertThat(response.recipient()).isEqualTo("Alice");
        assertThat(response.message()).isEqualTo("Hello DTO");
        assertThat(response.createdAt()).isEqualTo(createdAt);
    }
}
