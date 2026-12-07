package com.example.demo.unit.quote;

import com.example.demo.quote.QuoteClient;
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
class QuoteServiceTest {

    @Mock
    private QuoteClient quoteClient;

    @InjectMocks
    private QuoteService quoteService;

    @Test
    @DisplayName("getRandomQuote() delegates to QuoteClient")
    void shouldDelegateGetRandomQuote() {
        QuoteResponse expected = new QuoteResponse(1L, "Test quote", "Tester");
        when(quoteClient.fetchRandomQuote()).thenReturn(expected);

        QuoteResponse actual = quoteService.getRandomQuote();

        verify(quoteClient).fetchRandomQuote();
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    @DisplayName("getQuoteById() delegates to QuoteClient")
    void shouldDelegateGetQuoteById() {
        QuoteResponse expected = new QuoteResponse(7L, "Cached quote", "Author");
        when(quoteClient.fetchQuoteById(7L)).thenReturn(expected);

        QuoteResponse actual = quoteService.getQuoteById(7L);

        verify(quoteClient).fetchQuoteById(7L);
        assertThat(actual).isEqualTo(expected);
    }
}
