# Books API — Design

**Status:** Approved, ready for implementation planning
**Date:** 2026-05-14
**Source brief:** `task.pdf`

## 1. Purpose

A small RESTful service for managing books, persisted in MySQL. Two endpoints:

- `GET /books?author={authorName}` — list books by exact author match.
- `POST /books` — create a book.

`publishedDate` is exchanged in the **Buddhist calendar** (Buddhist Era, `BE = CE + 543`) on both request and response. Storage is Gregorian.

## 2. Stack

- Java 17, Spring Boot 4.0.6
- Spring MVC, Spring Data JPA (Hibernate), Spring Validation
- MySQL 8.x, Flyway for schema migrations
- Lombok (already on the POM) for boilerplate
- JUnit 5 + Testcontainers (MySQL) for integration tests

## 3. Architecture

Three-layer slice with strict boundaries. Calendar conversion lives only at the JSON boundary; the domain and persistence layers know nothing about Buddhist dates.

```
HTTP request
   │
   ▼
BookController       @RestController, @Valid on DTO
   │
   ▼
BookService          @Service, @Transactional
   │
   ▼
BookRepository       extends JpaRepository<Book, Long>; findByAuthor(String)
   │
   ▼
MySQL `books` table  schema owned by Flyway
```

**Cross-cutting:**

- `@BuddhistEraDate` annotation + Jackson (de)serializer pair — calendar conversion at the JSON boundary only.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) — maps validation, missing-param, malformed-JSON, and fallback errors to RFC 7807 `ProblemDetail`.
- `application.yml` (prod-facing defaults, env-overridable) and `application-test.yml` (test profile).

**Package layout** under `com.example.booksapi`:

```
config/         BuddhistEraDateConfig, JacksonConfig (if needed)
domain/         Book entity
repository/     BookRepository
service/        BookService
web/            BookController, request/response DTOs, GlobalExceptionHandler
web/buddhist/   @BuddhistEraDate annotation, BuddhistEraDate(De)serializer
```

## 4. Data model and schema

### 4.1 JPA entity

```java
@Entity
@Table(name = "books",
       indexes = @Index(name = "idx_books_author", columnList = "author"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String author;

    @Column(name = "published_date", nullable = false)
    private LocalDate publishedDate;   // Gregorian; never BE in the entity
}
```

### 4.2 Flyway migration

`src/main/resources/db/migration/V1__create_books.sql`:

```sql
CREATE TABLE books (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    title          VARCHAR(512) NOT NULL,
    author         VARCHAR(255) NOT NULL,
    published_date DATE         NOT NULL,
    PRIMARY KEY (id),
    KEY idx_books_author (author)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

- `idx_books_author` is what the task's "avoid full table scans" requirement demands. With this index, `findByAuthor` becomes a B-tree `ref` lookup instead of `ALL` (full scan).
- `VARCHAR(255)` for `author` keeps the index well within InnoDB key-length limits on utf8mb4.
- `published_date` is MySQL `DATE`, Gregorian. BE conversion never reaches storage.
- The JPA `@Index` annotation is informational only; Flyway is the source of truth for schema.

## 5. API contract

### 5.1 POST /books

Request body:

```json
{
  "title":         "ก้าวกล้าก้าวกระโดด",
  "author":        "Somchai",
  "publishedDate": "2569-05-14"
}
```

Success response `201 Created`, `Location: /books/{id}`:

```json
{
  "id":            42,
  "title":         "ก้าวกล้าก้าวกระโดด",
  "author":        "Somchai",
  "publishedDate": "2569-05-14"
}
```

### 5.2 GET /books?author={authorName}

Success response `200 OK`:

```json
[
  { "id": 1, "title": "...", "author": "Somchai", "publishedDate": "2569-05-14" },
  { "id": 7, "title": "...", "author": "Somchai", "publishedDate": "2570-01-02" }
]
```

- Returns `[]` (200) when no books match — listing endpoints do not 404.
- Missing `author` parameter → 400 ProblemDetail (`MissingServletRequestParameterException`).
- Author match is exact (case-sensitive). Out of scope: partial match, case-insensitive search, pagination.

### 5.3 DTOs

```java
public record CreateBookRequest(
    @NotBlank(message = "title must not be blank")
    String title,

    @NotBlank(message = "author must not be blank")
    String author,

    @NotNull(message = "publishedDate is required")
    @BuddhistEraDate
    @ValidPublishedYear
    LocalDate publishedDate                       // Gregorian after deserialization
) {}

public record BookResponse(
    Long id,
    String title,
    String author,
    @BuddhistEraDate LocalDate publishedDate      // Gregorian internally, serialized as BE
) {}
```

## 6. Buddhist date handling

Approach: **per-field Jackson annotation**, scoped to opt-in fields only. Domain and persistence layers stay calendar-agnostic.

### 6.1 The `@BuddhistEraDate` annotation

```java
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonDeserialize(using = BuddhistEraDateDeserializer.class)
@JsonSerialize(using = BuddhistEraDateSerializer.class)
public @interface BuddhistEraDate {}
```

### 6.2 Behaviour

- **Deserializer**: parses `yyyy-MM-dd`, takes the year, subtracts 543, builds a Gregorian `LocalDate`. Malformed input throws `JsonMappingException` → 400 ProblemDetail.
- **Serializer**: takes a Gregorian `LocalDate`, adds 543 to the year, writes `yyyy-MM-dd`.
- Wire format is `yyyy-MM-dd` with BE year (e.g., `2569-05-14`). Field name stays `publishedDate`.

### 6.3 Why per-field over global

A global Jackson module overriding `LocalDate` would silently make every future `LocalDate` BE — a trap for anyone adding `createdAt`, audit timestamps, etc. The annotation keeps BE semantics localized and discoverable.

## 7. Validation

- `@NotBlank` on `title` and `author`.
- `@NotNull` on `publishedDate` (separate from `@NotBlank` because `LocalDate` is not a string).
- `@ValidPublishedYear` runs **after** Jackson deserialization, so it sees the Gregorian year. The rule is:

  ```
  year > 1000  &&  year <= Year.now().getValue()
  ```

  This sidesteps any ambiguity about whether the task's `>1000` rule is in BE or CE — it is CE post-conversion.

- The user-facing error message is worded in **BE terms** for consistency with the calendar the user submitted:

  > "publishedDate year must be greater than 1543 and not in the future"

  (1543 BE = 1000 CE.) The user sees the same calendar in both input and error.

```java
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PublishedYearValidator.class)
public @interface ValidPublishedYear {
    String message() default "publishedDate year must be greater than 1543 and not in the future";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

## 8. Error handling

All error responses follow **RFC 7807** (`application/problem+json`) via Spring's `ProblemDetail`.

### 8.1 `GlobalExceptionHandler`

Handlers for:

- `MethodArgumentNotValidException` → 400, `errors` array of `{ field, message }`.
- `ConstraintViolationException` → 400, same shape.
- `HttpMessageNotReadableException` → 400, malformed JSON / malformed BE date.
- `MissingServletRequestParameterException` → 400, missing required query param.
- `Exception` (fallback) → 500, no stack trace leaked.

### 8.2 Example error responses

POST with empty title and BE year 500:

```json
{
  "type":   "about:blank",
  "title":  "Validation failed",
  "status": 400,
  "detail": "Request validation failed",
  "errors": [
    { "field": "title",         "message": "title must not be blank" },
    { "field": "publishedDate", "message": "publishedDate year must be greater than 1543 and not in the future" }
  ]
}
```

POST with `"publishedDate": "not-a-date"`:

```json
{
  "type":   "about:blank",
  "title":  "Malformed JSON",
  "status": 400,
  "detail": "publishedDate must be in yyyy-MM-dd format"
}
```

GET `/books` with no `author` param:

```json
{
  "type":   "about:blank",
  "title":  "Missing parameter",
  "status": 400,
  "detail": "Required parameter 'author' is missing"
}
```

## 9. Testing

### 9.1 Slice / unit tests

- `BuddhistEraDateSerializerTest` — JSON-level round-trip: `2569-05-14` ↔ Gregorian `LocalDate.of(2026, 5, 14)`, plus malformed inputs.
- `PublishedYearValidatorTest` — boundary cases:
  - year 1000 → reject
  - year 1001 → accept
  - `Year.now()` → accept
  - `Year.now() + 1` → reject
  - null → not the validator's job; covered by `@NotNull`.
- `BookControllerWebMvcTest` (`@WebMvcTest`) — mocks `BookService`; verifies controller wiring, validation error shape, and that the `@BuddhistEraDate` annotation is engaged on request and response. No DB.

### 9.2 Integration tests (Testcontainers + real MySQL)

`AbstractIntegrationTest` base class:

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
abstract class AbstractIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
        .withReuse(true);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      mysql::getJdbcUrl);
        r.add("spring.datasource.username", mysql::getUsername);
        r.add("spring.datasource.password", mysql::getPassword);
    }
}
```

Flyway runs against the container on startup, so the schema under test is exactly the production migration.

Test cases in `BooksApiIntegrationTest`:

| # | Scenario                                          | Expect                                                                 |
|---|---------------------------------------------------|------------------------------------------------------------------------|
| 1 | POST valid book, BE 2569-05-14                    | 201, body echoes BE; row exists in MySQL with Gregorian 2026-05-14     |
| 2 | POST then GET round-trip by author                | GET returns 200 with the just-saved book in BE                         |
| 3 | GET unknown author                                | 200, `[]`                                                              |
| 4 | GET missing `author` param                        | 400, ProblemDetail                                                     |
| 5 | POST empty title                                  | 400, error mentions `title`                                            |
| 6 | POST empty author                                 | 400, error mentions `author`                                           |
| 7 | POST year 1000 (BE 1543)                          | 400, BE-worded year message                                            |
| 8 | POST year > current (BE current+1)                | 400, BE-worded year message                                            |
| 9 | POST malformed BE date `"abc"`                    | 400, malformed-JSON ProblemDetail                                      |
| 10| POST multiple books, GET by shared author         | returns all rows, in insertion order                                   |
| 11| `EXPLAIN SELECT … WHERE author=?` query plan      | shows `ref` access on `idx_books_author`, not `ALL` (full scan)        |

Test #11 directly verifies the task's "avoid full table scans" requirement.

## 10. Configuration

### 10.1 Maven additions (`pom.xml`)

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
<dependency>
  <groupId>com.mysql</groupId>
  <artifactId>mysql-connector-j</artifactId>
  <scope>runtime</scope>
</dependency>
<dependency>
  <groupId>org.flywaydb</groupId>
  <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
  <groupId>org.flywaydb</groupId>
  <artifactId>flyway-mysql</artifactId>
</dependency>

<!-- test scope -->
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>junit-jupiter</artifactId>
  <scope>test</scope>
</dependency>
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>mysql</artifactId>
  <scope>test</scope>
</dependency>
```

Versions inherited from `spring-boot-starter-parent 4.0.6` where possible; Testcontainers pinned via `testcontainers-bom` in `<dependencyManagement>`.

### 10.2 `application.yml`

Replaces the existing `application.properties`.

```yaml
spring:
  application:
    name: books-api
  datasource:
    url:      ${MYSQL_URL:jdbc:mysql://localhost:3306/booksdb}
    username: ${MYSQL_USER:books}
    password: ${MYSQL_PASSWORD:books}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true
  jackson:
    deserialization:
      fail-on-unknown-properties: true
```

Key choices: `ddl-auto=validate` (Flyway owns schema; JPA only checks alignment), `open-in-view=false` (predictable transaction boundaries), strict Jackson on unknown fields.

### 10.3 `application-test.yml`

Datasource is injected by Testcontainers via `@DynamicPropertySource`; this file just nudges Flyway and logging.

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    clean-disabled: false
logging:
  level:
    org.hibernate.SQL: DEBUG
```

### 10.4 `docker-compose.yml` for local dev

```yaml
services:
  mysql:
    image: mysql:8.4
    environment:
      MYSQL_DATABASE: booksdb
      MYSQL_USER: books
      MYSQL_PASSWORD: books
      MYSQL_ROOT_PASSWORD: root
    ports: [ "3306:3306" ]
```

Local devs run `docker compose up -d mysql` once and the app picks it up. CI/tests use Testcontainers and do not need this file.

## 11. README contents

The implementation must produce a `README.md` with these sections:

1. Overview & tech stack
2. Prerequisites — Java 17, Maven (or `mvnw`), Docker
3. Database setup — `docker compose up -d mysql` (Flyway auto-creates the table on app start)
4. Run the server — `./mvnw spring-boot:run`
5. Run the tests — `./mvnw test` (Testcontainers pulls MySQL image on first run)
6. API examples — full `curl` commands for POST and GET, request/response bodies, including a validation-error example
7. Buddhist calendar note — short paragraph explaining BE-in / BE-out and the conversion (`BE = CE + 543`)
8. Project structure — short tree

## 12. Status codes summary

| Code | When                                                                  |
|------|-----------------------------------------------------------------------|
| 200  | GET success (including empty `[]`)                                    |
| 201  | POST success; `Location` header points to the new resource            |
| 400  | Validation, missing param, malformed JSON, malformed BE date          |
| 500  | Fallback; deliberate, no stack trace leaked                           |

## 13. Out of scope

The following are deliberately not in this design and should not be added during implementation:

- Authentication / authorization.
- Pagination, sorting, or partial/case-insensitive author search.
- PUT / DELETE / GET-by-id endpoints.
- A second BE/CE response field for clients that want both.
- Caching, rate limiting, observability beyond default Spring Boot logging.
- CI/CD configuration.

## 14. Workflow note

`git init` and local commits will be performed during implementation (feature branch, e.g., `feat/books-api`). The user handles the GitHub remote setup, push, and PR creation themselves.
