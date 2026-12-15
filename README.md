# Axlero — Dynamic Data Dashboard Builder

**Turn Business Data into Clear, Interactive Insights.**

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.x-brightgreen)
![React](https://img.shields.io/badge/React-18-blue)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue)
![Swagger](https://img.shields.io/badge/Swagger-OpenAPI-green)
![Status](https://img.shields.io/badge/Status-Testing%20Pending-yellow)

## Project Overview

Axlero is an enterprise-level Dynamic Data Dashboard Builder developed by the **RecursionDev Team** as part of the Axlero Java Development Internship.

The platform is designed to transform raw business data into meaningful insights through customizable dashboards, dynamic metrics, interactive charts and data visualization.

The application combines a secure Spring Boot REST API with a React-based frontend, providing a foundation for a scalable Dashboard-as-a-Service platform.

> **Project Status:** Active development. Backend implementation updates have been introduced, with complete testing, performance benchmarking and frontend integration verification pending.

---

## Key Features

### Authentication and Security

- JWT-based authentication.
- User registration and login.
- Role-based access control.
- BCrypt password hashing.
- Stateless session management.
- Workspace-based data isolation.
- Secure environment variable configuration.
- Standardized authentication and authorization error responses.

### Workspace and Dashboard Management

- Create and manage workspaces.
- Create, retrieve, update and delete dashboards.
- Workspace ownership verification.
- Configurable dashboard widgets.
- Secure access to workspace resources.

### Dataset Management

- Workspace-specific datasets.
- Individual and bulk record creation.
- Dataset retrieval and deletion.
- Dataset record counting.
- Date-based record sorting.
- CSV parsing support.
- Request validation and data isolation.

### Dynamic Query Engine

- Dynamic queries using JPA Criteria API.
- Runtime GROUP BY operations.
- Dynamic field selection.
- Query field validation.
- Conditional filtering.
- Sorting and result limits.
- Dynamic aggregation without requiring separate queries for every dashboard.

Supported aggregation operations:

| Operation | Description |
|---|---|
| SUM | Calculates the total value |
| COUNT | Counts matching records |
| AVG | Calculates the average value |
| MIN | Returns the minimum value |
| MAX | Returns the maximum value |

### Dashboard Widgets and Visualization

- KPI cards.
- Bar charts.
- Line charts.
- Pie charts.
- Data tables.
- Configurable aggregation metrics.
- Interactive dashboard builder.
- Drag-and-drop dashboard customization as an integration objective.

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
    SVC --> CACHE[Caffeine Cache]
    SVC --> EXPORT[CSV and Excel Export]
    QUERY --> JPA[Hibernate and Spring Data JPA]
    SVC --> JPA
    JPA --> DB[(PostgreSQL)]
    API --> ERR[Global Exception Handler]
    SEC --> SE[Security Exception Handler]
    SWAGGER[Swagger UI] --> SEC
```

The application follows a layered architecture to separate business logic, security, database operations and frontend presentation.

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

### 1. Clone the Repository

```bash
git clone https://github.com/RecursionDev/dynamic-data-dashboard.git
cd dynamic-data-dashboard
```

### 2. Configure PostgreSQL

Open PostgreSQL using pgAdmin or the PostgreSQL command-line interface.

Create the application database:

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

Refer to `backend/.env.example` for the required configuration.

| Variable | Purpose |
|---|---|
| SERVER_PORT | Backend application port |
| DB_URL | PostgreSQL connection URL |
| DB_USERNAME | PostgreSQL username |
| DB_PASSWORD | PostgreSQL password |
| JWT_SECRET | Secure JWT signing key |
| JWT_EXPIRATION | JWT expiration duration |
| DDL_AUTO | Hibernate schema management |

For Windows PowerShell:

```powershell
$env:SERVER_PORT="8080"
$env:DB_URL="jdbc:postgresql://localhost:5432/dashboard_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="YOUR_DATABASE_PASSWORD"
$env:JWT_SECRET="YOUR_SECURE_RANDOM_SECRET"
$env:JWT_EXPIRATION="86400000"
$env:DDL_AUTO="validate"
```

Replace the placeholder values with your local credentials and a securely generated JWT key compatible with the application's signing algorithm.

For a fresh, empty local development database, initialize the schema using the appropriate Hibernate configuration before switching to `validate`.

Spring Boot does not automatically load `.env` files. Configure environment variables through the terminal or IDE run configuration.

Never commit actual credentials to GitHub.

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
npm install
npm start
```

Frontend URL:

http://localhost:3000

The Webpack development server is configured to proxy `/api` requests to the Spring Boot backend on port `8080`.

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
| Metrics | KPI and chart calculations |
| Exports | CSV and Excel reports |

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

## Testing Strategy

The project uses unit tests, controller tests and planned database integration tests to verify backend functionality.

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

Final test execution, test results, code coverage and performance measurements will be documented after complete project testing.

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

| Module | Status |
|---|---|
| Backend foundation | Verification pending |
| JWT authentication | Verification pending |
| Workspace authorization | Verification pending |
| Dataset management | Verification pending |
| Widget management | Verification pending |
| Dynamic Criteria API | Verification pending |
| Caffeine caching | Verification pending |
| CSV and Excel export | Verification pending |
| Global exception handling | Verification pending |
| Swagger documentation | Verification pending |
| Unit and controller tests | Execution pending |
| Environment configuration | Verification pending |
| React API integration | Integration verification pending |
| Drag-and-drop dashboard | Verification pending |
| Performance benchmarking | Pending |
| End-to-end testing | Pending |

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

Application screenshots will be added after successful integration and testing.

Planned screenshots:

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
- Continuous integration and deployment.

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