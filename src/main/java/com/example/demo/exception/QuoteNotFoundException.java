package com.example.demo.exception;

public class QuoteNotFoundException extends RuntimeException {

    public QuoteNotFoundException(Long id) {
        super("No quote found in external API for id=" + id);
    }
}
