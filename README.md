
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

