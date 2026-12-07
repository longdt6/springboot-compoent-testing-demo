package com.example.demo.greeting;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class GreetingDtos {

    private GreetingDtos() {
    }

    public record CreateGreetingRequest(
            @NotBlank(message = "recipient must not be blank")
            @Size(max = 100, message = "recipient must be at most 100 characters")
            String recipient,

            @NotBlank(message = "message must not be blank")
            @Size(max = 255, message = "message must be at most 255 characters")
            String message
    ) {
    }

    public record CreateInspiredGreetingRequest(
            @NotBlank(message = "recipient must not be blank")
            @Size(max = 100, message = "recipient must be at most 100 characters")
            String recipient
    ) {
    }

    public record UpdateGreetingRequest(
            @NotBlank(message = "recipient must not be blank")
            @Size(max = 100, message = "recipient must be at most 100 characters")
            String recipient,

            @NotBlank(message = "message must not be blank")
            @Size(max = 255, message = "message must be at most 255 characters")
            String message
    ) {
    }

    public record GreetingResponse(
            Long id,
            String recipient,
            String message,
            Instant createdAt
    ) {
        public static GreetingResponse from(Greeting entity) {
            return new GreetingResponse(
                    entity.getId(),
                    entity.getRecipient(),
                    entity.getMessage(),
                    entity.getCreatedAt()
            );
        }
    }

    public record HelloResponse(String greeting) {
    }
}
