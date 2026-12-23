# Pedalog

[![CI](https://github.com/kevinkietly/pedalog/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/kevinkietly/pedalog/actions/workflows/ci.yml)

A small cycling ride log. Riders record their bikes and rides and see weekly totals: distance, moving time, elevation, ride count, longest ride and distance per bike, with an optional AI summary of the week.

Pedalog is a portfolio project for learning Angular and Spring Boot, built in small, tested milestones with Claude Code as a coding assistant. All data in this repository is synthetic.

> Status: milestone 8 of 9 ("Summarize my week" with the Claude API). See [docs/SPEC.md](docs/SPEC.md) for the full specification and milestone plan.

## Stack

| Part | Technology |
|---|---|
| Back end (`api/`) | Java 25, Spring Boot 4.1.3, Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation, Actuator, Maven |
| AI | Claude API (Haiku 5.5) through the official Java SDK, called only by the back end |
| Database | PostgreSQL 18 in Docker; H2 in memory for local runs and tests |
| Containers | Docker Compose: PostgreSQL, the API, and the Angular build served by nginx |
| Front end (`web/`) | Angular 22, TypeScript, standalone components, Angular Router |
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

- **Docker:** put `ANTHROPIC_API_KEY=...` in `.env`, then run `docker compose up --build` again.
- **Local:** set the variable in the terminal that starts the API. This way the key is not saved in your shell history:

  ```bash
  read -rs ANTHROPIC_API_KEY && export ANTHROPIC_API_KEY   # paste the key, press Enter
  cd api && ./mvnw spring-boot:run
  ```

The API sends Claude the week's totals and each ride's date, numbers, bike name and notes. Summaries are not stored. The tests use a fake client and never call the real API.

## Tests

```bash
cd api && ./mvnw verify          # API tests
cd web && npm test -- --watch=false   # web tests, headless
cd web && npm run build          # production build
```

GitHub Actions runs the same three commands on every pull request and on `main` (see [.github/workflows/ci.yml](.github/workflows/ci.yml)).

## Project layout

```
api/    Spring Boot REST API
web/    Angular front end
docs/   Specification and milestone plan
```

## Roadmap

1. Project setup
2. Bikes and Rides REST API
3. Weekly stats endpoint and back-end tests
4. Angular shell, ride list and detail pages
5. Ride form, stats page and component tests
6. PostgreSQL profile and Docker Compose
7. GitHub Actions CI
8. "Summarize my week" with the Claude API *(this milestone)*
9. README and demo
