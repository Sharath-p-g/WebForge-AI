# WebForge AI

WebForge AI is a client website-project workspace for a freelancing business. The current milestone provides client project creation, PostgreSQL persistence, and a project dashboard. AI workflows, research, proposal generation, and other product features will be introduced in later phases.

## Project structure

```
webforge-ai/
├── frontend/  # React, TypeScript, Vite, and Tailwind CSS
├── backend/   # Java, Spring Boot, Maven REST API
└── README.md
```

## Frontend setup

The frontend is a Vite React TypeScript application styled with Tailwind CSS.

```bash
cd frontend
npm install
npm run dev
```

Vite will print the local development URL (normally `http://localhost:5173`). To create a production build:

```bash
npm run build
```

## Backend setup

The backend is a Spring Boot Maven application and requires Java 21 or newer plus a running PostgreSQL database. Set these environment variables before starting it:

| Variable | Description |
| --- | --- |
| `DB_HOST` | PostgreSQL host, for example `localhost` |
| `DB_PORT` | PostgreSQL port, commonly `5432` |
| `DB_NAME` | Database name, for example `webforge_ai` |
| `DB_USERNAME` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |

`spring.jpa.hibernate.ddl-auto=update` creates and updates the local development schema automatically. Do not add database credentials to source control. The development frontend origin defaults to `http://localhost:5173`; set `CORS_ALLOWED_ORIGINS` only if a different local frontend origin is needed.

```bash
cd backend
mvn spring-boot:run
```

The API is served at `http://localhost:8080`. To compile and run the test lifecycle:

```bash
mvn verify
```

## Running both applications

Use two terminals:

```bash
cd frontend
npm install
npm run dev
```

```bash
cd backend
mvn spring-boot:run
```

## Current functionality

- A professional responsive client-project dashboard.
- Create, retrieve, update, and delete client website projects through the Spring Boot API.
- Project forms with frontend and backend validation plus tag inputs for pages, features, references, and competitors.
- PostgreSQL storage with JPA-managed timestamps and project status.
- Project detail pages with a disabled AI research action reserved for Step 3.
- `GET /api/health`, which returns:

```json
{
  "status": "ok",
  "service": "webforge-ai"
}
```

## API endpoints

- `POST /api/projects`
- `GET /api/projects`
- `GET /api/projects/{id}`
- `PUT /api/projects/{id}`
- `DELETE /api/projects/{id}`
- `GET /api/health`

## Future development phases

The next phase is Step 3 — AI Company Research Engine. Authentication, AI provider integration, web research, proposal/PDF generation, website generation, and deployment are not included in this milestone.
