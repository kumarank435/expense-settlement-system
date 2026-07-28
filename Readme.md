# Smart Group Expense Settlement System

A full-stack app for splitting group expenses (trips, flatmates, hangouts) and calculating the minimum number of transactions needed to settle everyone's balances — a "Splitwise-style" app with a custom-built debt-minimization algorithm.

## Structure

```
expense-settlement-system/
├── backend/    → Spring Boot REST API (Java, MySQL, JWT auth)
└── frontend/   → React frontend (Vite)
```

See each folder's own README for detailed setup instructions, API docs, and architecture notes.

## Features

- JWT authentication (register/login, BCrypt password hashing)
- Groups with owner/member roles
- Expenses with custom (non-equal) splits, fully validated server-side
- A greedy settlement algorithm that computes the **minimum number of transactions** needed to settle a group, rather than naively settling every pairwise debt
- Full CRUD on expenses (add/edit/delete, permission-checked)
- Leave group / add-remove members
- Balance chart showing each member's net position

## Tech Stack

**Backend:** Java 21, Spring Boot 4.1, Spring Security + JWT, Spring Data JPA, MySQL, Maven
**Frontend:** React 19, Vite, React Router, Axios

## Running Locally

**Backend:**
```bash
cd backend
./mvnw spring-boot:run
```
Runs on `http://localhost:8081`. Requires a local MySQL database — see `backend/README.md` for setup.

**Frontend:**
```bash
cd frontend
npm install
npm run dev
```
Runs on `http://localhost:5173`.

## The Settlement Algorithm

1. For every expense, credit the payer with the full amount and debit each split participant by their share — producing one net balance per user.
2. Split users into two priority queues: creditors (largest owed first) and debtors (largest debt first).
3. Repeatedly match the largest creditor with the largest debtor, settle the smaller of the two amounts, and requeue whichever side still has a remaining balance.

This minimizes the total number of transactions needed to settle the group.