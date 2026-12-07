package com.example.demo.quote;

import com.example.demo.exception.ExternalApiException;
import com.example.demo.exception.QuoteNotFoundException;
import com.example.demo.quote.QuoteDtos.QuoteResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class QuoteClient {

    private final RestClient quoteRestClient;

    public QuoteClient(RestClient quoteRestClient) {
        this.quoteRestClient = quoteRestClient;
    }

    public QuoteResponse fetchRandomQuote() {
        try {
            QuoteResponse response = quoteRestClient.get()
                    .uri("/quotes/random")
                    .retrieve()
                    .body(QuoteResponse.class);
            if (response == null || response.quote() == null || response.quote().isBlank()) {
                throw new ExternalApiException("Quote API returned an empty response");
            }
            return response;
        } catch (ExternalApiException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to fetch random quote from external API", ex);
        }
    }

    public QuoteResponse fetchQuoteById(Long id) {
        try {
            QuoteResponse response = quoteRestClient.get()
                    .uri("/quotes/{id}", id)
                    .retrieve()
                    .body(QuoteResponse.class);
            if (response == null || response.quote() == null || response.quote().isBlank()) {
                throw new ExternalApiException("Quote API returned an empty response for id=" + id);
            }
            return response;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new QuoteNotFoundException(id);
        } catch (ExternalApiException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to fetch quote id=" + id + " from external API", ex);
        }
    }
}
