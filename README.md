# Event Atlas

**Ayoub Ben Issa and Dhia Eddine Werda · IIT Sfax · 3CS1**

Development of Distributed Applications · Exam – Project · Event booking

Event Atlas issues one ticket per attendee per event. Two people can ask for the last seat at the same time. The event service decides who gets it, and the booking service keeps a stable reservation key so a lost response never costs a second seat.

## Start the demo

Install Docker with Compose v2 or later and use Linux containers. From the directory containing `docker-compose.yml`, run:

```sh
docker compose up --build
```

For a background start, use `docker compose up -d --build --wait`. Once all four services are healthy, open [the booking desk](http://localhost:8080). Check readiness with `docker compose ps`. The only published port is **127.0.0.1:8080**. The first build needs access to Maven Central and Docker Hub. Java and Maven are included in the build image.

The first launch seeds four fictional events. Add an attendee, book **Medina Jazz Nights**, then add another attendee to see that the event is sold out. Use **Create event** to run the same scenario again. The gateway serves the UI and forwards every API request. Use sample data only. This classroom demo has no authentication and all attendees are visible to everyone using the desk.

`docker compose down` stops the stack and retains each service's data. **`docker compose down -v` permanently removes all three project databases.** Only use it to reset disposable demo data. The event service seeds an empty database on startup unless `ATLAS_SAMPLES=false` is set on that service.

### Windows with HTTPS inspection

If Docker's Maven build reports a PKIX certificate error and a local product such as Avast inspects HTTPS traffic, the optional PowerShell helper accepts the thumbprint of the inspection root you already trust in the Windows Local Machine root store. Verify the issuer before choosing it. Run `./tools/Use-BuildCA.ps1` from this folder, enter that thumbprint, then run the standard Compose command. The helper writes a Git-ignored local Compose override and public certificate. Docker mounts it only during the build. It does not change Windows, disable verification, or copy the certificate into the runtime image. Machines with standard TLS need no override.

## Team and architecture

The table below suggests who could present each service during the demo. See [project credits](CREDITS.md) for details on the implementation and tests.

| Service | Proposed owner | Port | Main endpoints | Calls |
|---|---|---:|---|---|
| user-service | Ayoub Ben Issa | 8081 | POST, GET /api/users and GET /api/users/{id} | Own H2 database |
| event-service | Dhia Eddine Werda | 8082 | POST, GET /api/events and GET /api/events/{id} | Own H2 database |
| booking-service | Ayoub Ben Issa | 8083 | POST /api/bookings, GET /api/bookings/{id}, GET /api/bookings?userId={id} | user-service, event-service, own H2 database |
| api-gateway | Dhia Eddine Werda | 8080 | / and the three public API prefixes | All three services |

```mermaid
flowchart LR
  C[Browser or Postman] --> G[Gateway 8080]
  G --> U[Users 8081]
  G --> E[Events 8082]
  G --> B[Bookings 8083]
  B -->|Feign lookup| U
  B -->|Feign reservation| E
  U --> UD[(Users H2)]
  E --> ED[(Events H2)]
  B --> BD[(Bookings H2)]
```

Each folder contains an independent Java 21 Maven project with Spring Boot 3.5.9. The gateway and booking service use Spring Cloud 2025.0.1. The business applications separate controllers, validated DTOs, business logic, JPA repositories and global error handlers. Each owns a file-backed H2 database in a separate volume mounted at `/data`. Only scalar IDs cross database boundaries. Compose DNS provides the service URLs. The gateway has no business database.

## API contract

Use `http://localhost:8080` as the base URL. POST requests accept JSON and return 201 with the resource and a Location header. Reads return 200. IDs are positive integers. Use a future ISO 8601 timestamp with a time zone for each event.

| Resource | Example POST body | Response details |
|---|---|---|
| /api/users | `{"name":"Aya","email":"aya@example.org"}` | id, name and normalized unique email |
| /api/events | `{"title":"Jazz","venue":"Sfax","startsAt":"2035-05-10T19:00:00Z","capacity":1}` | id, event fields and availableSeats |
| /api/bookings | `{"userId":1,"eventId":1}` | id, userId, eventId and status. Use the actual returned IDs. |

**Internal contract.** Booking calls `GET /api/users/{id}`, then sends `{"reservationKey":"<UUID>"}` to `POST /internal/events/{id}/reservations`. Event returns 200 with the event ID and key. It also supports `GET /internal/events/{id}/reservations/{key}` for receipt lookup. The gateway has no internal route.

**Last seat.** A pessimistic write lock serializes reservations for the same event. Inside one transaction the event service checks for a prior receipt before checking remaining seats, writes the receipt and decrements availability. A repeated key returns its receipt even after sellout. A unique constraint on the booking's user and event IDs prevents two tickets for the same attendee.

**Recovery.** Booking commits a PENDING row before calling Event. A confirmed reservation changes that row to CONFIRMED. A definitive 404 or 409 discards the pending request. A timeout or unreachable event service returns 503 and keeps the pending row. Retry the same user and event pair to replay the key. The UI shows Retry for pending requests. Recovery is request-driven. There is no background reconciliation, cancellation, or cross-database transaction.

## Demonstration and verification

1. Import [the Postman collection](postman/Event-Atlas.postman_collection.json). Run folder 1 in order. It creates two attendees with unique addresses and a one-seat event, saves the actual IDs, books and reads a ticket, then checks availability and errors. Each run generates new data.
2. Show 400 for invalid data, 404 for an unknown ID, and 409 for a duplicate or sold-out event. All errors follow the [Session 3 lab](https://drive.google.com/file/d/1c49Ezo1zraOZGDk0LEveTWhptd0Mtyfs/view). An invalid body can return `{"status":400,"message":"Validation failed","errors":{"capacity":"must be greater than 0"}}`. Non-validation errors have an empty errors object.
3. In folder 2, send the first request to create a fresh event. Run `docker compose stop event-service` and send the second request to show 503. Run `docker compose up -d --wait event-service` and send the final two requests. The same booking should succeed and leave zero seats.
4. For a clean rehearsal, clone the team repository into a new directory. Stop the original stack to release 8080, open the clone and use `docker compose up`. Each teammate should explain their service, the database boundary, and what happens if the reservation commits but the HTTP reply is lost.

### Automated checks

- With JDK 21 and Maven 3.9, run `mvn -f event-service/pom.xml test` and `mvn -f booking-service/pom.xml test`. The tests cover seat contention, safe replay, rollback and a simulated timeout.
- With the stack running and Node.js 20 or newer, run `node tools/check.mjs` for the live gateway checks. Add `--outage` to stop and restore the event container. The checks write disposable sample records. Run the outage option only on a local test stack.
- On a disposable local stack, `node tools/check.mjs --outage --restart` also restarts Booking with a pending request and recreates all containers without removing volumes. It checks the original attendee, ticket, availability and duplicate protection after restart. H2 writes changes immediately and the Spring connection pool controls shutdown.
- Inspect service logs with `docker compose logs --tail 60 booking-service event-service`.

[Exam – Project](https://classroom.google.com/c/ODk1NjE5ODY5Mzc2/a/OTAzMjU1NDc3ODQ4/details) · [Instructor's team brief](https://drive.google.com/file/d/1HssuazHQrLdPT3P1010i2d8UwxrauEgo/view)
