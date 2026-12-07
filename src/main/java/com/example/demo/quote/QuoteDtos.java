package com.example.demo.quote;

public final class QuoteDtos {

    private QuoteDtos() {
    }

    public record QuoteResponse(
            Long id,
            String quote,
            String author
    ) {
    }
}
