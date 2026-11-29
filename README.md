
# FinLedger

A secure wallet and money-transfer REST API built with Java and Spring Boot.

## Tech Stack

- Java 21
- Spring Boot 4.2.0
- Spring Data JPA / Hibernate
- Spring Security
- PostgreSQL 18
- Maven
- Flyway
- JUnit 5

## Project Goals

FinLedger aims to demonstrate reliable financial transaction processing through:

- Double-entry bookkeeping
- Transaction management
- Pessimistic locking
- Idempotent API operations
- JWT authentication and authorization
- Financial reconciliation

## Current Status

Project initialization completed.

- Spring Boot application generated.
- Maven Wrapper configured.
- PostgreSQL database connection verified.
- Hibernate initialized.
- Flyway initialized.

Financial features are under development.

## Implemented Features

### M1 — Database and JPA Foundation
- PostgreSQL database integration
- Flyway database migrations
- User and Account entities
- Spring Data JPA repositories
- One-to-many User-to-Account relationship
- Database constraints and indexes
- Health check endpoint

### M2 — Authentication and Authorization
- User registration
- BCrypt password hashing
- Login using email and password
- JWT access-token generation and validation
- Stateless Spring Security configuration
- Bearer token authentication filter
- Protected API endpoints
- Current authenticated user endpoint

## Authentication API

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| GET | `/api/health` | Application health check | Public |
| POST | `/api/auth/register` | Register a new user | Public |
| POST | `/api/auth/login` | Authenticate and receive JWT | Public |
| GET | `/api/auth/me` | Get current authenticated user | Required |

### Registration

Request:

    POST /api/auth/register

    {
      "email": "user@example.com",
      "password": "StrongPass123"
    }

Returns user details, including ID, email, role and creation timestamp. Password hashes are not returned.

### Login

Request:

    POST /api/auth/login

    {
      "email": "user@example.com",
      "password": "StrongPass123"
    }

Returns:

    {
      "accessToken": "<JWT>",
      "tokenType": "Bearer",
      "expiresIn": 900
    }

### Accessing Protected Endpoints

Include the JWT in the HTTP Authorization header:

    Authorization: Bearer <JWT>

Requests without a valid token receive HTTP 401 Unauthorized.

## Security

- Passwords are hashed using BCrypt.
- JWT tokens are signed and validated by the backend.
- JWT signing secret is supplied through the `JWT_SECRET_BASE64` environment variable.
- Access-token expiration is configurable; the current default is 15 minutes.
- Spring Security uses stateless session management.
- Registration and login are public; other API routes require authentication.

## Testing

The current test suite contains 10 tests.

- User and account persistence tests
- Registration and duplicate-email tests
- Password hashing verification
- Login and JWT generation
- Invalid credentials handling
- Protected endpoint authentication
- Invalid and missing JWT handling

Latest verified result: 10 tests passed, 0 failures, 0 errors.

## Running Locally

Set the database password:

```powershell
$env:DB_PASSWORD="your_database_password"
```

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Build the project:

```powershell
.\mvnw.cmd clean verify
```

## Database

Database: `finledger_db`

Database engine: PostgreSQL

## License

