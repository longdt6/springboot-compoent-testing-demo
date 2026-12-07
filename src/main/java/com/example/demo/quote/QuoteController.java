package com.example.demo.quote;

import com.example.demo.quote.QuoteDtos.QuoteResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/quotes")
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @GetMapping("/random")
    public QuoteResponse fetchRandomQuote() {
        return quoteService.getRandomQuote();
    }

    @GetMapping("/{id}")
    public QuoteResponse fetchQuoteById(@PathVariable("id") Long id) {
        return quoteService.getQuoteById(id);
    }
}
