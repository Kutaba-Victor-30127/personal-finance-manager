# Personal Finance Manager

A full-stack personal finance management application built with **Java, Spring Boot, PostgreSQL, React and TypeScript**.

The application allows users to securely manage their income and expenses, organize transactions into categories, filter financial data and analyze spending through an interactive dashboard.

The project was developed as a production-style portfolio application, with focus on **backend architecture, authentication, authorization, REST API design, testing, database modeling and frontend integration**.

---

## Live Demo

| | |
| --- | --- |
| **App** | [victor-finance.netlify.app](https://victor-finance.netlify.app) |
| **API docs (Swagger)** | [victor-finance-api.onrender.com/swagger-ui/index.html](https://victor-finance-api.onrender.com/swagger-ui/index.html) |
| **Health check** | [victor-finance-api.onrender.com/actuator/health](https://victor-finance-api.onrender.com/actuator/health) |

Click **Try the demo account** on the login page to open a dashboard with three months of sample data, or create your own account.

> The backend runs on Render's free plan, which sleeps after 15 minutes without traffic. The first request after that takes about a minute while the server starts; the login page shows a notice while it waits. Everything is fast after that.

The demo account is public, so other visitors may have changed its data.

---

## Screenshots

### Financial Dashboard

Interactive financial overview with dynamic period filtering, expense breakdown by category and financial summary metrics.

![Financial Dashboard](./docs/screenshots/dashboard.jpeg)

### Spending Trend

Income and expenses are dynamically aggregated by day, week or month depending on the selected period.

![Spending Trend](./docs/screenshots/spending-trend.jpeg)

### Transaction Management

Transactions support filtering, sorting, pagination, categories and full CRUD operations.

![Transactions](./docs/screenshots/transactions.jpeg)

### Category Management

Each authenticated user can create, edit and delete their own transaction categories.

![Categories](./docs/screenshots/categories.jpeg)

---

## Key Features

### Authentication & Security

- User registration and login
- JWT access token authentication
- Refresh token support
- Refresh token rotation (one active refresh token per user, replaced atomically on every login)
- Automatic token refresh on the frontend
- Password hashing with BCrypt
- Login and registration pages with client-side validation (React Hook Form + Zod)
- Protected REST endpoints
- User-specific data isolation
- Transaction ownership validation
- Category ownership validation

Each authenticated user can access and modify only their own financial data.

---

## Transaction Management

Users can:

- Create transactions
- Update transactions
- Delete transactions
- View transactions
- Filter transactions
- Sort transactions
- Paginate results

Transactions can be filtered by:

- transaction type
- category
- start date
- end date

Supported transaction types:

```text
INCOME
EXPENSE
```

---

## Category Management

Each user has their own categories.

Supported operations:

- Create category
- View categories
- Update category
- Delete category

The backend also validates category ownership.

A user cannot manually send another user's `categoryId` when creating or updating a transaction.

---

## Financial Dashboard

The dashboard provides an interactive overview of the user's finances.

### Summary Metrics

The dashboard displays:

- Balance
- Total income
- Total expenses
- Transaction count
- Latest transactions

---

### Dynamic Period Filtering

Users can analyze their finances using multiple time periods:

```text
7D  -> Last 7 days
30D -> Last 30 days
6W  -> Last 6 weeks
3M  -> Last 3 months
```

When the selected period changes, React recalculates the requested date range and fetches updated analytics from the backend.

---

## Expenses by Category

Expense transactions are grouped by category.

For every category the backend provides:

- category name
- total amount spent
- number of transactions

The frontend calculates the percentage of total spending and visualizes the data using an interactive donut chart.

Example:

```text
Rent         900.00 lei    40%
Gym          580.00 lei    26%
Shopping     510.00 lei    22%
Healthcare   200.00 lei     9%
Transport     80.00 lei     4%
```

---

## Income & Expense Trend

The dashboard also contains a time-based financial chart.

The aggregation strategy changes depending on the selected period:

```text
7D   -> DAY
30D  -> DAY
6W   -> WEEK
3M   -> MONTH
```

This makes the same analytics endpoint useful for different time ranges.

The frontend uses **Recharts** to visualize income and expenses over time.

---

## Tech Stack

### Backend

- Java
- Spring Boot
- Spring Web
- Spring Data JPA
- Hibernate
- Spring Security
- JWT
- PostgreSQL
- Flyway (database migrations)
- Maven
- Bean Validation
- Swagger / OpenAPI
- Spring Boot Actuator
- JUnit 5
- Mockito
- Testcontainers
- JaCoCo

### Frontend

- React
- TypeScript
- Vite
- Material UI
- Axios
- React Router
- React Hook Form
- Zod
- Recharts

### DevOps & Tooling

- Docker
- Docker Compose
- Git
- GitHub
- GitHub Actions (tests on every pull request and push to `main`)
- Render (backend, Docker)
- Neon (managed PostgreSQL)
- Netlify (frontend, with deploy previews)

---

## Architecture

The backend follows a layered architecture:

```text
Controller
    |
    v
Service
    |
    v
Repository
    |
    v
PostgreSQL
```

Additional backend components include:

```text
DTOs
Mappers
Specifications
Security Filters
JWT Services
CurrentUserService
Exception Handling
```

The frontend communicates with the backend through REST APIs:

```text
React + TypeScript
        |
        | Axios
        v
Spring Boot REST API
        |
        v
Service Layer
        |
        v
Spring Data JPA
        |
        v
PostgreSQL
```

---

## Deployment

```text
Browser
   |
   v
Netlify                 React + TypeScript (static build)
   |
   | HTTPS, JWT in Authorization header
   v
Render                  Spring Boot in Docker, prod profile
   |
   | JDBC over SSL
   v
Neon                    PostgreSQL, schema managed by Flyway
```

- The frontend reads the API address from `VITE_API_URL` at build time.
- The backend reads every secret (database password, `JWT_SECRET`) from environment variables; none is stored in the repository.
- CORS only allows the Netlify origin (`CORS_ALLOWED_ORIGINS`).
- Render checks `/actuator/health` before sending traffic to a new version.
- On startup Flyway applies any new migration; Hibernate then only validates that the schema matches the entities (`ddl-auto=validate`).

---

## Development Workflow

```text
Feature branch
      |
      v
Pull request ----> GitHub Actions runs all backend tests
      |       \
      |        --> Netlify builds a preview of the frontend
      v
Review, merge to main
      |
      +--> Render rebuilds and deploys the backend
      |
      +--> Netlify deploys the frontend
```

Every change goes through a pull request; nothing is pushed directly to `main`.

---

## Dashboard Data Flow

When the user selects another dashboard period:

```text
User selects period
        |
        v
React state changes
        |
        v
useEffect executes
        |
        v
Date range is calculated
        |
        v
Grouping strategy is selected
        |
        +------ DAY
        |
        +------ WEEK
        |
        +------ MONTH
        |
        v
API requests execute in parallel
        |
        +--> Dashboard summary
        |
        +--> Category summary
        |
        +--> Period summary
        |
        v
React state updates
        |
        v
Charts and cards re-render
```

The frontend uses:

```typescript
Promise.all(...)
```

to load dashboard analytics in parallel instead of waiting for each request sequentially.

---

## REST API

### Authentication

```http
POST /api/auth/register
POST /api/auth/login
POST /api/auth/refresh
```

---

### Transactions

```http
GET    /api/transactions
POST   /api/transactions
PUT    /api/transactions/{id}
DELETE /api/transactions/{id}
```

Transactions support pagination, sorting and filtering.

Example:

```http
GET /api/transactions?page=0&size=10&sortBy=date&sortDir=desc
```

Example with filters:

```http
GET /api/transactions?type=EXPENSE&categoryId=2&startDate=2026-09-01&endDate=2026-09-30
```

---

### Categories

```http
GET    /api/categories
POST   /api/categories
PUT    /api/categories/{id}
DELETE /api/categories/{id}
```

---

### Dashboard

```http
GET /api/dashboard
GET /api/dashboard/category-summary
GET /api/dashboard/period-summary
GET /api/dashboard/monthly-summary
```

Example category analytics request:

```http
GET /api/dashboard/category-summary?startDate=2026-09-01&endDate=2026-09-30
```

Example weekly analytics request:

```http
GET /api/dashboard/period-summary?startDate=2026-08-01&endDate=2026-09-30&groupBy=WEEK
```

The dashboard can also filter by category:

```http
GET /api/dashboard/period-summary?startDate=2026-08-01&endDate=2026-09-30&categoryId=9&groupBy=WEEK
```

---

## Security Design

The application does not trust resource IDs received from the client.

For example, when creating or updating a transaction, the backend checks that the selected category belongs to the currently authenticated user.

Conceptually:

```text
categoryId
    |
    v
Find category using:
categoryId + currentUser
    |
    +--> Category exists and belongs to user
    |        |
    |        v
    |     Continue
    |
    +--> Category does not belong to user
             |
             v
        Reject request
```

Transaction ownership is also checked before update and delete operations.

This prevents one authenticated user from modifying another user's financial data.

### Hardening

- **Not found, not forbidden.** Asking for another user's transaction or category returns `404`, so the API does not reveal which IDs exist.
- **No user enumeration.** A wrong username and a wrong password give the same `401` message, and a dummy BCrypt check makes both take the same time.
- **Typed tokens.** Every JWT carries a `type` claim, so a refresh token cannot be used as an access token.
- **Unique tokens.** Every JWT has a random ID (`jti`). Two logins in the same second would otherwise produce identical tokens and break the unique constraint on refresh tokens.
- **Safe concurrent logins.** The refresh token is saved with a single PostgreSQL upsert (`INSERT ... ON CONFLICT DO UPDATE`) instead of delete-then-insert, so parallel logins of the same user cannot race.
- **Whitelisted sorting.** `sortBy` only accepts `date`, `amount`, `title` and `type`.
- **No internal details in errors.** Unexpected exceptions return a generic `500` message and stack traces are never sent to clients.

---

## Database Relationships

The main domain model contains:

```text
User
 |
 | 1
 |
 +------< Category


User
 |
 | 1
 |
 +------< Transaction


Category
 |
 | 1
 |
 +------< Transaction
```

Each category belongs to a user.

Each transaction belongs to a user and can reference one category.

---

## Dynamic Transaction Filtering

Transaction filtering is implemented using Spring Data JPA Specifications.

The backend dynamically builds query conditions depending on the provided filters.

Conceptually:

```text
Current User
    +
Transaction Type
    +
Category
    +
Start Date
    +
End Date
```

Only filters provided by the client are included in the query.

This avoids creating separate repository methods for every possible filter combination.

---

## Testing

The backend contains **88 automated tests**: unit tests for services and security, and integration tests that run the whole application against a real PostgreSQL database.

```text
Tests run: 88
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

Testing technologies:

- JUnit 5
- Mockito
- Spring MockMvc
- Testcontainers (PostgreSQL 16 in Docker, started once for all integration tests)
- JaCoCo

Integration tests cover:

- the full flow: register, login, create categories and transactions, read the dashboard
- authentication errors: same answer for unknown user and wrong password, a refresh token used as an access token
- access to another user's data (`404`)
- validation and malformed requests (`400`), conflicts (`409`)
- CORS rules, Actuator endpoints and the `prod` profile
- 8 parallel logins of the same user, which must all succeed and leave exactly one refresh token

The same Flyway migrations used in production create the test database, so the tests also check the schema.

Run backend tests (Docker must be running for the integration tests):

### Windows

```powershell
.\mvnw test
```

### Linux / macOS

```bash
./mvnw test
```

GitHub Actions runs the same command on every pull request and every push to `main`.

---

## Frontend Production Build

The frontend is validated using TypeScript before Vite creates the production bundle.

Run:

```bash
npm run build
```

Build pipeline:

```text
TypeScript compilation
        |
        v
Vite production build
        |
        v
Production assets
```

Current production build completes successfully.

---

## Docker

The project includes:

```text
Dockerfile
docker-compose.yml
.dockerignore
```

Docker Compose starts PostgreSQL and the backend together (see *Running the Project Locally*).

The `Dockerfile` builds the application with Maven and runs it on a Java 21 JRE image with the `prod` profile.

---

## Configuration

The app has two Spring profiles:

| Profile | Used by | Swagger UI | Health details | Logs |
| --- | --- | --- | --- | --- |
| `dev` (default) | local runs, `docker compose`, tests | on | full (database, disk) | DEBUG for app code |
| `prod` | the Docker image when deployed | off unless `SWAGGER_ENABLED=true` | UP / DOWN only | INFO |

Environment variables (see `.env.example`):

| Variable | Required | Purpose |
| --- | --- | --- |
| `JWT_SECRET` | yes | Signing key, at least 32 characters |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | yes in `prod` | PostgreSQL connection (`dev` falls back to `localhost:5432/finance_db`) |
| `CORS_ALLOWED_ORIGINS` | no | Frontend URLs allowed to call the API, comma-separated |
| `SPRING_PROFILES_ACTIVE` | no | `dev` or `prod` |
| `SWAGGER_ENABLED` | no | Keep Swagger UI on in `prod` |

Health checks for deploy platforms: `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` (public, no token).

---

## Running the Project Locally

### 1. Clone the repository

```bash
git clone https://github.com/Kutaba-Victor-30127/personal-finance-manager.git
```

Enter the project:

```bash
cd personal-finance-manager
```

---

### 2. Create the `.env` file

```bash
cp .env.example .env
```

Open `.env` and set `JWT_SECRET` to a random string of at least 32 characters. The file is git-ignored.

---

### 3. Start the backend

**Option A: everything in Docker**

```bash
docker compose up -d --build
```

This starts PostgreSQL and the backend. The API is available at:

```text
http://localhost:8081
```

**Option B: backend from the IDE or Maven**

Start only the database:

```bash
docker compose up -d postgres
```

Then run the backend with the two required variables set.

Windows (PowerShell):

```powershell
$env:JWT_SECRET="your-secret-of-at-least-32-characters"
$env:DB_PASSWORD="postgres"
.\mvnw spring-boot:run
```

Linux / macOS:

```bash
JWT_SECRET="your-secret-of-at-least-32-characters" DB_PASSWORD=postgres ./mvnw spring-boot:run
```

The API is available at:

```text
http://localhost:8080
```

Flyway creates the tables on the first start.

---

### 4. Start the React frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend calls `http://localhost:8080/api` by default. With option A, create `frontend/.env.local` containing:

```text
VITE_API_URL=http://localhost:8081/api
```

Vite will display the local frontend URL in the terminal.

---

## API Documentation

The project includes Swagger / OpenAPI documentation.

After starting the backend, the REST API can be explored and tested through Swagger UI at `/swagger-ui/index.html`, locally or on the [live demo](https://victor-finance-api.onrender.com/swagger-ui/index.html).

Authentication-protected endpoints require a valid JWT access token.

---

## Error Handling

The backend includes centralized exception handling for API errors.

Examples include:

| Situation | Status |
| --- | --- |
| Validation error, malformed JSON, wrong parameter type | `400` |
| Missing, expired or invalid token, wrong credentials | `401` |
| Resource not found, or owned by another user | `404` |
| Username already taken, data conflict | `409` |
| Anything unexpected | `500` with a generic message |

Every error response contains a `message` field, so the frontend can always show the server's message.

---

## Engineering Highlights

This project demonstrates practical experience with:

- Java
- Spring Boot
- REST API design
- Layered backend architecture
- Spring Security
- JWT authentication
- Refresh tokens
- Authorization
- Ownership validation
- PostgreSQL
- Relational database modeling
- Spring Data JPA
- Hibernate
- Dynamic filtering
- Specifications
- Pagination
- Sorting
- Transactional service methods
- DTOs and mapping
- Exception handling
- React
- TypeScript
- Material UI
- Axios
- React state management
- React hooks
- Parallel API requests
- Data aggregation
- Financial analytics
- Data visualization
- Database migrations with Flyway
- Concurrency-safe writes (PostgreSQL upsert)
- Docker
- Integration testing with Testcontainers
- CI workflows
- Cloud deployment (Render, Neon, Netlify)

---

## Project Structure

```text
personal-finance-manager/
│
├── .github/
│   └── workflows/
│
├── docs/
│   └── screenshots/
│       ├── dashboard.jpeg
│       ├── spending-trend.jpeg
│       ├── transactions.jpeg
│       └── categories.jpeg
│
├── frontend/
│   ├── src/
│   ├── package.json
│   └── vite.config.ts
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   │       ├── application*.properties
│   │       └── db/migration/
│   └── test/
│       └── java/
│
├── .env.example
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

---

## Future Improvements

Possible future improvements include:

- Budgets and spending limits
- Recurring transactions
- CSV import/export
- Merchant information
- More advanced financial analytics
- Frontend automated tests
- Improved frontend code splitting
- Rate limiting on login
- Refresh token in an httpOnly cookie
- AI-suggested categories for new transactions
- Notifications
- Additional dashboard insights

---

## Project Status

The main application workflow is complete and functional:

```text
Authentication
      |
      v
Category Management
      |
      v
Transaction Management
      |
      v
Filtering / Sorting / Pagination
      |
      v
Financial Analytics
      |
      v
Interactive Dashboard
```

The application is deployed and publicly available (see *Live Demo*), with a passing backend test suite and a successful frontend production build.

---

## Author

**Victor Kutaba**

Software developer focused on **Java, Spring Boot, backend development and full-stack web applications**.

GitHub: [Kutaba-Victor-30127](https://github.com/Kutaba-Victor-30127)