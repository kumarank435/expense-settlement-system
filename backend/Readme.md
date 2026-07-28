# Smart Group Expense Settlement System — Backend

A Spring Boot REST API for splitting group expenses (trips, flatmates, hangouts) and calculating the minimum number of transactions needed to settle everyone's balances.

## Features

- **JWT Authentication** — register/login with BCrypt-hashed passwords, stateless token-based auth
- **Groups** — create groups, owner/member roles, add or remove members (owner-only), leave group
- **Expenses** — record expenses with custom (non-equal) splits between members
- **Validation** — split amounts must exactly match the total; all split participants must be group members
- **Settlement Algorithm** — computes each member's net balance, then greedily matches the largest creditor with the largest debtor to minimize the total number of payments needed to settle the group
- **Balances endpoint** — per-member net balance (owed vs. owes), used to power a balance chart on the frontend
- **Global exception handling** — clean JSON error responses instead of raw stack traces

## Tech Stack

- Java 21, Spring Boot 4.1
- Spring Security + JWT (jjwt)
- Spring Data JPA + Hibernate
- MySQL
- Maven

## Architecture

```
controller/  → REST endpoints
service/     → business logic (validation, settlement algorithm)
repository/  → Spring Data JPA interfaces
entity/      → JPA entities (User, Group, GroupMember, Expense, ExpenseSplit)
dto/         → request/response objects
security/    → JWT filter, JWT util, custom UserDetailsService
config/      → Spring Security config, CORS, password encoder
```

**Entity relationships:**
- `User` — registered users
- `Group` — an expense group, has one `owner` (User)
- `GroupMember` — join table between User and Group, carries a `role` (OWNER/MEMBER)
- `Expense` — belongs to a Group, has a `paidBy` User and a total amount
- `ExpenseSplit` — one row per user per expense, storing their custom share of that expense

## The Settlement Algorithm

1. For every expense, credit the payer with the full amount and debit each split participant by their share. This produces one net balance per user (positive = owed money, negative = owes money).
2. Split users into two priority queues: creditors (largest owed first) and debtors (largest debt first).
3. Repeatedly match the largest creditor with the largest debtor, settle the smaller of the two amounts as one transaction, and requeue whichever side has a remaining balance.

This greedy approach minimizes the total number of transactions needed to settle the group, rather than naively settling every pairwise debt individually.

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Log in, returns JWT |
| POST | `/api/groups` | Create a group |
| GET | `/api/groups` | List groups the current user belongs to |
| GET | `/api/groups/{id}` | Get group details + members |
| POST | `/api/groups/{id}/members` | Add a member (owner only) |
| DELETE | `/api/groups/{id}/members/{userId}` | Remove a member (owner only) |
| POST | `/api/groups/{id}/leave` | Leave a group (not available to owner) |
| POST | `/api/groups/{id}/expenses` | Add an expense with custom splits |
| GET | `/api/groups/{id}/expenses` | List expenses in a group |
| PUT | `/api/groups/{id}/expenses/{expenseId}` | Edit an expense (payer or owner only) |
| DELETE | `/api/groups/{id}/expenses/{expenseId}` | Delete an expense (payer or owner only) |
| GET | `/api/groups/{id}/settlement` | Minimum-transaction settlement instructions |
| GET | `/api/groups/{id}/balances` | Per-member net balance |

All endpoints except `/api/auth/**` require a `Authorization: Bearer <token>` header.

## Running Locally

1. Create a MySQL database:
   ```sql
   CREATE DATABASE expense_db;
   ```

2. Set environment variables (or edit the fallback values directly in `application.properties`):
   ```
   DB_PASSWORD=your_mysql_password
   JWT_SECRET=a_long_random_secret_string
   ```

3. Run:
   ```bash
   ./mvnw spring-boot:run
   ```

The API will start on `http://localhost:8081`.

## Related Repo

Frontend (React): [expense-settlement-frontend](../expense-settlement-frontend)