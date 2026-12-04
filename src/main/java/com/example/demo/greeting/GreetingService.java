package com.example.demo.greeting;

import com.example.demo.exception.GreetingNotFoundException;
import com.example.demo.greeting.GreetingDtos.CreateGreetingRequest;
import com.example.demo.greeting.GreetingDtos.GreetingResponse;
import com.example.demo.greeting.GreetingDtos.UpdateGreetingRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GreetingService {

    private final GreetingRepository repository;

    public GreetingService(GreetingRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public GreetingResponse create(CreateGreetingRequest payload) {
        Greeting entity = new Greeting(payload.recipient().trim(), payload.message().trim());
        Greeting persisted = repository.save(entity);
        return GreetingResponse.from(persisted);
    }

    public List<GreetingResponse> listAll() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(GreetingResponse::from)
                .toList();
    }

    public GreetingResponse getById(Long id) {
        Greeting found = repository.findById(id)
                .orElseThrow(() -> new GreetingNotFoundException(id));
        return GreetingResponse.from(found);
    }

    @Transactional
    public GreetingResponse update(Long id, UpdateGreetingRequest payload) {
        Greeting existing = repository.findById(id)
                .orElseThrow(() -> new GreetingNotFoundException(id));
        existing.setRecipient(payload.recipient().trim());
        existing.setMessage(payload.message().trim());
        return GreetingResponse.from(repository.save(existing));
    }

    @Transactional
    public void remove(Long id) {
        if (!repository.existsById(id)) {
            throw new GreetingNotFoundException(id);
        }
        repository.deleteById(id);
    }
}
