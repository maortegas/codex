# High-Value Cargo Order Taker MVP

This repository contains the monorepo for the High-Value Cargo Transportation Order Taker MVP. The solution follows Clean Architecture principles, with a Java Spring Boot backend, a React (Vite + TypeScript) frontend, and supporting documentation.

## Repository structure

```
├── backend               # Spring Boot application (hexagonal / clean architecture layering)
│   ├── src/main/java
│   ├── src/main/resources
│   └── pom.xml
├── frontend              # React + Vite frontend organized by feature slices
│   ├── src
│   ├── package.json
│   └── vite.config.ts
└── docs                  # Product, security, and delivery documentation
    └── mvp-blueprint.md
```

## Getting started

### Backend

1. Install JDK 17 and Maven 3.9+
2. Configure a PostgreSQL database:
   ```bash
   createdb order_taker
   ```
3. Set the environment variables before running the application:
   ```bash
   export DB_USER=order_taker
   export DB_PASSWORD=changeMe
   ```
4. Launch the service:
   ```bash
   cd backend
   mvn spring-boot:run
   ```

### Frontend

1. Install Node.js 18+ and pnpm/npm/yarn.
2. Install dependencies:
   ```bash
   cd frontend
   npm install
   ```
3. Start the development server:
   ```bash
   npm run dev
   ```

The frontend proxies API calls to the backend via `/api` to simplify local development.

## Documentation

The `docs/mvp-blueprint.md` file centralizes the backlog, integration diagrams, security considerations, and delivery roadmap required for the MVP.
