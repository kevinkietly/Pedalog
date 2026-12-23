# Pedalog

[![CI](https://github.com/kevinkietly/pedalog/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/kevinkietly/pedalog/actions/workflows/ci.yml)

A small cycling ride log. Riders record their bikes and rides and see weekly totals: distance, moving time, elevation, ride count, longest ride and distance per bike, with an optional AI summary of the week.

Pedalog is a portfolio project for learning Angular and Spring Boot, built in small, tested milestones with Claude Code as a coding assistant. All data in this repository is synthetic.

![Logging a 42.5 km gravel ride in the form, then seeing the weekly stats page go from 58.5 km over 2 rides to 101 km over 3](docs/images/demo.gif)

## Features

- Log, edit and browse rides, with the same validation rules in the form and in the API.
- See any week's distance, moving time, elevation, ride count, longest ride and distance per bike.
- Ask Claude for a short summary of the week. This is optional and needs an API key.
- Manage bikes and delete rides through the REST API. The web app has no pages for these yet.

[docs/SPEC.md](docs/SPEC.md) has the full specification and milestone plan.

## Stack

| Part | Technology |
|---|---|
| Back end (`api/`) | Java 25, Spring Boot 4.1.3, Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation, Actuator, Maven |
| AI | Claude API (Haiku 5.5) through the official Java SDK, called only by the back end |
| Database | PostgreSQL 18 in Docker; H2 in memory for local runs and tests |
| Containers | Docker Compose: PostgreSQL, the API, and the Angular build served by nginx |
| Front end (`web/`) | Angular 22, TypeScript, standalone components, signals, reactive forms, Angular Router |
| Tests | JUnit 5, Mockito and Spring Boot test slices (API); Vitest with Angular `TestBed` (web) |
| CI | GitHub Actions |

## Prerequisites

- JDK 25
- Node.js 22.22.3+, 24.15+ or 26+ with npm

Maven comes with the project through the wrapper (`./mvnw`), so it does not need to be installed.

To run everything in Docker instead, you only need Docker with Compose, such as Docker Desktop.

## Run with Docker

```bash
docker compose up --build
```

Open http://localhost:8081. The first build takes a few minutes. This starts PostgreSQL, then the API once the database is ready, then nginx, which serves the web app and passes `/api` to the API.

The first start adds a few synthetic demo bikes and rides. Later starts leave your data alone as long as there is at least one bike. To start with an empty database instead, run this on a new database:

```bash
SPRING_PROFILES_ACTIVE=docker docker compose up --build
```

The web app has no page for adding bikes yet, so add your own through the API:

```bash
curl http://localhost:8081/api/bikes -H 'Content-Type: application/json' \
  -d '{"name": "My synthetic bike", "type": "ROAD"}'
```

`docker compose down` stops the app and keeps the data. `docker compose down -v` also deletes the data. To change the password, port or time zone, copy `.env.example` to `.env` and edit it.

## Run locally without Docker

Start the API (port 8080). With no profile set it runs as `local`: in-memory H2 seeded with a few synthetic bikes and rides.

```bash
cd api
./mvnw spring-boot:run
```

In a second terminal, start the web app (port 4200):

```bash
cd web
npm install
npm start
```

Open http://localhost:4200. The Angular dev server proxies `/api` and `/actuator` to the API (see `web/proxy.conf.json`), so the browser talks to one origin and the API needs no CORS setup. A quick check that both are wired up: http://localhost:4200/actuator/health should return `{"status":"UP"}`.

## Summarize my week (optional)

The stats page can ask Claude for a short summary of the week. This needs an API key from the [Claude Console](https://platform.claude.com), and each summary is a paid API call that costs a fraction of a cent. Without a key everything else works, and the summary card says it is not set up.

![Clicking Summarize my week on the stats page, and Claude's paragraph about three synthetic rides appearing a few seconds later](docs/images/ai-summary.gif)

- **Docker:** put `ANTHROPIC_API_KEY=...` in `.env`, then run `docker compose up --build` again.
- **Local:** set the variable in the terminal that starts the API. This way the key is not saved in your shell history:

  ```bash
  read -rs ANTHROPIC_API_KEY && export ANTHROPIC_API_KEY   # paste the key, press Enter
  cd api && ./mvnw spring-boot:run
  ```

The API sends Claude the week's totals and each ride's date, numbers, bike name and notes. Summaries are not stored. The tests use a fake client and never call the real API.

## API

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/bikes` | List bikes |
| `POST` | `/api/bikes` | Create a bike |
| `GET` | `/api/bikes/{id}` | Get one bike |
| `PUT` | `/api/bikes/{id}` | Update a bike |
| `DELETE` | `/api/bikes/{id}` | Delete a bike, or `409` while it still has rides |
| `GET` | `/api/rides` | List rides, newest first |
| `POST` | `/api/rides` | Create a ride |
| `GET` | `/api/rides/{id}` | Get one ride |
| `PUT` | `/api/rides/{id}` | Update a ride |
| `DELETE` | `/api/rides/{id}` | Delete a ride |
| `GET` | `/api/stats/weekly?weekStart=YYYY-MM-DD` | Totals for the seven days from `weekStart` |
| `POST` | `/api/stats/weekly/summary?weekStart=YYYY-MM-DD` | AI summary of those seven days, or `503` when it is unavailable |
| `GET` | `/actuator/health` | Health check |

Creates return `201` with a `Location` header, and deletes return `204`. Invalid input returns `400` and unknown ids return `404`. Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details, with one message per invalid field:

```json
{
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "instance": "/api/rides",
  "errors": { "distanceKm": "must be greater than 0", "bikeId": "must not be null" }
}
```

## Design decisions

**DTOs instead of entities.** Controllers accept and return records such as `RideRequest` and `RideResponse`, never the JPA entities. The JSON stays the same when the tables change, a client can only set the fields the request record lists, and a lazy relation can't be loaded by accident while the response is being written.

**H2 for speed, PostgreSQL for real data.** A Spring profile picks the database. The default `local` profile and the tests use in-memory H2, so the API runs with nothing installed but a JDK. The `docker` profile uses PostgreSQL, which keeps its data. The cost is that the automated tests never run against PostgreSQL. Hibernate also creates the PostgreSQL tables itself (`ddl-auto=update`), which is enough for a demo. A schema that keeps changing would need a migration tool such as Flyway.

**The Claude call lives on the server.** Anything sent to the browser can be read there, so the API key stays in an environment variable on the back end. The server also builds the prompt, so the browser can only ask for a week and can't send Claude text of its own choosing through the endpoint. Ride notes do go into the prompt, marked as the rider's text and not as instructions.

**The summary is allowed to fail.** Each attempt has a 15 second limit, with one retry. A missing key, a timeout or a cut-off answer becomes a `503` with a readable message, and the rest of the stats page keeps working. `SummaryService` depends on a small `SummaryClient` interface, so its tests use a fake and never cost money.

**Stats are computed on request.** `StatsService` adds up the week's rides each time and nothing is stored, so the totals can't get out of step after a ride is edited. A week is only a handful of rows.

**One origin, no CORS.** The Angular dev server and nginx both pass `/api` to Spring Boot, so the browser only ever talks to one address.

**A bike with rides can't be deleted.** The API answers `409 Conflict` instead of deleting the rides too, because that would quietly lose history.

## Tests

```bash
cd api && ./mvnw verify          # API tests
cd web && npm test -- --watch=false   # web tests, headless
cd web && npm run build          # production build
```

| Layer | How it is tested |
|---|---|
| Services | JUnit 5 with Mockito mocks, no Spring context |
| Controllers | `@WebMvcTest`: status codes, JSON and validation errors |
| Repositories | `@DataJpaTest` on H2 |
| Whole API | `@SpringBootTest` from HTTP to the database |
| Claude client | The real SDK pointed at a local fake server |
| Angular | Components with `TestBed` and mocked services |

GitHub Actions runs the same three commands on every pull request and on `main` (see [.github/workflows/ci.yml](.github/workflows/ci.yml)).

## Project layout

```
api/    Spring Boot REST API
web/    Angular front end
docs/   Specification and milestone plan
```

## How it was built

Pedalog was built in nine milestones, one pull request each, with Claude Code as a coding assistant. Kevin set the scope and reviewed and merged every pull request.

Kevin wrote these parts by hand, against tests and a scaffold that Claude Code wrote first:

- [`StatsService`](api/src/main/java/com/pedalog/api/stats/StatsService.java) and [`StatsController`](api/src/main/java/com/pedalog/api/stats/StatsController.java): the weekly stats endpoint.
- [`RideForm`](web/src/app/rides/ride-form/ride-form.ts): the reactive form component used to create and edit rides.
