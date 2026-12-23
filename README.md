# forge-playground-java

A tiny to-do REST API (Spring Boot, Spring Data JPA, H2 in-memory). It is the
first repository that Forge's droids work on, so it stays small, tested and
easy to read.

## Run and test

    ./mvnw test
    ./mvnw spring-boot:run          # http://localhost:8080/todos

To enable the H2 web console (disabled by default), activate the `dev` profile:

    ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

or set `--spring.profiles.active=dev` or environment variable `SPRING_PROFILES_ACTIVE=dev`. The console will be accessible at `http://localhost:8080/h2-console/`.

## Run in Docker

    docker build -t forge-playground-java .
    docker run --rm -p 8080:8080 forge-playground-java

## API

| Method | Path | Purpose |
|---|---|---|
| GET | /actuator/health | Liveness check |
| GET | /todos | List to-dos in creation order |
| POST | /todos | Create a to-do (`title` required, not blank, max 200 chars) |
| GET | /todos/{id} | Get one to-do (404 if missing) |
| PUT | /todos/{id} | Replace a to-do (404 if missing) |
| DELETE | /todos/{id} | Delete a to-do (404 if missing) |
