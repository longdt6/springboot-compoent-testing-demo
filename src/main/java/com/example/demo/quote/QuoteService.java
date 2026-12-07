package com.example.demo.quote;

import com.example.demo.config.CacheNames;
import com.example.demo.quote.QuoteDtos.QuoteResponse;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class QuoteService {

    private final QuoteClient quoteClient;

    public QuoteService(QuoteClient quoteClient) {
        this.quoteClient = quoteClient;
    }

    public QuoteResponse getRandomQuote() {
        return quoteClient.fetchRandomQuote();
    }

    @Cacheable(cacheNames = CacheNames.QUOTES, key = "#id")
    public QuoteResponse getQuoteById(Long id) {
        return quoteClient.fetchQuoteById(id);
    }
}
