# Pedalog

A small cycling ride log. Riders record their bikes and rides and see weekly totals: distance, moving time, elevation, ride count, longest ride and distance per bike, with an optional AI summary of the week.

Pedalog is a portfolio project for learning Angular and Spring Boot, built in small, tested milestones with Claude Code as a coding assistant. All data in this repository is synthetic.

> Status: milestone 5 of 9 (ride form, weekly stats page and component tests). See [docs/SPEC.md](docs/SPEC.md) for the full specification and milestone plan.

## Stack

| Part | Technology |
|---|---|
| Back end (`api/`) | Java 25, Spring Boot 4.1.3, Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation, Actuator, Maven |
| Database | H2 in memory for local runs and tests; PostgreSQL planned for the Docker profile |
| Front end (`web/`) | Angular 22, TypeScript, standalone components, Angular Router |
| Tests | JUnit 5, Mockito and Spring Boot test slices (API); Vitest with Angular `TestBed` (web) |

## Prerequisites

- JDK 25
- Node.js 22.22.3+, 24.15+ or 26+ with npm

Maven comes with the project through the wrapper (`./mvnw`), so it does not need to be installed.

## Run locally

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

## Tests

```bash
cd api && ./mvnw verify          # API tests
cd web && npm test -- --watch=false   # web tests, headless
cd web && npm run build          # production build
```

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
5. Ride form, stats page and component tests *(this milestone)*
6. PostgreSQL profile and Docker Compose
7. GitHub Actions CI
8. "Summarize my week" with the Claude API
9. README and demo
