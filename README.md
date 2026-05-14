# Books API

A small RESTful service for managing books, persisted in MySQL. Built with Spring Boot 4.

The API exchanges `publishedDate` in the **Buddhist calendar** (Buddhist Era, `BE = CE + 543`) on both request and response. Storage is Gregorian.

## Tech stack

- Java 17, Spring Boot 4.0.6
- Spring MVC, Spring Data JPA (Hibernate), Spring Validation
- MySQL 8.x, Flyway for migrations
- Lombok
- Jackson 3 (`tools.jackson.*`) for HTTP message conversion
- JUnit 5 + Testcontainers (MySQL) for integration tests

## Prerequisites

- Java 17+
- Docker (for MySQL locally and for the integration test suite)
- The repo includes the Maven wrapper, so a separate Maven install is not required
- Set `JAVA_HOME` to a JDK 17 install before invoking `mvnw`

## Database setup

The schema is created automatically by Flyway when the application starts. You just need a running MySQL.

For local dev:

```bash
docker compose up -d mysql
```

This brings up MySQL 8.4 on `localhost:3306` with:

- database: `booksdb`
- user / password: `books` / `books`

Override with environment variables if needed: `MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASSWORD`.

## Running the server

On Windows / PowerShell:

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
.\mvnw.cmd spring-boot:run
```

On Linux / macOS:

```bash
./mvnw spring-boot:run
```

The server listens on `http://localhost:8080`.

## Running the tests

```bash
./mvnw.cmd test
```

The integration tests use Testcontainers — they will pull `mysql:8.4` on first run (a few minutes), then start an isolated MySQL container per test class. **Docker must be running.**

Test layers:

- `Buddhist*Test`, `PublishedYearValidatorTest`, `BookControllerWebMvcTest` — unit/slice tests, no Docker required
- `BooksApiApplicationTests`, `BooksApiIntegrationTest`, `QueryPlanIntegrationTest` — Testcontainers, require Docker

## API

### `POST /books`

Create a book. `publishedDate` is in Buddhist Era.

```bash
curl -X POST http://localhost:8080/books \
  -H "Content-Type: application/json" \
  -d '{
    "title":         "ก้าวกล้าก้าวกระโดด",
    "author":        "Somchai",
    "publishedDate": "2569-05-14"
  }'
```

Success — `201 Created`, `Location: /books/42`:

```json
{
  "id":            42,
  "title":         "ก้าวกล้าก้าวกระโดด",
  "author":        "Somchai",
  "publishedDate": "2569-05-14"
}
```

### `GET /books?author={authorName}`

List all books by an exact author match. Author lookup is indexed; no full table scan.

```bash
curl "http://localhost:8080/books?author=Somchai"
```

Success — `200 OK`:

```json
[
  { "id": 1, "title": "...", "author": "Somchai", "publishedDate": "2569-05-14" },
  { "id": 7, "title": "...", "author": "Somchai", "publishedDate": "2570-01-02" }
]
```

Returns `[]` (200) when no books match.

### Validation errors

All errors are RFC 7807 `application/problem+json`. Example — POST with an empty title and a year before 1543 BE:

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

## Buddhist calendar

Wire format is `yyyy-MM-dd` with the year in Buddhist Era. The server subtracts 543 on input and adds 543 on output. Storage is always Gregorian (`DATE` in MySQL).

| Calendar | Year |
|----------|------|
| BE       | 2569 |
| CE       | 2026 |

The validation rule "year > 1000 and ≤ current year" is applied in CE after conversion; error messages are worded in BE so the user sees the same calendar they sent (1543 BE = 1000 CE).

## Project structure

```
src/main/java/com/example/booksapi/
  domain/         JPA entity (Book)
  repository/     Spring Data repository (BookRepository)
  service/        Business logic (BookService)
  web/            Controller, exception handler
  web/dto/        Request and response records
  web/buddhist/   @BuddhistEraDate marker + Jackson (de)serializers
  web/validation/ @ValidPublishedYear + validator
  config/         Clock bean

src/main/resources/
  application.yml
  db/migration/   Flyway SQL migrations

src/test/java/com/example/booksapi/
  support/                          Testcontainers base class
  web/buddhist/                     (de)serializer unit tests
  web/validation/                   validator unit tests
  web/BookControllerWebMvcTest      controller slice test (no DB)
  BooksApiApplicationTests          context-loads smoke test (Testcontainers)
  BooksApiIntegrationTest           POST + GET round-trip tests (Testcontainers)
  QueryPlanIntegrationTest          EXPLAIN-based index verification (Testcontainers)
```

## Design and plan

The full design spec and implementation plan are tracked in the repository:

- `docs/superpowers/specs/2026-05-14-books-api-design.md` — design / requirements
- `docs/superpowers/plans/2026-05-14-books-api.md` — task-by-task implementation plan
