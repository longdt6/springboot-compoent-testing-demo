package com.example.demo.component;

import com.example.demo.greeting.GreetingRepository;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
public abstract class BaseComponentTest {

    @LocalServerPort
    protected int serverPort;

    @Autowired
    protected GreetingRepository greetingRepository;

    @BeforeEach
    void resetTestEnvironment() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = serverPort;
        greetingRepository.deleteAll();
    }
}
