# Repository Guidelines

## Project Structure

- `backend/` contains the Java 21 Spring Boot REST API. Controllers are in `api/`, business logic in `service/`, JPA entities in `domain/`, and persistence interfaces in `repo/`.
- `frontend/` contains the React/Vite browser application (`src/`, `index.html`). `docker-compose.yml` starts the optional PostgreSQL database.
- Owner sign-in is implemented by `OwnerAuthController`, `ShopOwner`, `ShopOwnerRepository`, and `SecurityConfiguration`. The first owner setup is one-time; customer Khata records are not login accounts.
- `data/db.json` is a preserved legacy Node/Express data snapshot. The Spring application does not use it.

## Build and Local Development

Use Java 21 and Maven for the API. From `backend/`, run `mvn spring-boot:run`; package with `mvn -DskipTests package`. The API listens on port 8080.

Use Node.js/npm for the React tooling only. From `frontend/`, run `npm.cmd ci`, `npm.cmd run dev` (UI at port 5173), or `npm.cmd run build` for production assets. Start optional PostgreSQL from the repository root with `docker compose up -d` and activate the `postgres` Spring profile when configuring the API.

## Coding Conventions

Follow the existing Java package layout under `com.shopledger`; use descriptive PascalCase class names and camelCase methods. Keep HTTP concerns in controllers, reusable business rules in services, and persistence in repositories. In React, keep components and hooks in `frontend/src` and follow the existing JSX and CSS style. Avoid adding dependencies without a clear need.

## Testing and Changes

Run `mvn test` from `backend` for the JUnit pricing and inventory tests. Run `npm.cmd run build` from `frontend` to check the React bundle. Add focused tests for changes to discounts, GST, stock and invoice totals. Document manual verification for database and UI changes.

## Configuration and Data Safety

Do not commit credentials. Local H2 files belong under `backend/data`; PostgreSQL settings should come from environment variables. Do not edit the preserved `data/db.json` as part of Spring Boot changes. Pull requests should summarize behavior changes, affected API/UI areas, and verification performed; include screenshots for visual changes.
