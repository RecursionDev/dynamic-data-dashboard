# Axlero — Dynamic Data Dashboard Builder

**Turn Business Data into Clear, Interactive Insights.**

[![Dashboard CI/CD](https://github.com/RecursionDev/dynamic-data-dashboard/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/RecursionDev/dynamic-data-dashboard/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.x-brightgreen)
![React](https://img.shields.io/badge/React-18-blue)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue)
![Swagger](https://img.shields.io/badge/Swagger-OpenAPI-green)
![Status](https://img.shields.io/badge/Status-Core%20Integration%20Verified-green)

## Project Overview

Axlero is an enterprise-level Dynamic Data Dashboard Builder developed by the **RecursionDev Team** as part of the Axlero Java Development Internship.

The platform is designed to transform raw business data into meaningful insights through customizable dashboards, dynamic metrics, interactive charts and data visualization.

The application combines a secure Spring Boot REST API with a React-based frontend, providing a foundation for a scalable Dashboard-as-a-Service platform.

> **Project Status (19 December 2026):** Core React–Spring Boot integration and PostgreSQL persistence have passed a manual end-to-end reference test. Registration/login, workspace creation, CSV upload, seven saved metrics, dashboard creation, three chart widgets, and recovery after restarting both servers and signing in again were verified. Advanced testing, server-side CSV chart aggregation, export verification, account-isolation testing, and performance benchmarking remain open.

**Quick navigation:** [Run locally](#getting-started) · [API documentation](#api-documentation) · [Manual verification](#manual-end-to-end-verification) · [Testing status](#project-completion-status) · [Remaining work](#remaining-work)

---

## Key Features

### Authentication and Security

- JWT-based authentication.
- User registration and login.
- Role-based access control.
- BCrypt password hashing.
- Stateless session management.
- Workspace ownership checks; cross-account isolation still requires end-to-end verification.
- Secure environment variable configuration.
- Standardized authentication and authorization error responses.

### Workspace and Dashboard Management

- Create and manage workspaces.
- Create, retrieve, update and delete dashboards.
- Workspace ownership verification.
- Configurable, persisted dashboard widgets.
- Reload saved dashboards and widget configurations when the user signs in again.
- Workspace-authorized resource access.

### Dataset Management

- Workspace-specific datasets.
- Individual and bulk record creation.
- Dataset retrieval and deletion.
- Dataset record counting.
- Date-based record sorting.
- CSV upload and parsing, with headers and rows stored in PostgreSQL.
- Restore uploaded datasets from the backend on login.
- Request validation and workspace ownership checks.

### Dynamic Query Engine

- Dynamic queries using JPA Criteria API.
- Runtime GROUP BY operations.
- Dynamic field selection.
- Query field validation.
- Conditional filtering.
- Sorting and result limits.
- Dynamic aggregation without requiring separate queries for every structured dataset query.
- Saved metric definitions for uploaded CSV columns; calculations are performed by the backend.

**Current scope:** The Criteria API query engine targets structured `DatasetRecord` fields. Arbitrary uploaded CSV column names are handled by the saved-metric service; the dashboard's chart previews currently use client-side data rather than that Criteria API.

Supported aggregation operations:

| Operation | Description |
|---|---|
| SUM | Calculates the total value |
| COUNT | Counts matching records |
| AVG | Calculates the average value |
| MIN | Returns the minimum value |
| MAX | Returns the maximum value |

### Dashboard Widgets and Visualization

- Saved metrics with SUM, COUNT, AVG, MIN and MAX calculations.
- Bar, line and pie charts (manually verified).
- Data table component (end-to-end verification pending).
- Interactive dashboard builder with dataset and column selection, saved to PostgreSQL.
- Restore saved dashboards and chart selections after restarting.
- KPI dashboard cards and drag-and-drop customization remain integration objectives.

**Chart preview limitation:** Bar and line previews display up to 40 numeric rows; pie previews display up to eight categories. Preview rendering is currently browser-based. Server-side aggregated chart data for uploaded CSV columns remains to be integrated and tested.

### Caching and Performance

- Caffeine-based in-memory caching.
- Dynamic query result caching.
- Metric summary caching.
- Workspace-specific cache keys.
- Cache invalidation after dataset modifications.
- Configurable cache expiration and capacity.

**Performance target:** Cached dashboard metric requests below 100 milliseconds under defined testing conditions.

Actual performance results will be documented after benchmarking.

### Data Export

- CSV dataset export.
- Excel dataset export.
- Aggregated metric export.
- Apache POI integration.
- Downloadable reports.
- Workspace authorization for export operations.

### Exception Handling

- Centralized exception handling using `@RestControllerAdvice`.
- Standardized JSON error responses.
- DTO and request validation.
- Database constraint violation handling.
- Resource-not-found handling.
- Authentication and authorization error handling.
- Internal error logging.

### API Documentation

- Swagger UI.
- OpenAPI 3 specification.
- JWT bearer authentication support.
- Categorized API documentation.
- Interactive API testing.
- CSV and Excel endpoint documentation.

---

## Technology Stack

### Frontend

| Technology | Purpose |
|---|---|
| React 18 | User interface |
| React Router | Application routing |
| Axios | REST API communication |
| Recharts | Data visualization |
| PapaParse | CSV parsing |
| Webpack 5 | Module bundling |
| Babel | JavaScript compilation |

### Backend

| Technology | Purpose |
|---|---|
| Java 17 | Programming language |
| Spring Boot 3.5.x | Backend framework |
| Spring Web | REST APIs |
| Spring Security | Authentication and authorization |
| JJWT | JWT token management |
| Spring Data JPA | Database operations |
| Hibernate | Object-relational mapping |
| JPA Criteria API | Dynamic query generation |
| PostgreSQL | Relational database |
| Caffeine | In-memory caching |
| Apache POI | Excel report generation |
| Springdoc OpenAPI | API documentation |
| Jakarta Validation | Request validation |
| Maven | Build and dependency management |

### Testing and Development

| Technology | Purpose |
|---|---|
| JUnit 5 | Unit testing |
| Mockito | Dependency mocking |
| MockMvc | Controller testing |
| H2 Database | In-memory automated testing |
| PostgreSQL | Database integration testing |
| Swagger UI | Interactive API testing |
| Git and GitHub | Version control and collaboration |
| IntelliJ IDEA | Backend development |

---

## System Architecture

```mermaid
flowchart TD
    U[User] --> FE[React Frontend]
    FE -->|REST API / JSON| SEC[Spring Security and JWT]
    SEC --> API[REST Controllers]
    API --> SVC[Service Layer]
    SVC --> AUTH[Workspace Authorization]
    SVC --> QUERY[Dynamic Criteria API]
    SVC --> UPLOAD[CSV Upload and Saved Metrics]
    UPLOAD --> JPA
    SVC --> CACHE[Caffeine Cache]
    SVC --> EXPORT[CSV and Excel Export]
    QUERY --> JPA[Hibernate and Spring Data JPA]
    SVC --> JPA
    JPA --> DB[(PostgreSQL)]
    API --> ERR[Global Exception Handler]
    SEC --> SE[Security Exception Handler]
    SWAGGER[Swagger UI] --> SEC
```

The application follows a layered architecture to separate business logic, security, database operations and frontend presentation. Uploaded CSV rows, saved metric definitions, dashboards and widget configurations are stored in PostgreSQL. The frontend reloads saved resources from the backend and renders charts using dataset previews.

---

## Repository Structure

```text
dynamic-data-dashboard/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/recursiondev/dashboard/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   │   ├── request/
│   │   │   │   │   └── response/
│   │   │   │   ├── entity/
│   │   │   │   ├── enums/
│   │   │   │   ├── exception/
│   │   │   │   ├── repository/
│   │   │   │   ├── security/
│   │   │   │   ├── service/
│   │   │   │   └── DashboardApplication.java
│   │   │   │
│   │   │   └── resources/
│   │   │       ├── application.properties
│   │   │       └── application.yml
│   │   │
│   │   └── test/
│   │       ├── java/com/recursiondev/dashboard/
│   │       │   ├── config/
│   │       │   ├── controller/
│   │       │   ├── exception/
│   │       │   └── service/
│   │       └── resources/
│   │           └── application-test.properties
│   │
│   ├── .env.example
│   ├── .gitignore
│   ├── .gitattributes
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── client/
│   ├── public/
│   ├── src/
│   │   ├── assets/
│   │   ├── components/
│   │   ├── context/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── App.jsx
│   │   └── main.jsx
│   ├── package.json
│   └── webpack.config.js
│
└── README.md
```

---

## Getting Started

### Prerequisites

Ensure the following tools are installed:

- Java Development Kit 17
- Maven or Maven Wrapper
- Node.js and npm
- PostgreSQL
- Git
- IntelliJ IDEA or another compatible IDE
- pgAdmin (recommended for database verification)
- Postman (optional for direct API testing)

### 1. Clone the Repository

```bash
git clone https://github.com/RecursionDev/dynamic-data-dashboard.git
cd dynamic-data-dashboard
git status
git branch --show-current
git rev-parse --short HEAD
```

Use the team-approved integration revision. Record the branch and commit when reporting test results.

### 2. Configure PostgreSQL

Open PostgreSQL using pgAdmin or the PostgreSQL command-line interface.

Create the application database only if it does not already exist (use a separate local database for each tester):

```sql
CREATE DATABASE dashboard_db;
```

Default database configuration:

| Property | Value |
|---|---|
| Database | dashboard_db |
| Host | localhost |
| Port | 5432 |
| Username | postgres |
| Password | Environment variable |

### 3. Configure Environment Variables

The current backend uses `backend/src/main/resources/application.yml` for datasource and JWT settings. Refer to `backend/.env.example` for placeholders.

| Variable | Purpose |
|---|---|
| SERVER_PORT | Backend port (default 8080) |
| DB_URL | PostgreSQL JDBC connection URL |
| DB_USERNAME | PostgreSQL username |
| DB_PASSWORD | Local PostgreSQL password (required) |
| JWT_SECRET | Base64-encoded signing key with at least 32 random bytes (required) |
| SHOW_SQL | Optional Hibernate SQL logging (default false) |
| SPRING_JPA_HIBERNATE_DDL_AUTO | Optional Spring Boot schema-management override |

For Windows PowerShell (in the terminal that will run the backend):

```powershell
$env:SERVER_PORT="8080"
$env:DB_URL="jdbc:postgresql://localhost:5432/dashboard_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="YOUR_DATABASE_PASSWORD"
$env:JWT_SECRET="YOUR_BASE64_ENCODED_RANDOM_SIGNING_KEY"
```

Replace the placeholders with your own credentials and securely generated key. Keep the same local key across restarts. Configure these variables in the IntelliJ run configuration if starting the application from IntelliJ.

The current `application.yml` uses Hibernate `ddl-auto: update` for local development, including initialization of a fresh database. Do not use destructive schema options such as `create-drop` for persistence testing. Use a managed migration strategy for production.

**Configuration note:** The older example file also lists `JWT_EXPIRATION` and `DDL_AUTO`; the current JWT service sets its expiration to one hour in code, and the YAML does not reference those two variables. Spring Boot does not automatically load a standalone `.env` file.

Never commit passwords, signing keys or real environment files to GitHub.

### 4. Build the Backend

Navigate to the backend directory:

```powershell
cd backend
```

Using Maven Wrapper on Windows:

```powershell
.\mvnw.cmd clean compile
```

Using Maven:

```bash
mvn clean compile
```

### 5. Start the Backend

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Alternatively:

```bash
mvn spring-boot:run
```

Backend URL:

http://localhost:8080

### 6. Start the Frontend

Open another terminal from the repository root.

```bash
cd client
npm ci
npm run dev
```

Frontend URL:

http://localhost:3000

The Webpack development server proxies `/api` requests to Spring Boot on port `8080`. Keep both servers running. If the lockfile is unavailable, use `npm install` after confirming the team's dependency version. Make sure port `3000` is free; stop the old development server rather than starting a second instance.

---

## API Documentation

Swagger UI provides interactive documentation for the backend REST APIs.

| Resource | URL |
|---|---|
| Backend | http://localhost:8080 |
| Frontend | http://localhost:3000 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

### API Modules

| Module | Responsibility |
|---|---|
| Authentication | Registration and login |
| Workspaces | Workspace management |
| Dashboards | Dashboard CRUD operations |
| Widgets | Widget configuration |
| Datasets | Dataset and record management |
| Dynamic Queries | Aggregation, filtering and grouping |
| Metrics | Structured dataset KPI and chart calculations |
| Saved Metrics | Persist and calculate metric definitions for uploaded CSV columns |
| Exports | CSV and Excel reports |

### Useful API Requests

Use the IDs returned for your own authenticated account. The upload and saved metric endpoints are separate from the structured dataset query endpoints.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/signup` | Register an account |
| POST | `/api/auth/login` | Obtain a JWT |
| GET | `/api/auth/validate` | Validate the current token |
| GET | `/api/workspaces` | List authorized workspaces |
| POST / GET | `/api/workspaces/{workspaceId}/uploads` | Upload a CSV (multipart/form-data) / list saved uploads |
| GET | `/api/workspaces/{workspaceId}/uploads/{id}` | Read an uploaded dataset |
| POST / GET | `/api/workspaces/{workspaceId}/saved-metrics` | Create / list saved metrics |
| POST / GET | `/api/dashboards/workspace/{workspaceId}` | Create / list dashboards |
| POST | `/api/widgets` | Save a widget configuration |
| GET | `/api/widgets/dashboard/{dashboardId}` | List saved dashboard widgets |
| GET | `/api/widgets/dashboard/{dashboardId}/data` | Execute configured structured queries (CSV chart integration pending) |

### JWT Authentication

Protected API requests require a valid JWT token.

```http
Authorization: Bearer YOUR_JWT_TOKEN
```

To authenticate using Swagger:

1. Open Swagger UI.
2. Execute the login endpoint.
3. Copy the JWT token from the response.
4. Click the Authorize button.
5. Paste the token.
6. Execute the protected APIs.

---

## Standardized Error Responses

The backend uses centralized exception handling to provide consistent API error responses.

Example:

```json
{
    "timestamp": "2026-12-14T10:00:00Z",
    "status": 400,
    "error": "Bad Request",
    "message": "Request validation failed",
    "path": "/api/widgets",
    "validationErrors": {
        "title": "Title is required"
    }
}
```

### Supported HTTP Status Codes

| Status | Description |
|---|---|
| 200 | Successful request |
| 201 | Resource created |
| 400 | Invalid request |
| 401 | Authentication required |
| 403 | Access denied |
| 404 | Resource not found |
| 405 | HTTP method not supported |
| 409 | Database constraint violation |
| 415 | Unsupported content type |
| 500 | Internal server error |

---

## Continuous integration and delivery

[Dashboard CI/CD](https://github.com/RecursionDev/dynamic-data-dashboard/actions/workflows/ci.yml) runs on pushes and pull requests targeting `main` or `develop`. You can also select **Run workflow** on the Actions page.

1. Java 17 runs `sh mvnw -B -ntp clean verify` in `backend/` with the H2 test database.
2. Node.js 24 runs `npm ci` and `npm run build` in `client/`.
3. After both checks pass, a push or manual run on `main` publishes a `dashboard-<commit SHA>` ZIP under **Artifacts** on the run summary for 14 days.

The ZIP contains the executable Spring Boot JAR in `backend/` and the compiled React site in `client/`. To host it, [configure PostgreSQL and the environment variables](#getting-started), run the JAR with `java -jar`, and serve the site at the web root with `/api` proxied to Spring Boot and other client routes falling back to `index.html`. Hosting is separate from the workflow.

## Testing Strategy

The backend suite includes unit tests, controller tests and integration tests with H2.

### Test Modules

| Test Class | Purpose |
|---|---|
| DashboardQueryServiceTest | Query validation, caching and authorization |
| MetricServiceTest | KPI and metric calculations |
| DatasetServiceTest | Dataset management and workspace isolation |
| WidgetConfigServiceTest | Widget management and authorization |
| ExportServiceTest | CSV and Excel export |
| CacheConfigTest | Caffeine cache behavior |
| DashboardQueryControllerTest | REST API validation |
| GlobalExceptionHandlerTest | Standardized exception responses |

### Run Backend Tests

```powershell
cd backend
.\mvnw.cmd clean test
```

### Run a Specific Test

```powershell
.\mvnw.cmd "-Dtest=DashboardQueryServiceTest" test
```

### Build the Frontend

From the repository root:

```bash
cd client
npm ci
npm run build
```

### Test Database

H2 is used for fast, isolated automated tests.

PostgreSQL is used for application persistence and database-specific integration verification.

The test profile can be activated using:

```java
@ActiveProfiles("test")
```

H2 compatibility mode does not replace real PostgreSQL integration testing.

### Verification Status

A manual reference run was completed on 19 December 2026. Automated test-suite execution, coverage, PostgreSQL-specific test automation, and performance measurements remain to be recorded. See the manual verification steps and status table below.

---

## Manual End-to-End Verification

Run these checks with a local PostgreSQL database and a test account. Use the exact supermarket CSV shared by the team to reproduce the reference totals; other datasets will give different results.

### 1. Account, workspace and dataset

1. Start PostgreSQL, the backend on port 8080, and the frontend on port 3000 using the instructions above.
2. Register a test account once, sign in, and open **Workspaces**.
3. Create a workspace named `Supermarket Analytics`.
4. Open **Datasets**, select the workspace and upload the team's `SuperMarket Analysis.csv`.
5. Verify the dataset displays 1,000 rows and 17 columns.

In pgAdmin, connect to `dashboard_db` and use the Query Tool. These are read-only checks against your own local test database:

```sql
-- Replace the email and workspace ID with your own test values.
SELECT id, email FROM users WHERE email = 'your-test-email@example.com';
SELECT id, name, user_id FROM workspaces WHERE user_id = 1;
SELECT id, name, workspace_id
FROM uploaded_datasets WHERE workspace_id = 1;

-- Replace the UUID string with the actual dataset ID from the preceding query.
SELECT COUNT(*) AS total_rows
FROM uploaded_dataset_rows
WHERE dataset_id = 'YOUR_DATASET_ID';
```

Expected row count for the reference file: **1,000**. Replace the example numeric IDs before executing the queries. Do not share test credentials or tokens.

### 2. Create and verify saved metrics

Open **Metrics**, click **Create metric**, choose the uploaded dataset, select the column and aggregation, and save each metric.

| Metric | Column | Operation | Expected display (reference CSV) |
|---|---|---|---:|
| Total Sales | Sales | SUM | 322,966.75 |
| Average Sales | Sales | AVG | 322.97 |
| Total Transactions | Invoice ID | COUNT | 1,000 |
| Minimum Sales | Sales | MIN | 10.68 |
| Maximum Sales | Sales | MAX | 1,042.65 |
| Total Quantity | Quantity | SUM | 5,510 |
| Average Rating | Rating | AVG | 6.97 |

```sql
SELECT name, column_name, operation
FROM saved_metrics
WHERE dataset_id = 'YOUR_DATASET_ID'
ORDER BY name;
```

Expected: seven metric definitions. Values are calculated by the backend; the definitions are persisted and results are displayed rounded in the UI. To independently compare all seven values for the reference CSV, use the following read-only query. The JSON array indices are specific to this file's original header order (Invoice ID = 0, Quantity = 7, Sales = 9, Rating = 16).

```sql
SELECT
    ROUND(SUM((row_json::jsonb ->> 9)::numeric), 2) AS total_sales,
    ROUND(AVG((row_json::jsonb ->> 9)::numeric), 2) AS average_sales,
    COUNT(row_json::jsonb ->> 0) AS total_transactions,
    ROUND(MIN((row_json::jsonb ->> 9)::numeric), 2) AS minimum_sales,
    ROUND(MAX((row_json::jsonb ->> 9)::numeric), 2) AS maximum_sales,
    SUM((row_json::jsonb ->> 7)::numeric) AS total_quantity,
    ROUND(AVG((row_json::jsonb ->> 16)::numeric), 2) AS average_rating
FROM uploaded_dataset_rows
WHERE dataset_id = 'YOUR_DATASET_ID';
```

Check the dataset's headers and numeric format before adapting this query to another file.

### 3. Create and verify a dashboard

Open **Dashboards**, create `Supermarket Sales Dashboard` and select the uploaded dataset for each of these widgets:

| Component | X-axis / category | Y-axis / value |
|---|---|---|
| Bar chart | Invoice ID | Sales |
| Line chart | Date | cogs |
| Pie chart | Product line | Sales |

Click **Save dashboard**. Confirm the saved-in-PostgreSQL message and that the builder URL contains the server-generated dashboard ID.

```sql
-- Replace 1 with your workspace ID.
SELECT id, title, workspace_id FROM dashboards WHERE workspace_id = 1;

-- Replace 1 with your dashboard ID from the preceding query.
SELECT id, dashboard_id, title, widget_type, group_by_field, metric_field
FROM widget_configs WHERE dashboard_id = 1;
```

Expected: one saved dashboard and three widget configurations for this test. The chart preview is generated from the dataset in the browser.

### 4. Restart and verify recovery

1. Log out and stop both the frontend and backend.
2. Keep the PostgreSQL database and its data intact.
3. Restart the backend with the same database settings, then restart the frontend.
4. Sign in using the same email and password. Do not register again or re-upload the CSV.
5. Confirm the workspace, CSV (1,000 rows / 17 columns), seven metrics, dashboard and all three saved chart configurations still exist.
6. Re-run the SQL checks; verify the same IDs and counts. Repeat with an incognito window to rule out browser-local drafts.

The reference same-account restart test passed. Incognito recovery is an additional recommended check, not part of the reported reference run.

### 5. Additional verification before release

- Create a second test account in a separate browser session. Verify it cannot view or mutate the first test account's private workspaces, uploads, metrics, dashboards or widgets through both UI and API.
- Verify expired/invalid JWTs, unauthorized access, invalid CSV uploads, and empty or missing fields.
- Verify edit/delete flows, data table rendering, export accuracy, cache expiry/invalidation and performance targets.
- Record branch, commit, tester, date, expected/actual results, and unresolved issues.

### Common local setup issues

| Symptom | First check |
|---|---|
| Port 3000 already in use | Stop the existing frontend development server or use its existing tab. |
| Frontend cannot connect to the API | Check backend startup on 8080 and the Webpack proxy. |
| PostgreSQL connection failed | Check database name, credentials, port and the active datasource configuration. |
| Missing data after restart | Check the database URL and account; do not recreate the database. |
| Dashboard save returns 409 | Inspect the Spring Boot log and database constraints. An older local schema had a mandatory legacy `status` column; verify the exact constraint before applying an approved migration or local fix. |
| Workspace count shows 0 despite a saved dashboard | Known UI integration discrepancy observed in the reference run; confirm dashboard presence from the API/database until resolved. |

Do not drop tables, reset shared databases or remove constraints simply to make a test pass.

---

## Performance Optimization

The backend uses Caffeine caching to reduce repeated database operations.

### Cache Configuration

| Cache | Purpose |
|---|---|
| queryResults | Dynamic aggregation results |
| metricSummaries | Calculated metric summaries |
| allowedFields | Supported query field metadata |

The intended default cache configuration includes:

- Maximum size of 1,000 entries per configured cache.
- Five-minute expiration after writing.
- Workspace-specific cache isolation.
- Cache invalidation following relevant data modifications.

### Performance Benchmark

| Operation | Target | Result |
|---|---|---|
| Cached dynamic query | Below 100 ms | Pending |
| KPI retrieval | Below 100 ms when cached | Pending |
| Dashboard loading | Responsive user experience | Pending |
| CSV export | Successful and accurate export | Pending |
| Excel export | Successful and accurate export | Pending |

---

## Security Practices

The project is designed around the following security principles:

- JWT-based stateless authentication.
- BCrypt password hashing.
- Role-based authorization.
- Workspace ownership verification.
- Strict dynamic query field validation.
- Protected dataset and export endpoints.
- Authorization checks before cached result retrieval.
- Restricted cross-origin access.
- Standardized security error responses.
- Environment-based credential management.
- Prevention of sensitive internal error disclosure.

Actual environment files, database passwords, production JWT secrets, build output and dependency folders must not be committed.

The `.env.example` file contains configuration placeholders only.

---

## Development Roadmap

### Week 1 — Foundation and Security

- Spring Boot project setup.
- PostgreSQL integration.
- Hibernate entity relationships.
- JWT authentication.
- Role-based authorization.
- Workspace and dashboard management.

### Week 2 — Dynamic Query Engine

- JPA Criteria API implementation.
- Dynamic GROUP BY operations.
- SUM and COUNT aggregation.
- Additional AVG, MIN and MAX operations.
- Query field validation.
- Dynamic filtering and sorting.
- Unit test implementation.

### Week 3 — Performance and Frontend Integration

- Caffeine cache integration.
- Cache invalidation.
- Workspace-specific cache isolation.
- React dashboard builder.
- Interactive data visualization.
- Drag-and-drop dashboard integration.
- Performance benchmarking.

### Week 4 — Export and Project Completion

- CSV export.
- Excel export using Apache POI.
- Global exception handling.
- Database constraint violation handling.
- Swagger/OpenAPI documentation.
- Automated testing.
- Environment configuration.
- End-to-end verification.
- Final project documentation.

---

## Project Completion Status

The table records the **manual reference test reported on 19 December 2026** and distinguishes implemented functionality from outstanding verification. It is not a claim that every automated or security test passed.

| Module | Status |
|---|---|
| React and Spring Boot startup/integration | ✅ Passed — manual reference |
| User registration, JWT login and re-login | ✅ Passed — manual reference |
| Workspace creation and persistence | ✅ Passed — manual reference |
| CSV upload and PostgreSQL row persistence | ✅ Passed — 1,000 rows / 17 columns |
| Saved metrics and database persistence | ✅ Passed — all seven reference metrics |
| Dashboard creation and PostgreSQL persistence | ✅ Passed — reference dashboard |
| Bar, line and pie chart rendering/configuration persistence | ✅ Passed — three widgets |
| Backend/frontend restart and same-account data recovery | ✅ Passed — manual reference |
| Workspace ownership / RBAC | Implemented; cross-account end-to-end tests pending |
| Structured dynamic Criteria API | Implemented; full verification pending |
| Uploaded CSV server-side grouped chart aggregation | Integration and verification pending |
| Caffeine caching and invalidation | Implemented; benchmarking and full verification pending |
| CSV / Excel export | Verification pending |
| Data table, KPI cards and drag-and-drop customization | Verification / integration pending |
| Global exception handling and Swagger documentation | Implemented; complete verification pending |
| Unit and controller tests / coverage | [Automated in GitHub Actions](#continuous-integration-and-delivery). Coverage measurement pending. |
| Performance target (cached requests below 100 ms) | Not yet benchmarked |
| Release readiness | Core flow verified; remaining QA pending |

## Remaining Work

- Connect uploaded CSV chart widgets to backend aggregation, rather than relying on sample row previews.
- Resolve the workspace dashboard-count discrepancy and review legacy schema compatibility.
- Complete negative authentication, cross-account isolation and CRUD regression testing.
- Verify exports end to end and record cache performance benchmarks.
- Add anonymized screenshots and a demo, and document the exact tested release commit.

---

## Team Contributions

The project is developed collaboratively by the six-member **RecursionDev Team**.

| Team Member | Responsibility |
|---|---|
| Member 1 | Backend integration, code review, build coordination, testing and release |
| Member 2 | Authentication, JWT and backend security |
| Member 3 | Workspace and dashboard APIs |
| Member 4 | Widgets, datasets, dynamic queries and metrics |
| Member 5 | Frontend application shell, authentication and core screens |
| Member 6 | Dashboard builder, visualizations and API integration |

Individual contributions are tracked through GitHub commits, issues and Pull Requests.

---

## Git Branching Strategy

| Branch | Purpose |
|---|---|
| main | Stable and reviewed code |
| develop | Shared integration branch |
| feature/* | Individual feature development |
| fix/* | Bug fixes |

### Contribution Workflow

1. Create or select a GitHub Issue.
2. Update the local develop branch.
3. Create a feature branch.
4. Implement the assigned functionality.
5. Commit changes using meaningful messages.
6. Push the feature branch.
7. Open a Pull Request targeting develop.
8. Request code review.
9. Resolve feedback and merge after approval.

Do not force-push shared branches or merge unresolved conflicts.

### Conventional Commits

```text
feat: add dynamic aggregation engine
fix: resolve workspace authorization issue
test: add query service unit tests
docs: update API documentation
chore: configure environment variables
refactor: improve dataset service architecture
perf: optimize dashboard query caching
```

Maintain consistent and meaningful contributions throughout the development lifecycle.

---

## Screenshots and Demo

The core flow has been demonstrated in the manual reference test. Publish anonymized application screenshots and a demo after team review.

Suggested screenshots:

- Login and registration
- Workspace management
- Dashboard overview
- Dynamic dashboard builder
- Dataset management
- KPI cards and charts
- Swagger API documentation
- CSV and Excel export
- Successful test execution

Suggested directory:

```text
docs/screenshots/
```

---

## Future Enhancements

- Advanced dashboard customization.
- Shared workspace collaboration.
- Additional chart types.
- Scheduled report generation.
- Advanced analytics and filtering.
- Redis-based distributed caching.
- Cloud deployment.
- Docker containerization.

---

## Repository

**GitHub:** https://github.com/RecursionDev/dynamic-data-dashboard

**Developed by:** RecursionDev Team

**Project:** Axlero — Dynamic Data Dashboard Builder

---

<p align="center">
  <strong>AXLERO — Turning Data into Decisions.</strong><br/>
  <sub>Build. Analyze. Visualize. Innovate.</sub>
</p>