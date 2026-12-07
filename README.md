# Spring Boot Component Testing Demo

Project demo **Spring Boot 3.4 (Java 21, Maven)** cung cấp Greeting & Quote REST API kết nối **PostgreSQL** (Spring Data JPA + Flyway), **Redis** (Spring Cache), và gọi **External HTTP API** ([DummyJSON Quotes API](https://dummyjson.com/docs/quotes) bằng Spring `RestClient`), kèm theo bộ **Component Testing** hoàn chỉnh với `@SpringBootTest(RANDOM_PORT)`, **RestAssured**, **Testcontainers (PostgreSQL + Redis)**, và **WireMock**.

## Yêu cầu môi trường

- Java 21
- Maven 3.9+
- Docker (Docker Desktop / OrbStack / Colima) để chạy Testcontainers và PostgreSQL/Redis local

## Cấu trúc chính

- `src/main/java/com/example/demo/config/`: Cấu hình `RedisCacheManager` (JSON serializer cho Java `record` + `Instant`) và `RestClient` (timeout cho External API)
- `src/main/java/com/example/demo/greeting/`: Entity, Repository, DTOs, Service (cache Redis `@Cacheable`/`@CachePut`/`@CacheEvict`), REST Controller (`/api/v1/greetings`, bao gồm `POST /api/v1/greetings/inspired`)
- `src/main/java/com/example/demo/quote/`: `QuoteClient` (gọi DummyJSON bằng `RestClient`), `QuoteService` (cache Redis theo ID), `QuoteController` (`/api/v1/quotes`)
- `src/main/java/com/example/demo/exception/`: Custom exceptions (`GreetingNotFoundException`, `QuoteNotFoundException`, `ExternalApiException`) & `@RestControllerAdvice`
- `src/main/resources/db/migration/`: Flyway SQL migrations (`V1__create_greetings_table.sql`)
- `src/test/java/com/example/demo/unit/`: Unit test thuần (JUnit 5 + Mockito + MockRestServiceServer + AssertJ, không cần Spring Context hay Docker)
  - `greeting/`: `GreetingServiceTest`, `GreetingControllerTest`, `GreetingDtosTest`
  - `quote/`: `QuoteClientTest`, `QuoteServiceTest`, `QuoteControllerTest`
  - `exception/`: `GlobalExceptionHandlerTest`
- `src/test/java/com/example/demo/component/`: Component test full-flow với `@SpringBootTest(RANDOM_PORT)` + Testcontainers + WireMock
  - `TestcontainersConfig`: Khai báo `PostgreSQLContainer` (`postgres:16-alpine`) và Redis `GenericContainer` (`redis:7-alpine`) với `@ServiceConnection`
  - `BaseComponentTest`: Base class cấu hình `RANDOM_PORT`, `RestAssured`, singleton `WireMockServer`, và dọn sạch PostgreSQL + Redis + WireMock trước mỗi test
  - `GreetingComponentTest`: Kiểm chứng full flow HTTP -> Service -> PostgreSQL + Redis Cache (hit/update/evict) + External API (`POST /inspired`)
  - `QuoteComponentTest`: Kiểm chứng gọi External API qua WireMock (200, 404, 500, timeout) và chứng minh Redis cache chặn gọi trùng HTTP lần 2

## Chạy Unit Testing (không cần Docker)

```bash
mvn test
```

## Chạy Component Testing (cần Docker)

Bật Docker daemon trước, sau đó chạy:

```bash
mvn verify
```

> Lưu ý: `maven-surefire-plugin` chạy unit test (`*Test.java` trong `unit/`) ở `mvn test`, còn `maven-failsafe-plugin` chạy component test (`*ComponentTest.java` trong `component/`) ở `mvn verify`.

## Chạy ứng dụng Local

1. Khởi chạy PostgreSQL & Redis bằng Docker Compose:
   ```bash
   docker compose up -d
   ```
2. Khởi chạy Spring Boot:
   ```bash
   mvn spring-boot:run
   ```
3. Thử gọi API:
   ```bash
   # Hello endpoint
   curl "http://localhost:8080/api/v1/greetings/hello?name=Long"

   # Tạo và đọc Greeting (GET /{id} sẽ cache vào Redis)
   curl -X POST http://localhost:8080/api/v1/greetings \
     -H "Content-Type: application/json" \
     -d '{"recipient":"Long","message":"Hello Component Testing!"}'

   curl http://localhost:8080/api/v1/greetings/1

   # Gọi External Quote API thật (DummyJSON) — GET /quotes/{id} sẽ cache vào Redis
   curl http://localhost:8080/api/v1/quotes/random
   curl http://localhost:8080/api/v1/quotes/1

   # End-to-end: gọi DummyJSON lấy quote -> lưu PostgreSQL -> cache vào Redis
   curl -X POST http://localhost:8080/api/v1/greetings/inspired \
     -H "Content-Type: application/json" \
     -d '{"recipient":"Long"}'

   # Kiểm tra các key đang được cache trong Redis
   docker exec greeting-redis redis-cli KEYS '*'
   ```
