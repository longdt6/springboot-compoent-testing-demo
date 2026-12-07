package com.example.demo.component;

import com.example.demo.greeting.Greeting;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

class GreetingComponentTest extends BaseComponentTest {

    private static final String BASE_PATH = "/api/v1/greetings";

    @Test
    @DisplayName("GET /hello returns default Hello World greeting")
    void shouldReturnDefaultHelloWorld() {
        given()
                .when()
                .get(BASE_PATH + "/hello")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("greeting", equalTo("Hello, World!"));
    }

    @Test
    @DisplayName("GET /hello?name=Spring returns personalized greeting")
    void shouldReturnPersonalizedHello() {
        given()
                .queryParam("name", "Spring")
                .when()
                .get(BASE_PATH + "/hello")
                .then()
                .statusCode(200)
                .body("greeting", equalTo("Hello, Spring!"));
    }

    @Test
    @DisplayName("POST /greetings persists a new greeting in PostgreSQL and returns 201")
    void shouldCreateGreetingAndPersistInDatabase() {
        Map<String, String> requestBody = Map.of(
                "recipient", "Long",
                "message", "Welcome to Component Testing"
        );

        Long createdId = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("recipient", equalTo("Long"))
                .body("message", equalTo("Welcome to Component Testing"))
                .body("createdAt", notNullValue())
                .extract()
                .jsonPath()
                .getLong("id");

        Greeting stored = greetingRepository.findById(createdId).orElseThrow();
        assertThat(stored.getRecipient()).isEqualTo("Long");
        assertThat(stored.getMessage()).isEqualTo("Welcome to Component Testing");
        assertThat(stored.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("POST /greetings with blank fields returns 400 and does not save anything")
    void shouldRejectInvalidGreetingPayload() {
        Map<String, String> invalidBody = Map.of(
                "recipient", "   ",
                "message", ""
        );

        given()
                .contentType(ContentType.JSON)
                .body(invalidBody)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("error", equalTo("Bad Request"))
                .body("message", containsString("recipient"))
                .body("message", containsString("message"));

        assertThat(greetingRepository.count()).isZero();
    }

    @Test
    @DisplayName("GET /greetings lists all stored greetings ordered by ID")
    void shouldListAllGreetingsFromDatabase() {
        greetingRepository.save(new Greeting("Alice", "Good morning"));
        greetingRepository.save(new Greeting("Bob", "Good evening"));

        given()
                .when()
                .get(BASE_PATH)
                .then()
                .statusCode(200)
                .body("$", hasSize(2))
                .body("[0].recipient", equalTo("Alice"))
                .body("[0].message", equalTo("Good morning"))
                .body("[1].recipient", equalTo("Bob"))
                .body("[1].message", equalTo("Good evening"));
    }

    @Test
    @DisplayName("GET /greetings/{id} returns greeting when found and 404 when missing")
    void shouldGetGreetingByIdOrReturn404() {
        Greeting saved = greetingRepository.save(new Greeting("Charlie", "Hi there"));

        given()
                .when()
                .get(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(200)
                .body("id", equalTo(saved.getId().intValue()))
                .body("recipient", equalTo("Charlie"))
                .body("message", equalTo("Hi there"));

        given()
                .when()
                .get(BASE_PATH + "/{id}", 999999L)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"));
    }

    @Test
    @DisplayName("GET /greetings/{id} caches response in Redis and serves subsequent reads from Redis")
    void shouldCacheGreetingInRedisAndServeFromCache() {
        Greeting saved = greetingRepository.save(new Greeting("CacheUser", "Stored in Postgres first"));
        String cacheKey = "greetings::" + saved.getId();

        assertThat(stringRedisTemplate.hasKey(cacheKey)).isFalse();

        // First call: cache miss -> reads from PostgreSQL and populates Redis
        given()
                .when()
                .get(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(200)
                .body("recipient", equalTo("CacheUser"))
                .body("message", equalTo("Stored in Postgres first"));

        assertThat(stringRedisTemplate.hasKey(cacheKey)).isTrue();
        String cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
        assertThat(cachedJson).contains("CacheUser").contains("Stored in Postgres first");

        // Delete directly from PostgreSQL (bypassing service/cache) to prove 2nd call reads from Redis
        greetingRepository.deleteById(saved.getId());
        assertThat(greetingRepository.existsById(saved.getId())).isFalse();

        given()
                .when()
                .get(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(200)
                .body("id", equalTo(saved.getId().intValue()))
                .body("recipient", equalTo("CacheUser"))
                .body("message", equalTo("Stored in Postgres first"));
    }

    @Test
    @DisplayName("PUT /greetings/{id} updates PostgreSQL and refreshes Redis cache")
    void shouldUpdateGreetingAndPersistChanges() {
        Greeting saved = greetingRepository.save(new Greeting("Dave", "Initial message"));
        String cacheKey = "greetings::" + saved.getId();

        // Warm up Redis cache
        given()
                .when()
                .get(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(200);
        assertThat(stringRedisTemplate.opsForValue().get(cacheKey)).contains("Initial message");

        Map<String, String> updatePayload = Map.of(
                "recipient", "David",
                "message", "Updated message"
        );

        given()
                .contentType(ContentType.JSON)
                .body(updatePayload)
                .when()
                .put(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(200)
                .body("id", equalTo(saved.getId().intValue()))
                .body("recipient", equalTo("David"))
                .body("message", equalTo("Updated message"));

        Greeting reloaded = greetingRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getRecipient()).isEqualTo("David");
        assertThat(reloaded.getMessage()).isEqualTo("Updated message");

        String refreshedCache = stringRedisTemplate.opsForValue().get(cacheKey);
        assertThat(refreshedCache).contains("David").contains("Updated message");

        given()
                .contentType(ContentType.JSON)
                .body(updatePayload)
                .when()
                .put(BASE_PATH + "/{id}", 999999L)
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("DELETE /greetings/{id} removes record from PostgreSQL and evicts Redis cache")
    void shouldDeleteGreetingAndReturn404Subsequently() {
        Greeting saved = greetingRepository.save(new Greeting("Eve", "Temporary greeting"));
        String cacheKey = "greetings::" + saved.getId();

        // Warm up Redis cache
        given()
                .when()
                .get(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(200);
        assertThat(stringRedisTemplate.hasKey(cacheKey)).isTrue();

        given()
                .when()
                .delete(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(204);

        assertThat(greetingRepository.existsById(saved.getId())).isFalse();
        assertThat(stringRedisTemplate.hasKey(cacheKey)).isFalse();

        given()
                .when()
                .get(BASE_PATH + "/{id}", saved.getId())
                .then()
                .statusCode(404);

        given()
                .when()
                .delete(BASE_PATH + "/{id}", 999999L)
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("POST /greetings/inspired fetches quote from External API, saves in PostgreSQL, and caches in Redis")
    void shouldCreateInspiredGreetingAcrossExternalApiPostgresAndRedis() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/random"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": 42,
                                  "quote": "Simplicity is the soul of efficiency.",
                                  "author": "Austin Freeman"
                                }
                                """)));

        Long createdId = given()
                .contentType(ContentType.JSON)
                .body(Map.of("recipient", "Long"))
                .when()
                .post(BASE_PATH + "/inspired")
                .then()
                .statusCode(201)
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("recipient", equalTo("Long"))
                .body("message", equalTo("\"Simplicity is the soul of efficiency.\" — Austin Freeman"))
                .body("createdAt", notNullValue())
                .extract()
                .jsonPath()
                .getLong("id");

        // Verify persisted in PostgreSQL
        Greeting stored = greetingRepository.findById(createdId).orElseThrow();
        assertThat(stored.getRecipient()).isEqualTo("Long");
        assertThat(stored.getMessage()).isEqualTo("\"Simplicity is the soul of efficiency.\" — Austin Freeman");

        // Verify cached in Redis
        String cacheKey = "greetings::" + createdId;
        assertThat(stringRedisTemplate.hasKey(cacheKey)).isTrue();
        assertThat(stringRedisTemplate.opsForValue().get(cacheKey))
                .contains("Simplicity is the soul of efficiency.")
                .contains("Austin Freeman");

        // Verify External API was called exactly once
        WIREMOCK_SERVER.verify(1, getRequestedFor(urlEqualTo("/quotes/random")));
    }

    @Test
    @DisplayName("POST /greetings/inspired returns 502 and persists nothing when External API fails")
    void shouldReturn502WhenExternalQuoteApiFailsDuringInspiredGreeting() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/random"))
                .willReturn(serverError()));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("recipient", "Long"))
                .when()
                .post(BASE_PATH + "/inspired")
                .then()
                .statusCode(502)
                .body("status", equalTo(502))
                .body("error", equalTo("Bad Gateway"))
                .body("message", containsString("external API"));

        assertThat(greetingRepository.count()).isZero();
    }
}
