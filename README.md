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
| Run | `./mvnw spring-boot:run` |

`verify` fails if line coverage is below 80%. The report is in `target/site/jacoco/index.html`.

The app needs PostgreSQL. Choose a local password, start the database, then run the app in the same terminal:

```sh
export SPRING_DATASOURCE_PASSWORD=<choose-a-password>
docker run -d --name bookshelf-db -p 127.0.0.1:5432:5432 \
  -e POSTGRES_DB=bookshelf -e POSTGRES_USER=bookshelf \
  -e POSTGRES_PASSWORD="$SPRING_DATASOURCE_PASSWORD" \
  -v bookshelf-data:/var/lib/postgresql postgres:18.7-alpine
./mvnw spring-boot:run
```

Once running, check the health endpoint:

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
