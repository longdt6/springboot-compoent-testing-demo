# Spring Boot Component Testing Demo

Project demo **Spring Boot 3.4 (Java 21, Maven)** cung cấp Hello World / Greeting REST API kết nối **PostgreSQL** (Spring Data JPA + Flyway), kèm theo bộ **Component Testing** hoàn chỉnh với `@SpringBootTest(RANDOM_PORT)`, **RestAssured**, và **Testcontainers**.

## Yêu cầu môi trường

- Java 21
- Maven 3.9+
- Docker (Docker Desktop / OrbStack / Colima) để chạy Testcontainers và PostgreSQL local

## Cấu trúc chính

- `src/main/java/com/example/demo/greeting/`: Entity, Repository, DTOs, Service, REST Controller (`/api/v1/greetings`)
- `src/main/java/com/example/demo/exception/`: Custom exception & `@RestControllerAdvice`
- `src/main/resources/db/migration/`: Flyway SQL migrations (`V1__create_greetings_table.sql`)
- `src/test/java/com/example/demo/unit/`: Unit test thuần (JUnit 5 + Mockito + AssertJ, không cần Spring Context hay Docker)
  - `greeting/`: `GreetingServiceTest`, `GreetingControllerTest`, `GreetingDtosTest`
  - `exception/`: `GlobalExceptionHandlerTest`
- `src/test/java/com/example/demo/component/`: Component test full-flow với `@SpringBootTest(RANDOM_PORT)` + Testcontainers
  - `TestcontainersConfig`: Khai báo `PostgreSQLContainer` với `@ServiceConnection`
  - `BaseComponentTest`: Base class cấu hình `RANDOM_PORT`, `RestAssured` và dọn dữ liệu trước mỗi test
  - `GreetingComponentTest`: Bộ component test kiểm chứng full flow HTTP -> Service -> DB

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

1. Khởi chạy PostgreSQL bằng Docker Compose:
   ```bash
   docker compose up -d
   ```
2. Khởi chạy Spring Boot:
   ```bash
   mvn spring-boot:run
   ```
3. Thử gọi API:
   ```bash
   curl "http://localhost:8080/api/v1/greetings/hello?name=Long"

   curl -X POST http://localhost:8080/api/v1/greetings \
     -H "Content-Type: application/json" \
     -d '{"recipient":"Long","message":"Hello Component Testing!"}'

   curl http://localhost:8080/api/v1/greetings
   ```
