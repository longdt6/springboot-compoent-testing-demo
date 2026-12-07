package com.example.demo.unit.quote;

import com.example.demo.exception.ExternalApiException;
import com.example.demo.exception.QuoteNotFoundException;
import com.example.demo.quote.QuoteClient;
import com.example.demo.quote.QuoteDtos.QuoteResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class QuoteClientTest {

    private MockRestServiceServer mockServer;
    private QuoteClient quoteClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://dummyjson.com");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        quoteClient = new QuoteClient(builder.build());
    }

    @Test
    @DisplayName("fetchRandomQuote() deserializes QuoteResponse on 200 OK")
    void shouldFetchRandomQuote() {
        mockServer.expect(requestTo("https://dummyjson.com/quotes/random"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        """
                        {"id": 1, "quote": "Code is poetry.", "author": "Anonymous"}
                        """,
                        MediaType.APPLICATION_JSON
                ));

        QuoteResponse result = quoteClient.fetchRandomQuote();

        assertThat(result).isEqualTo(new QuoteResponse(1L, "Code is poetry.", "Anonymous"));
        mockServer.verify();
    }

    @Test
    @DisplayName("fetchRandomQuote() throws ExternalApiException on 500 error")
    void shouldThrowExternalApiExceptionOnRandomQuoteServerError() {
        mockServer.expect(requestTo("https://dummyjson.com/quotes/random"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> quoteClient.fetchRandomQuote())
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("Failed to fetch random quote");
        mockServer.verify();
    }

    @Test
    @DisplayName("fetchQuoteById() deserializes QuoteResponse on 200 OK")
    void shouldFetchQuoteById() {
        mockServer.expect(requestTo("https://dummyjson.com/quotes/5"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        """
                        {"id": 5, "quote": "Keep it simple.", "author": "KISS"}
                        """,
                        MediaType.APPLICATION_JSON
                ));

        QuoteResponse result = quoteClient.fetchQuoteById(5L);

        assertThat(result).isEqualTo(new QuoteResponse(5L, "Keep it simple.", "KISS"));
        mockServer.verify();
    }

    @Test
    @DisplayName("fetchQuoteById() throws QuoteNotFoundException on 404 Not Found")
    void shouldThrowQuoteNotFoundOn404() {
        mockServer.expect(requestTo("https://dummyjson.com/quotes/999"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> quoteClient.fetchQuoteById(999L))
                .isInstanceOf(QuoteNotFoundException.class)
                .hasMessageContaining("999");
        mockServer.verify();
    }

    @Test
    @DisplayName("fetchQuoteById() throws ExternalApiException when quote body is blank")
    void shouldThrowExternalApiExceptionWhenQuoteTextIsBlank() {
        mockServer.expect(requestTo("https://dummyjson.com/quotes/2"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        """
                        {"id": 2, "quote": "   ", "author": "Nobody"}
                        """,
                        MediaType.APPLICATION_JSON
                ));

        assertThatThrownBy(() -> quoteClient.fetchQuoteById(2L))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("empty response");
        mockServer.verify();
    }
}
