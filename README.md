# book-service

REST service for managing books on a shelf. See [docs/PLAN.md](docs/PLAN.md) for the full plan.

## Requirements

JDK 25. Maven is provided by the wrapper. If another JDK is your default, on macOS run:

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
```

## Commands

| Task | Command |
|---|---|
| Test | `./mvnw test` |
| Build and test | `./mvnw verify` |
| Run | `./mvnw spring-boot:run` |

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

Errors are returned as `application/problem+json`. Books are kept in memory for now, so they are lost when the app stops.
