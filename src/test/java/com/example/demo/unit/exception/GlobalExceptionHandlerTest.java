package com.example.demo.unit.exception;

import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.exception.GlobalExceptionHandler.ErrorResponse;
import com.example.demo.exception.GreetingNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("onNotFound() returns 404 Not Found with exception message and timestamp")
    void shouldReturnNotFoundErrorResponse() {
        GreetingNotFoundException ex = new GreetingNotFoundException(99L);

        ResponseEntity<ErrorResponse> response = handler.onNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ErrorResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(404);
        assertThat(body.error()).isEqualTo("Not Found");
        assertThat(body.message()).isEqualTo("No greeting record exists for id=99");
        assertThat(body.timestamp()).isNotNull();
    }

    @Test
    @DisplayName("onValidationFailure() returns 400 Bad Request with field errors sorted and joined")
    void shouldReturnBadRequestWithSortedFieldErrors() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "createGreetingRequest");
        bindingResult.addError(new FieldError("createGreetingRequest", "recipient", "recipient must not be blank"));
        bindingResult.addError(new FieldError("createGreetingRequest", "message", "message must not be blank"));

        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.onValidationFailure(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ErrorResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(400);
        assertThat(body.error()).isEqualTo("Bad Request");
        assertThat(body.message())
                .isEqualTo("message: message must not be blank; recipient: recipient must not be blank");
        assertThat(body.timestamp()).isNotNull();
    }
}
