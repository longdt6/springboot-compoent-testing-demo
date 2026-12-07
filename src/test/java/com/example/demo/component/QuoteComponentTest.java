package com.example.demo.component;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

class QuoteComponentTest extends BaseComponentTest {

    private static final String BASE_PATH = "/api/v1/quotes";

    @Test
    @DisplayName("GET /quotes/random fetches quote from External API via WireMock")
    void shouldFetchRandomQuoteFromExternalApi() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/random"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": 7,
                                  "quote": "Talk is cheap. Show me the code.",
                                  "author": "Linus Torvalds"
                                }
                                """)));

        given()
                .when()
                .get(BASE_PATH + "/random")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo(7))
                .body("quote", equalTo("Talk is cheap. Show me the code."))
                .body("author", equalTo("Linus Torvalds"));

        WIREMOCK_SERVER.verify(1, getRequestedFor(urlEqualTo("/quotes/random")));
    }

    @Test
    @DisplayName("GET /quotes/{id} caches External API response in Redis and avoids duplicate HTTP calls")
    void shouldCacheQuoteByIdInRedisAndOnlyCallExternalApiOnce() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": 1,
                                  "quote": "Your heart is the size of an ocean.",
                                  "author": "Rumi"
                                }
                                """)));

        String cacheKey = "quotes::1";
        assertThat(stringRedisTemplate.hasKey(cacheKey)).isFalse();

        // First call -> cache miss -> calls WireMock -> stores in Redis
        given()
                .when()
                .get(BASE_PATH + "/{id}", 1L)
                .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("quote", equalTo("Your heart is the size of an ocean."))
                .body("author", equalTo("Rumi"));

        assertThat(stringRedisTemplate.hasKey(cacheKey)).isTrue();
        assertThat(stringRedisTemplate.opsForValue().get(cacheKey))
                .contains("Your heart is the size of an ocean.")
                .contains("Rumi");

        // Second call -> cache hit -> served from Redis without calling WireMock again
        given()
                .when()
                .get(BASE_PATH + "/{id}", 1L)
                .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("quote", equalTo("Your heart is the size of an ocean."))
                .body("author", equalTo("Rumi"));

        WIREMOCK_SERVER.verify(1, getRequestedFor(urlEqualTo("/quotes/1")));
    }

    @Test
    @DisplayName("GET /quotes/{id} returns 404 and does not cache when External API returns 404")
    void shouldReturn404AndNotCacheWhenQuoteNotFound() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/9999"))
                .willReturn(notFound()));

        given()
                .when()
                .get(BASE_PATH + "/{id}", 9999L)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"))
                .body("message", containsString("9999"));

        assertThat(stringRedisTemplate.hasKey("quotes::9999")).isFalse();
    }

    @Test
    @DisplayName("GET /quotes/random returns 502 Bad Gateway when External API returns 500")
    void shouldReturn502WhenExternalApiReturnsServerError() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/random"))
                .willReturn(serverError()));

        given()
                .when()
                .get(BASE_PATH + "/random")
                .then()
                .statusCode(502)
                .body("status", equalTo(502))
                .body("error", equalTo("Bad Gateway"));
    }

    @Test
    @DisplayName("GET /quotes/random returns 502 Bad Gateway when External API times out")
    void shouldReturn502WhenExternalApiTimesOut() {
        WIREMOCK_SERVER.stubFor(get(urlEqualTo("/quotes/random"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withFixedDelay(1500)
                        .withBody("""
                                {
                                  "id": 99,
                                  "quote": "Too slow!",
                                  "author": "Timeout"
                                }
                                """)));

        given()
                .when()
                .get(BASE_PATH + "/random")
                .then()
                .statusCode(502)
                .body("status", equalTo(502))
                .body("error", equalTo("Bad Gateway"));
    }
}
