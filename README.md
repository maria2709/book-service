# book-service

REST service for managing books on a shelf. See [docs/PLAN.md](docs/PLAN.md) for the full plan.

## Requirements

JDK 25 and a running Docker (for the database and integration tests). Maven is provided by the wrapper. If another JDK is your default, on macOS run:

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
```

## Commands

| Task | Command |
|---|---|
| Unit and web tests (no Docker needed) | `./mvnw test` |
| All tests, coverage check and build | `./mvnw verify` |

`verify` fails if line coverage is below 80%. The report is in `target/site/jacoco/index.html`.

## Run with Docker

This needs only Docker, not Java. Create your settings file, open `.env` and set `DB_PASSWORD`, then start the app and its database:

```sh
cp .env.example .env
docker compose up --build --detach --wait
```

| Task | Command |
|---|---|
| Show logs | `docker compose logs --follow app` |
| Stop, keep the books | `docker compose down` |
| Stop, **delete all books** | `docker compose down --volumes` |

PostgreSQL uses `DB_PASSWORD` only when it creates the database, so changing it later in `.env` does not change the existing password.

## Run without Docker

Start PostgreSQL 18 on port 5432 with a `bookshelf` database owned by a `bookshelf` user, then:

```sh
export SPRING_DATASOURCE_PASSWORD='<your-password>'
./mvnw spring-boot:run
```

## Check that it works

Check the health endpoint:

```sh
curl http://localhost:8080/actuator/health
```

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/books` | Create a book |
| GET | `/books` | List all books |
| GET | `/books/{bookId}` | Get one book |
| PUT | `/books/{bookId}` | Replace a book |
| DELETE | `/books/{bookId}` | Delete a book |
| GET | `/books/count` | Count books |

```sh
curl -i -X POST http://localhost:8080/books \
  -H 'Content-Type: application/json' \
  -d '{"title":"Dune","author":"Frank Herbert","isbn":"9780441013593","publishedYear":1965}'
```

Errors are returned as `application/problem+json`. Books are stored in PostgreSQL. Flyway creates the schema from `src/main/resources/db/migration` when the app starts.
