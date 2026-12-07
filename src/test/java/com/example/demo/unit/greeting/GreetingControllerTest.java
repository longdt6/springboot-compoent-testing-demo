package com.example.demo.unit.greeting;

import com.example.demo.greeting.GreetingController;
import com.example.demo.greeting.GreetingDtos.CreateGreetingRequest;
import com.example.demo.greeting.GreetingDtos.CreateInspiredGreetingRequest;
import com.example.demo.greeting.GreetingDtos.GreetingResponse;
import com.example.demo.greeting.GreetingDtos.HelloResponse;
import com.example.demo.greeting.GreetingDtos.UpdateGreetingRequest;
import com.example.demo.greeting.GreetingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GreetingControllerTest {

    @Mock
    private GreetingService greetingService;

    @InjectMocks
    private GreetingController controller;

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t\n"})
    @DisplayName("sayHello() falls back to 'World' when name is blank")
    void shouldFallbackToWorldWhenNameIsBlank(String blankName) {
        HelloResponse response = controller.sayHello(blankName);

        assertThat(response).isEqualTo(new HelloResponse("Hello, World!"));
        verifyNoInteractions(greetingService);
    }

    @Test
    @DisplayName("sayHello() trims name and returns personalized greeting")
    void shouldTrimNameAndReturnPersonalizedHello() {
        HelloResponse response = controller.sayHello("  Long  ");

        assertThat(response).isEqualTo(new HelloResponse("Hello, Long!"));
        verifyNoInteractions(greetingService);
    }

    @Test
    @DisplayName("createGreeting() delegates to service and returns 201 Created with body")
    void shouldCreateGreetingWithCreatedStatus() {
        CreateGreetingRequest request = new CreateGreetingRequest("Long", "Hi");
        GreetingResponse created = new GreetingResponse(1L, "Long", "Hi", Instant.parse("2026-12-04T10:00:00Z"));
        when(greetingService.create(request)).thenReturn(created);

        ResponseEntity<GreetingResponse> response = controller.createGreeting(request);

        verify(greetingService).create(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(created);
    }

    @Test
    @DisplayName("createInspiredGreeting() delegates to service and returns 201 Created with body")
    void shouldCreateInspiredGreetingWithCreatedStatus() {
        CreateInspiredGreetingRequest request = new CreateInspiredGreetingRequest("Long");
        GreetingResponse created = new GreetingResponse(2L, "Long", "\"Quote\" — Author", Instant.parse("2026-12-07T10:00:00Z"));
        when(greetingService.createInspired(request)).thenReturn(created);

        ResponseEntity<GreetingResponse> response = controller.createInspiredGreeting(request);

        verify(greetingService).createInspired(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(created);
    }

    @Test
    @DisplayName("listGreetings() delegates to service and returns list")
    void shouldListGreetings() {
        List<GreetingResponse> expected = List.of(
                new GreetingResponse(1L, "Alice", "Hello", Instant.parse("2026-12-04T10:00:00Z"))
        );
        when(greetingService.listAll()).thenReturn(expected);

        List<GreetingResponse> actual = controller.listGreetings();

        verify(greetingService).listAll();
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    @DisplayName("fetchGreeting() delegates to service and returns response")
    void shouldFetchGreetingById() {
        GreetingResponse expected = new GreetingResponse(3L, "Bob", "Welcome", Instant.parse("2026-12-04T10:00:00Z"));
        when(greetingService.getById(3L)).thenReturn(expected);

        GreetingResponse actual = controller.fetchGreeting(3L);

        verify(greetingService).getById(3L);
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    @DisplayName("modifyGreeting() delegates to service and returns updated response")
    void shouldModifyGreeting() {
        UpdateGreetingRequest request = new UpdateGreetingRequest("Bob", "Updated");
        GreetingResponse updated = new GreetingResponse(3L, "Bob", "Updated", Instant.parse("2026-12-04T10:00:00Z"));
        when(greetingService.update(3L, request)).thenReturn(updated);

        GreetingResponse actual = controller.modifyGreeting(3L, request);

        verify(greetingService).update(3L, request);
        assertThat(actual).isEqualTo(updated);
    }

    @Test
    @DisplayName("removeGreeting() delegates to service and returns 204 No Content")
    void shouldRemoveGreetingWithNoContentStatus() {
        ResponseEntity<Void> response = controller.removeGreeting(5L);

        verify(greetingService).remove(5L);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
    }
}
