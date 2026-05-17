# URLShortener

Spring Boot URL shortener API backed by PostgreSQL.

## What Was Already There

The project already had the main pieces of a URL shortener:

- `UrlShortenerApplication`
  - Spring Boot application entry point.

- `UrlProcessorController`
  - Exposed REST routes under `/url`.
  - `POST /url/shorten` accepted a JSON request body and created a short URL.
  - `GET /url/{shortCode}` looked up the original URL and redirected to it.

- `URLProcessorService`
  - Contained the main shortening and lookup logic.
  - Used an in-memory `ConcurrentHashMap` cache.
  - Set short URL expiry to 3 minutes.
  - Extended expiry when a short URL was accessed.

- `UrlRepo`
  - Used `JdbcTemplate` to insert and query URL mappings in PostgreSQL.
  - Stored mappings in a `urlcodes` table.

- `UrlMapping`
  - Model for stored URL data:
    - `shortCode`
    - `originalUrl`
    - `createdAt`
    - `expiresAt`
    - `clickCount`
    - `lastAccessedAt`

- `UrlRequest`
  - Request body model with one field:
    - `url`

- `Base62`
  - Utility for Base62 encode/decode.

- `application.properties`
  - Configured the app to run on port `8081`.
  - Configured PostgreSQL connection:
    - database: `PracticeDB`
    - username: `postgres`
    - password: `postgres`

## Why Postman Was Getting 500

The 500 was caused by server-side exceptions that Spring was returning as generic internal server errors.

The main issues were:

- The app expected a PostgreSQL table named `urlcodes`, but the project did not include schema creation.
- The existing local `urlcodes` table was missing the `lastaccessedat` column.
- Re-posting an already stored `originalurl` could hit a database duplicate constraint and bubble up as a 500.
- Missing short codes used a generic `Exception`, which Spring converted into a 500.
- Invalid or empty URLs were not validated before repository work.

## What Was Added To Fix It

### Database Initialization

Added `src/main/resources/schema.sql`.

It creates the `urlcodes` table if it does not exist:

```sql
CREATE TABLE IF NOT EXISTS urlcodes (
    shortcode VARCHAR(32) PRIMARY KEY,
    originalurl TEXT NOT NULL,
    createdat TIMESTAMP NOT NULL,
    expiresat TIMESTAMP NOT NULL,
    clickcount BIGINT NOT NULL DEFAULT 0,
    lastaccessedat TIMESTAMP
);
```

It also updates existing tables that were missing the new column:

```sql
ALTER TABLE urlcodes ADD COLUMN IF NOT EXISTS lastaccessedat TIMESTAMP;
```

Enabled schema initialization in `application.properties`:

```properties
spring.sql.init.mode=always
```

### Dependency Cleanup

Changed the persistence dependency from JPA to JDBC:

```xml
<artifactId>spring-boot-starter-jdbc</artifactId>
```

The app uses `JdbcTemplate` directly and does not define JPA entities or Spring Data JPA repositories, so JDBC is the matching dependency.

### Controller Improvements

`POST /url/shorten` now returns:

- `201 Created` when a mapping is created or returned.
- A response body containing the `UrlMapping`.

`GET /url/{shortCode}` now:

- Returns `302 Found` with the `Location` header when the short code exists.
- Lets the service return `404 Not Found` when the short code does not exist.

### URL Validation

The service now validates the request before saving:

- `null` URL returns `400 Bad Request`.
- blank URL returns `400 Bad Request`.
- malformed or non-absolute URL returns `400 Bad Request`.

Valid request format:

```json
{
  "url": "https://example.com"
}
```

### Short Code Generation

The service now generates random 7-character Base62 short codes.

Allowed characters:

```text
0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz
```

The service retries up to 10 times if PostgreSQL reports a duplicate short code.

### Duplicate Original URL Handling

Before inserting a new row, the service checks whether the same `originalurl` already exists.

If it exists:

- the existing mapping is returned;
- the mapping is added back into the in-memory cache;
- the API does not return 500.

This fixes the common Postman case where the same URL is submitted multiple times.

### Repository Additions

`UrlRepo` now supports:

- inserting mappings with `lastaccessedat`;
- looking up by `shortcode`;
- looking up by `originalurl`;
- updating `expiresat` and `lastaccessedat` after access.

It also maps empty query results to `null`, so the service can convert missing short codes into `404 Not Found`.

## Current Runtime Behavior

### Create or Reuse Short URL

Request:

```http
POST http://localhost:8081/url/shorten
Content-Type: application/json

{"url":"https://example.com"}
```

Possible responses:

- `201 Created` with a `UrlMapping` body.
- `400 Bad Request` for missing or invalid `url`.
- `500 Internal Server Error` only if the server cannot create a short code after retries or another unexpected database/server issue occurs.

### Redirect

Request:

```http
GET http://localhost:8081/url/{shortCode}
```

Possible responses:

- `302 Found` with `Location: <originalUrl>`.
- `404 Not Found` if the short code does not exist.

### Cache Behavior

The service keeps an in-memory cache using `ConcurrentHashMap`.

On lookup:

- If the code is in cache and not expired, it returns from memory.
- If the code is not in cache, it queries PostgreSQL and then stores the mapping in cache.
- Expiry is extended to 3 minutes on access.

## How To Run

PostgreSQL must be running locally with:

- host: `localhost`
- port: `5432`
- database: `PracticeDB`
- username: `postgres`
- password: `postgres`

Start the app:

```bash
mvn spring-boot:run
```

The API runs on:

```text
http://localhost:8081
```

## Verification Done

Verified with:

```bash
mvn test
```

Manual API checks performed:

- `POST /url/shorten` with a new URL returned `201`.
- `POST /url/shorten` with an existing URL returned the existing mapping instead of 500.
- `GET /url/{shortCode}` returned `302` with a `Location` header.
- `GET /url/does-not-exist` returned `404`.
