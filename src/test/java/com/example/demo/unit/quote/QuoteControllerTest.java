package com.example.demo.unit.quote;

import com.example.demo.quote.QuoteController;
import com.example.demo.quote.QuoteDtos.QuoteResponse;
import com.example.demo.quote.QuoteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuoteControllerTest {

    @Mock
    private QuoteService quoteService;

    @InjectMocks
    private QuoteController controller;

    @Test
    @DisplayName("fetchRandomQuote() delegates to QuoteService")
    void shouldFetchRandomQuote() {
        QuoteResponse expected = new QuoteResponse(1L, "Hello Quote", "Author");
        when(quoteService.getRandomQuote()).thenReturn(expected);

        QuoteResponse actual = controller.fetchRandomQuote();

        verify(quoteService).getRandomQuote();
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    @DisplayName("fetchQuoteById() delegates to QuoteService")
    void shouldFetchQuoteById() {
        QuoteResponse expected = new QuoteResponse(3L, "Specific Quote", "Author");
        when(quoteService.getQuoteById(3L)).thenReturn(expected);

        QuoteResponse actual = controller.fetchQuoteById(3L);

        verify(quoteService).getQuoteById(3L);
        assertThat(actual).isEqualTo(expected);
    }
}
