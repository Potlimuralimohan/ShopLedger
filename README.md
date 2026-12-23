# ShopLedger

ShopLedger is a single shop point of sale and inventory application. A shop owner can bill products, review orders and invoices, track customer credit, receive stock and review gross profit by product.

This repository contains the Spring Boot and React adaptation of the ShopLedger Node.js/Express project.

## Features

- Owner sign-in with Spring Security, BCrypt password hashes and HTTP sessions
- POS billing with product quantities, HSN based GST and coupon discounts
- Order history, printable invoices and cancellation with stock restoration
- Khata credit balances and payment settlements
- Stock receipts, daily stock movements and weighted average cost reporting
- PostgreSQL persistence through Spring Data JPA

UPI is recorded as a payment mode. The owner confirms the payment separately. Product profit is gross profit before shop expenses.

## Architecture

```text
React / Vite (localhost:5173)
          | REST API
Spring Boot (127.0.0.1:8080)
          | Spring Data JPA
PostgreSQL
```

Orders are stored in `sales_orders` and `order_items`. Products and stock movements use `products` and `stock_movements`. Khata records use `customers` and `settlements`. Owner accounts use `shop_owners`.

## Run locally on Windows

Install Java 21, Maven, Node.js 24 and PostgreSQL 18. Open PowerShell in the repository root.

Start PostgreSQL and the API in the first window

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-backend-postgres.ps1
```

The script creates a separate password protected PostgreSQL instance on `127.0.0.1:55432` on first use. Credentials are encrypted for the current Windows user and stored under the ignored `backend/data` directory. The execution policy option applies to this PowerShell process.

Start React in a second window from the repository root

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

Open [http://localhost:5173](http://localhost:5173). Create the first owner account on the setup page. A new database is seeded with example products and customers.

To inspect the database, run the following from the repository root and enter `\dt` in psql

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\open-postgres.ps1
```

Use `\q` to leave psql. Stop the API and Vite with Ctrl+C in their terminals. Stop the local database with `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\stop-postgres-local.ps1`.

## Run with an existing PostgreSQL server

Create a database and a login that can create tables in its schema. On a server where you have administrator access, `database/create-postgres.sql` creates the `shopledger` login and database if they do not exist. It leaves existing accounts unchanged.

Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` in the API terminal. For example, in PowerShell

```powershell
$env:DB_URL = 'jdbc:postgresql://127.0.0.1:5432/shopledger'
$env:DB_USERNAME = 'shopledger'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Database password' -AsSecureString)).Password
Set-Location backend
mvn spring-boot:run
```

For Docker, set `POSTGRES_PASSWORD` before running `docker compose up -d` from the root. Use the same value for `DB_PASSWORD`, set `DB_URL` to `jdbc:postgresql://127.0.0.1:5432/shopledger` and `DB_USERNAME` to `shopledger` when starting the API. Start the frontend as shown above.

For a file based H2 development database, run `mvn spring-boot:run "-Dspring-boot.run.profiles=h2"` from `backend`. H2 and PostgreSQL data are stored separately.

## Verify

Run `mvn test` from `backend` for the JUnit pricing and inventory tests. Run `npm ci` and `npm run build` from `frontend` for the React build. GitHub Actions runs both checks on pushes and pull requests.

## Project layout

| Directory | Purpose |
| --- | --- |
| `backend/src/main/java` | REST controllers, services, entities and repositories |
| `backend/src/test` | Backend unit tests |
| `frontend/src` | React screens and styles |
| `scripts` | Windows local PostgreSQL startup and inspection |
| `database` | PostgreSQL setup for an existing server |

Local databases, credentials, build outputs and the legacy Node data snapshot are excluded from Git. The app uses a single shop owner account. Review deployment security and database migrations before exposing it to a network.
