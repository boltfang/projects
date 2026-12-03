# Banking App CLI Application

A command-line banking application built with Java and Maven. Relational financial stat (customers, employees, bank accounts, and transaction) is stored in **PostgreSQL**, while notes and employee audit activity logs are stored in **MongoDB**. Authentication uses salted **PBKDF2-HMAC-SHA256** password hashing via `PasswordUtil`, paired with role-based access control (RBAC) for employees and ownership checks for customers.

---

## Features

### Customer Features
* Register a customer account and log in with email and password verified via PBKDF2-HMAC-SHA256.
* View owned bank accounts, current balances, account statuses, and transaction history.
* Perform deposits, withdrawals, and transfers across owned/valid accounts with input validation and ownership enforcement.
* Filter account transactions by transaction type and/or date range.

### Employee Features
* Register and authenticate employee accounts with role enforcement (`EMPLOYEE`).
* Look up customers and inspect their bank accounts and transaction history (automatically logging `VIEW_ACCOUNT` audit entries).
* Freeze and unfreeze bank accounts with reason notes (`FREEZE_ACCOUNT` / `UNFREEZE_ACCOUNT`) and tag/log the event.
* Execute wire transfers and record corresponding wire-transfer notes (`WIRE_TRANSFER`).
* Add account notes with normalized tags, optional linked transaction IDs, and suspicious-activity flagging (`suspicious-activity`).
* View notes on an account (newest first), filter notes by tag(s), author, or date range, and search notes by one or more tags across a single account or all accounts.
* View accounts with open suspicious flags and list distinct tags.
* View account activity logs and filter activity logs by employee ID, action type (supporting spaces, hyphens, and underscores), account ID, or date range.

---

## Technologies Used

* **Language & Build:** Java, Maven
* **Relational Database:** PostgreSQL (JDBC)
* **Document Database:** MongoDB
* **Security:** `PasswordUtil` with salted PBKDF2-HMAC-SHA256 password hashing and verification
* **Date/Time:** `java.time` (`Instant`, `LocalDate`, `LocalDateTime`, `ZoneId`, `DateTimeFormatter` normalized to `yyyy-MM-dd HH:mm:ss`)

---

## Project Architecture

The codebase separates CLI presentation, domain business logic, persistence abstractions, and models across clear packages:

* **CLI Entry & Menus (`com.bankapp.Main`):** Handles user prompts, input parsing/normalization, session menus for customers and employees, date formatting (`yyyy-MM-dd HH:mm:ss`), and top-level exception handling.
* **Service Layer (`Service.*` / `com.bankapp.Service.*`):** Enforces business rules, input validation, ownership checks, tag normalization, filter validation, and automatic activity logging.
* **DAO Layer (`DAO.*` / `com.bankapp.Dao.*`):** Encapsulates PostgreSQL JDBC queries/transactions and MongoDB collection queries, filters, and aggregations.
* **Models & Config (`Models.*` / `com.bankapp.Models.*` / `com.bankapp.Config.*`):** Defines entities, records, enums, and security helpers.

---

## PostgreSQL Database Design

### Logical Schema & Relationships

```text
+------------------+       1        * +-------------------+       1        * +-------------------+
|    customers     |------------------|   bank_accounts   |------------------|   transactions    |
+------------------+                  +-------------------+                  +-------------------+
| customer_id (PK) |                  | account_id (PK)   |                  | transaction_id(PK)|
| first_name       |                  | customer_id (FK)  |                  | account_id (FK)   |
| last_name        |                  | account_type      |                  | transaction_type  |
| email (UNIQUE)   |                  | balance           |                  | amount            |
| password_hash    |                  | status            |                  | result            |
| role             |                  | created_at        |                  | created_at        |
+------------------+                  +-------------------+                  | employee_id (FK)  |
                                                                             +-------------------+
                                                                                       *
+------------------+                                                                   |
|    employees     |-------------------------------------------------------------------+
+------------------+                                 0..1 (nullable)
| employee_id (PK) |
| first_name       |
| last_name        |
| email (UNIQUE)   |
| password_hash    |
| role             |
+------------------+
```

## MongoDB Database Design

### Collections
1. **`account_notes`** : Stores employee investigation and interaction notes attached to bank accounts, with tags, timestamps, author IDs, and optional linked transaction IDs.
2. **`activity_logs`** : Stores immutable-style audit events recording employee actions (`VIEW_ACCOUNT`, `WIRE_TRANSFER`, `FREEZE_ACCOUNT`, `UNFREEZE_ACCOUNT`, `ADD_NOTE`).

### Sample Documents

**Account Note Document:**
```json
{
  "_id": { "$oid": "674d1a2b3c4d5e6f7a8b9c01" },
  "accountId": 2,
  "employeeId": 1,
  "text": "Flagged unusual outbound wire activity; awaiting customer callback.",
  "tags": ["fraud-review", "suspicious-activity"],
  "createdAt": { "$date": "2026-12-02T15:08:30.000Z" },
  "transactionId": 104
}
```

**Activity Log Document:**
```json
{
  "_id": { "$oid": "674d1b4e5f6a7b8c9d0e1f02" },
  "employeeId": 1,
  "action": "FREEZE_ACCOUNT",
  "customerId": null,
  "accountId": 3,
  "timestamp": { "$date": "2026-12-02T15:00:59.000Z" },
  "details": "Added note with tags: account-frozen"
}
```

## Note Tag Format Rules and Suggested Tags

### Tag Normalization Rules
When tags are processed in `EmployeeService.normalizeTags(...)`:
* Trims leading/trailing whitespace and converts characters to lowercase.
* Replaces spaces and underscores (`[\s_]+`) with a single hyphen (`-`).
* Collapses consecutive hyphens (`-{2,}`) into one and strips leading/trailing hyphens (`^-|-$`).
* Deduplicates tags and discards blank entries.
* If `suspicious` is `true`, automatically ensures `suspicious-activity` is included; requires at least one non-empty tag when adding a note or searching by tag.

### Suggested Tags (`EmployeeService.SUGGESTED_TAGS`)
* `general`
* `wire-transfer`
* `suspicious-activity`
* `customer-contact`
* `customer-request`
* `fraud-review`

---

## Why Each Type of Data Is Stored in Its Database

* **PostgreSQL (Relational):** Balances, account statuses, customer/employee records, and ledger transactions demand ACID transactions, relational foreign keys, and strict numeric precision so money movement cannot suffer from partial updates or orphan records.
* **MongoDB (Document):** Account notes have variable tag arrays and free-form investigation text, and activity logs are high-volume event records queried flexibly by employee or action type without rigid relational joins.

## How Cross-Database References and Consistency Are Handled

* **ID References:** MongoDB documents store numeric identifiers from PostgreSQL (`accountId`, `employeeId`, `customerId`, and optional `transactionId`) rather than foreign keys.
* **Write & Audit Logging:** Domain state mutations happen in PostgreSQL/service methods first, followed by note/log writes in MongoDB. `EmployeeService.recordActivityLog(...)` wraps log recording in a `try/catch` block so a logging issue does not break the primary operation.
* **Inclusive Date-Range Normalization:** CLI date filters convert `yyyy-MM-dd` inputs to `Instant` boundaries.

---

## Configuration Process

1. Configure your PostgreSQL connection settings (JDBC URL, username, password) and MongoDB connection string / database name in your configuration class or environment variables/properties file before running the app (do so by creating a /resources directory inside src/main/java/com/bankapp -- then create an application.properties file to put the configurations).
3. For a clean test/reset cycle, truncate relational tables in PostgreSQL (`TRUNCATE ... RESTART IDENTITY CASCADE;`) and clear MongoDB collections (`deleteMany({})`).

---

## How Employee Accounts Are Created or Seeded

* **Registration & Hashing:** Employee accounts can be created via `EmployeeService.registerEmployee(employee)`, which validates required fields (`firstName`, `lastName`, valid email, password length greater than or equal to 8) and hashes the plaintext password with `PasswordUtil.hashPassword(...)`.
* **Login & Role Check:** `EmployeeService.loginEmployee(email, password)` verifies the password against the stored hash using `PasswordUtil.verifyPassword(...)` and requires `role` to equal `"EMPLOYEE"` (case-insensitive), throwing a `SecurityException` otherwise.

---

## Setup and Run Instructions

### 1. Start PostgreSQL and MongoDB
* **PostgreSQL:** Start the PostgreSQL service and create your application database.
* **MongoDB:** Start the `mongod` service (or MongoDB container) and verify it is listening on your configured port.

### 2. Compile and Run with Maven
```bash
mvn --% clean compile exec:java -Dexec.mainClass="com.bankapp.Main"
```

---

## Test Instructions

1. Run unit and integration tests via Maven:
   ```bash
   mvn test
   ```
2. For end-to-end CLI verification:
   * Reset PostgreSQL and MongoDB test data so IDs and timestamps are clean.
   * Test customer registration/login, account creation/viewing, deposits/withdrawals/transfers, and transaction type/date filters.
   * Test employee login, account lookup (`VIEW_ACCOUNT`), freeze/unfreeze (`FREEZE_ACCOUNT` / `UNFREEZE_ACCOUNT`), wire transfers (`WIRE_TRANSFER`), note creation with tags/suspicious flags (`ADD_NOTE`), note filtering and tag search, and activity log filtering.

---

## DAO Implementation

* **PostgreSQL DAOs (`EmployeeDAO`, `CustomerDao`, `BankAccountDAO`, `TransactionDAO`):** Use JDBC (`Connection`, `PreparedStatement`, `ResultSet`) to execute parameterized SQL queries, map rows into domain models, and enforce transactional balance updates.
* **MongoDB DAOs (`NoteDao`, `ActivityLogDao`):** Build BSON filters and sort/projection pipelines against MongoDB collections to support newest-first note retrieval, single/multi-tag matching, employee/account/date filtering, distinct tag lookup, and accounts with open suspicious flags.

---

## Known Limitations


* Deleting or resetting records in one database without resetting the other can leave orphaned IDs (for example, notes or logs referencing an `accountId` or `employeeId` from a prior run).
* Prompts are interactive and line-based, so malformed numbers or invalid dates surface as validation/parse errors for the current menu action rather than field-by-field inline retries.

---
