# Stage 1: build the jar. Tests run separately, before the image is built.
FROM eclipse-temurin:25.0.5.1_2-jdk-alpine AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -Dmaven.test.skip=true

# Stage 2: the image we ship, with only a Java runtime and the jar.
FROM eclipse-temurin:25.0.5.1_2-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S -G app app
COPY --from=build /build/target/book-service-*.jar app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 --start-period=60s --start-interval=2s \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
