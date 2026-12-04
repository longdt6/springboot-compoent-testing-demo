package com.example.demo.exception;

public class GreetingNotFoundException extends RuntimeException {

    public GreetingNotFoundException(Long id) {
        super("No greeting record exists for id=" + id);
    }
}
