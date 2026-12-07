package com.example.demo.unit.greeting;

import com.example.demo.exception.GreetingNotFoundException;
import com.example.demo.greeting.Greeting;
import com.example.demo.greeting.GreetingDtos.CreateGreetingRequest;
import com.example.demo.greeting.GreetingDtos.CreateInspiredGreetingRequest;
import com.example.demo.greeting.GreetingDtos.GreetingResponse;
import com.example.demo.greeting.GreetingDtos.UpdateGreetingRequest;
import com.example.demo.greeting.GreetingRepository;
import com.example.demo.greeting.GreetingService;
import com.example.demo.quote.QuoteDtos.QuoteResponse;
import com.example.demo.quote.QuoteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GreetingServiceTest {

    @Mock
    private GreetingRepository repository;

    @Mock
    private QuoteService quoteService;

    @InjectMocks
    private GreetingService greetingService;

    @Test
    @DisplayName("create() trims recipient and message, persists entity, and returns mapped response")
    void shouldTrimInputAndCreateGreeting() {
        Instant createdAt = Instant.parse("2026-12-04T10:00:00Z");
        when(repository.save(any(Greeting.class))).thenAnswer(invocation -> {
            Greeting toSave = invocation.getArgument(0);
            return greetingWith(1L, toSave.getRecipient(), toSave.getMessage(), createdAt);
        });

        GreetingResponse response = greetingService.create(
                new CreateGreetingRequest("  Long  ", "  Hello Unit Test!  ")
        );

        ArgumentCaptor<Greeting> captor = ArgumentCaptor.forClass(Greeting.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getRecipient()).isEqualTo("Long");
        assertThat(captor.getValue().getMessage()).isEqualTo("Hello Unit Test!");

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.recipient()).isEqualTo("Long");
        assertThat(response.message()).isEqualTo("Hello Unit Test!");
        assertThat(response.createdAt()).isEqualTo(createdAt);
    }

    @Test
    @DisplayName("createInspired() fetches random quote, formats message, and persists greeting")
    void shouldCreateInspiredGreetingFromQuote() {
        Instant createdAt = Instant.parse("2026-12-07T10:00:00Z");
        when(quoteService.getRandomQuote()).thenReturn(
                new QuoteResponse(10L, "Stay hungry, stay foolish.", "Steve Jobs")
        );
        when(repository.save(any(Greeting.class))).thenAnswer(invocation -> {
            Greeting toSave = invocation.getArgument(0);
            return greetingWith(2L, toSave.getRecipient(), toSave.getMessage(), createdAt);
        });

        GreetingResponse response = greetingService.createInspired(
                new CreateInspiredGreetingRequest("  Long  ")
        );

        ArgumentCaptor<Greeting> captor = ArgumentCaptor.forClass(Greeting.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getRecipient()).isEqualTo("Long");
        assertThat(captor.getValue().getMessage()).isEqualTo("\"Stay hungry, stay foolish.\" — Steve Jobs");
        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.message()).isEqualTo("\"Stay hungry, stay foolish.\" — Steve Jobs");
    }

    @Test
    @DisplayName("createInspired() truncates message to 255 characters when external quote is too long")
    void shouldTruncateOverlongQuoteMessageTo255Chars() {
        String longQuote = "A".repeat(300);
        when(quoteService.getRandomQuote()).thenReturn(
                new QuoteResponse(11L, longQuote, "Long Author")
        );
        when(repository.save(any(Greeting.class))).thenAnswer(invocation -> {
            Greeting toSave = invocation.getArgument(0);
            return greetingWith(3L, toSave.getRecipient(), toSave.getMessage(), Instant.now());
        });

        GreetingResponse response = greetingService.createInspired(
                new CreateInspiredGreetingRequest("Alice")
        );

        assertThat(response.message()).hasSize(255).endsWith("...");
    }

    @Test
    @DisplayName("listAll() queries repository sorted by id ascending and maps all greetings")
    void shouldListAllGreetingsOrderedByIdAsc() {
        Instant t1 = Instant.parse("2026-12-04T09:00:00Z");
        Instant t2 = Instant.parse("2026-12-04T09:05:00Z");
        Sort expectedSort = Sort.by(Sort.Direction.ASC, "id");

        when(repository.findAll(expectedSort)).thenReturn(List.of(
                greetingWith(1L, "Alice", "Good morning", t1),
                greetingWith(2L, "Bob", "Good evening", t2)
        ));

        List<GreetingResponse> results = greetingService.listAll();

        verify(repository).findAll(expectedSort);
        assertThat(results).containsExactly(
                new GreetingResponse(1L, "Alice", "Good morning", t1),
                new GreetingResponse(2L, "Bob", "Good evening", t2)
        );
    }

    @Test
    @DisplayName("listAll() returns empty list when repository has no greetings")
    void shouldReturnEmptyListWhenNoGreetingsExist() {
        Sort expectedSort = Sort.by(Sort.Direction.ASC, "id");
        when(repository.findAll(expectedSort)).thenReturn(List.of());

        List<GreetingResponse> results = greetingService.listAll();

        verify(repository).findAll(expectedSort);
        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("getById() returns mapped response when greeting exists")
    void shouldReturnGreetingWhenFoundById() {
        Instant createdAt = Instant.parse("2026-12-04T10:15:00Z");
        Greeting entity = greetingWith(10L, "Charlie", "Hi there", createdAt);
        when(repository.findById(10L)).thenReturn(Optional.of(entity));

        GreetingResponse response = greetingService.getById(10L);

        assertThat(response).isEqualTo(new GreetingResponse(10L, "Charlie", "Hi there", createdAt));
    }

    @Test
    @DisplayName("getById() throws GreetingNotFoundException when id does not exist")
    void shouldThrowWhenGetByIdNotFound() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> greetingService.getById(42L))
                .isInstanceOf(GreetingNotFoundException.class)
                .hasMessage("No greeting record exists for id=42");
    }

    @Test
    @DisplayName("update() trims fields, saves existing entity, and preserves id and createdAt")
    void shouldUpdateExistingGreetingWithTrimmedFields() {
        Instant createdAt = Instant.parse("2026-12-04T08:00:00Z");
        Greeting existing = greetingWith(5L, "Dave", "Initial", createdAt);
        when(repository.findById(5L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        GreetingResponse updated = greetingService.update(
                5L,
                new UpdateGreetingRequest("  David  ", "  Updated message  ")
        );

        verify(repository).save(existing);
        assertThat(existing.getRecipient()).isEqualTo("David");
        assertThat(existing.getMessage()).isEqualTo("Updated message");
        assertThat(updated).isEqualTo(new GreetingResponse(5L, "David", "Updated message", createdAt));
    }

    @Test
    @DisplayName("update() throws GreetingNotFoundException and never saves when id is missing")
    void shouldThrowAndNotSaveWhenUpdatingMissingGreeting() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> greetingService.update(
                99L,
                new UpdateGreetingRequest("David", "Updated")
        ))
                .isInstanceOf(GreetingNotFoundException.class)
                .hasMessage("No greeting record exists for id=99");

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("remove() deletes greeting when id exists")
    void shouldDeleteGreetingWhenIdExists() {
        when(repository.existsById(7L)).thenReturn(true);

        greetingService.remove(7L);

        verify(repository).deleteById(7L);
    }

    @Test
    @DisplayName("remove() throws GreetingNotFoundException and never deletes when id is missing")
    void shouldThrowAndNotDeleteWhenRemovingMissingGreeting() {
        when(repository.existsById(88L)).thenReturn(false);

        assertThatThrownBy(() -> greetingService.remove(88L))
                .isInstanceOf(GreetingNotFoundException.class)
                .hasMessage("No greeting record exists for id=88");

        verify(repository, never()).deleteById(any());
    }

    private static Greeting greetingWith(Long id, String recipient, String message, Instant createdAt) {
        Greeting entity = new Greeting(recipient, message);
        ReflectionTestUtils.setField(entity, "id", id);
        ReflectionTestUtils.setField(entity, "createdAt", createdAt);
        return entity;
    }
}
