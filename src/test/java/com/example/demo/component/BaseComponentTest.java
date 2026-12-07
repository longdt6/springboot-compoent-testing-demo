package com.example.demo.component;

import com.example.demo.greeting.GreetingRepository;
import com.github.tomakehurst.wiremock.WireMockServer;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
public abstract class BaseComponentTest {

    protected static final WireMockServer WIREMOCK_SERVER;

    static {
        WIREMOCK_SERVER = new WireMockServer(wireMockConfig().dynamicPort());
        WIREMOCK_SERVER.start();
        Runtime.getRuntime().addShutdownHook(new Thread(WIREMOCK_SERVER::stop));
    }

    @DynamicPropertySource
    static void registerExternalApiProperties(DynamicPropertyRegistry registry) {
        registry.add("external.quote-api.base-url", WIREMOCK_SERVER::baseUrl);
        registry.add("external.quote-api.connect-timeout", () -> "1s");
        registry.add("external.quote-api.read-timeout", () -> "1s");
    }

    @LocalServerPort
    protected int serverPort;

    @Autowired
    protected GreetingRepository greetingRepository;

    @Autowired
    protected StringRedisTemplate stringRedisTemplate;

    @BeforeEach
    void resetTestEnvironment() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = serverPort;
        greetingRepository.deleteAll();
        flushRedis();
        WIREMOCK_SERVER.resetAll();
    }

    protected void flushRedis() {
        var connectionFactory = stringRedisTemplate.getConnectionFactory();
        if (connectionFactory != null) {
            try (RedisConnection connection = connectionFactory.getConnection()) {
                connection.serverCommands().flushDb();
            }
        }
    }
}
