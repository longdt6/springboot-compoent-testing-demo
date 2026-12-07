package com.example.demo.greeting;

import com.example.demo.greeting.GreetingDtos.CreateGreetingRequest;
import com.example.demo.greeting.GreetingDtos.CreateInspiredGreetingRequest;
import com.example.demo.greeting.GreetingDtos.GreetingResponse;
import com.example.demo.greeting.GreetingDtos.HelloResponse;
import com.example.demo.greeting.GreetingDtos.UpdateGreetingRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/greetings")
public class GreetingController {

    private final GreetingService greetingService;

    public GreetingController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }

    @GetMapping("/hello")
    public HelloResponse sayHello(@RequestParam(name = "name", defaultValue = "World") String name) {
        String target = name.isBlank() ? "World" : name.trim();
        return new HelloResponse("Hello, " + target + "!");
    }

    @PostMapping
    public ResponseEntity<GreetingResponse> createGreeting(@Valid @RequestBody CreateGreetingRequest body) {
        GreetingResponse created = greetingService.create(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/inspired")
    public ResponseEntity<GreetingResponse> createInspiredGreeting(
            @Valid @RequestBody CreateInspiredGreetingRequest body
    ) {
        GreetingResponse created = greetingService.createInspired(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<GreetingResponse> listGreetings() {
        return greetingService.listAll();
    }

    @GetMapping("/{id}")
    public GreetingResponse fetchGreeting(@PathVariable("id") Long id) {
        return greetingService.getById(id);
    }

    @PutMapping("/{id}")
    public GreetingResponse modifyGreeting(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateGreetingRequest body
    ) {
        return greetingService.update(id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeGreeting(@PathVariable("id") Long id) {
        greetingService.remove(id);
        return ResponseEntity.noContent().build();
    }
}
