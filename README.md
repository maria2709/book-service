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
