# Enterprise-Student Portal

A web platform connecting **Enterprises**, **Lecturers**, and **Students** so students can work on real-world industry problems as capstone projects instead of traditional academic assignments.

This monorepo contains the Spring Boot backend, Next.js frontend, local Docker infrastructure, CI workflows, and project documentation.

---

## Overview & Key Features

- **Role-Based Access Control (JWT + RBAC):** Dedicated workflows and permissions for 4 roles — **Admin**, **Enterprise**, **Lecturer**, and **Student**.
- **Enterprise Requirement & Project Management:** Enterprises publish real-world project requirements; lecturers and students manage class assignment, team formation, and project tracking.
- **Versioned Submissions & Review:** Students upload versioned deliverables using **MinIO Presigned URLs**; enterprises and lecturers review and accept submissions.
- **Real-Time Communication & Notifications:** Role-scoped discussion channels and live notifications powered by **WebSocket (STOMP)**.
- **Modular Monolith Architecture:** Backend organized into modular subsystems and interfaces following OOP/OOAD principles, covering 19 core Use Cases.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot, Maven, PostgreSQL 16, Flyway, JWT, WebSocket (STOMP), Spotless, JUnit |
| **Frontend** | Next.js, TypeScript, Tailwind CSS, Vitest, Prettier |
| **Storage & Messaging** | MinIO (Object Storage / Presigned URLs), Apache Kafka |
| **Infrastructure & CI** | Docker, Docker Compose, GitHub Actions (`convention-check`, `frontend-ci`, `backend-ci`, `docker-ci`) |

---

## Repository Structure

```text
.
├── .github/
│   ├── workflows/ci.yml           # Automated CI (branch convention, FE, BE, Docker builds)
│   ├── CODEOWNERS                 # Review rules before merging to main
│   └── PULL_REQUEST_TEMPLATE.md   # Pull request description template
├── backend/                       # Java 21 + Spring Boot (Maven, Spotless, JUnit, Flyway)
├── frontend/                      # Next.js + TypeScript + Tailwind CSS + Vitest
├── docs/
│   ├── git/                       # Git workflow, branching, and commit conventions
│   ├── ui-ux/                     # Design tokens, status dictionary, and role sitemaps
│   ├── work-assignment/           # Task breakdown and Use Case coverage matrix
│   └── README.md                  # Documentation index
├── docker-compose.yml             # Local infrastructure: PostgreSQL, MinIO, Apache Kafka
├── .gitmessage                    # Standard Git commit message template
└── .env.example                   # Sample environment variables
```

---

## Getting Started (Local Development)

### Prerequisites
- **Docker** & **Docker Compose** (PostgreSQL 16, MinIO, Apache Kafka)
- **JDK 21+** and **Maven 3.9+** (Backend)
- **Node.js >= 22** (Frontend)

### 1. Start Local Infrastructure
```bash
cp .env.example .env
docker compose up -d
```
- **PostgreSQL:** `localhost:5432`
- **MinIO API / Console:** `localhost:9000` / `http://localhost:9001`
- **Apache Kafka:** `localhost:9092`

### 2. Run the Backend (Spring Boot)
```bash
cd backend
mvn spring-boot:run
```
Verify the backend health endpoint at: `http://localhost:8080/api/v1/health`

### 3. Run the Frontend (Next.js)
```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```
Open the application at: `http://localhost:3000`

---

## Verification & Quality Checks

Run these checks locally before opening a Pull Request:

- **Backend (Format, Build & Tests):**
  ```bash
  cd backend && mvn -B spotless:apply verify
  ```
- **Frontend (Format, Lint, Typecheck, Unit Tests & Build):**
  ```bash
  cd frontend && npm run format && npm run lint && npm run typecheck && npm run test && npm run build
  ```

---

## Project Documentation

Detailed team guidelines and technical references are maintained in [`docs/`](./docs/README.md):

- **Git & GitHub Workflow:** [`docs/git/README.md`](./docs/git/README.md) — branching rules, commit conventions, and PR checklist
- **Task & Use Case Matrix:** [`docs/work-assignment/README.md`](./docs/work-assignment/README.md) — 19 Use Cases and 46-task roadmap
- **UI/UX Guidelines:** [`docs/ui-ux/README.md`](./docs/ui-ux/README.md) — design tokens, role sitemaps, and live preview at `/ui-preview`