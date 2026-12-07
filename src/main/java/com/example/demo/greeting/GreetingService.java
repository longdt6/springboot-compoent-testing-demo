package com.example.demo.greeting;

import com.example.demo.config.CacheNames;
import com.example.demo.exception.GreetingNotFoundException;
import com.example.demo.greeting.GreetingDtos.CreateGreetingRequest;
import com.example.demo.greeting.GreetingDtos.CreateInspiredGreetingRequest;
import com.example.demo.greeting.GreetingDtos.GreetingResponse;
import com.example.demo.greeting.GreetingDtos.UpdateGreetingRequest;
import com.example.demo.quote.QuoteDtos.QuoteResponse;
import com.example.demo.quote.QuoteService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GreetingService {

    private static final int MAX_MESSAGE_LENGTH = 255;

    private final GreetingRepository repository;
    private final QuoteService quoteService;

    public GreetingService(GreetingRepository repository, QuoteService quoteService) {
        this.repository = repository;
        this.quoteService = quoteService;
    }

    @Transactional
    public GreetingResponse create(CreateGreetingRequest payload) {
        Greeting entity = new Greeting(payload.recipient().trim(), payload.message().trim());
        Greeting persisted = repository.save(entity);
        return GreetingResponse.from(persisted);
    }

    @Transactional
    @CachePut(cacheNames = CacheNames.GREETINGS, key = "#result.id()")
    public GreetingResponse createInspired(CreateInspiredGreetingRequest payload) {
        QuoteResponse quote = quoteService.getRandomQuote();
        String message = formatQuoteMessage(quote);
        Greeting entity = new Greeting(payload.recipient().trim(), message);
        Greeting persisted = repository.save(entity);
        return GreetingResponse.from(persisted);
    }

    public List<GreetingResponse> listAll() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(GreetingResponse::from)
                .toList();
    }

    @Cacheable(cacheNames = CacheNames.GREETINGS, key = "#id")
    public GreetingResponse getById(Long id) {
        Greeting found = repository.findById(id)
                .orElseThrow(() -> new GreetingNotFoundException(id));
        return GreetingResponse.from(found);
    }

    @Transactional
    @CachePut(cacheNames = CacheNames.GREETINGS, key = "#id")
    public GreetingResponse update(Long id, UpdateGreetingRequest payload) {
        Greeting existing = repository.findById(id)
                .orElseThrow(() -> new GreetingNotFoundException(id));
        existing.setRecipient(payload.recipient().trim());
        existing.setMessage(payload.message().trim());
        return GreetingResponse.from(repository.save(existing));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheNames.GREETINGS, key = "#id")
    public void remove(Long id) {
        if (!repository.existsById(id)) {
            throw new GreetingNotFoundException(id);
        }
        repository.deleteById(id);
    }

    private static String formatQuoteMessage(QuoteResponse quote) {
        String text = quote.quote().trim();
        String author = quote.author() == null ? "" : quote.author().trim();
        String formatted = author.isEmpty()
                ? "\"" + text + "\""
                : "\"" + text + "\" — " + author;
        if (formatted.length() <= MAX_MESSAGE_LENGTH) {
            return formatted;
        }
        return formatted.substring(0, MAX_MESSAGE_LENGTH - 3) + "...";
    }
}
