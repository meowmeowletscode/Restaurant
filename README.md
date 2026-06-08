# OrderUp POS

A lightweight Point of Sale system for a modern café/restaurant, built for a timed case study.

**Stack:** React (Vite) + React Router · Java 21 · Spring Boot 3 · MySQL (default) / H2 (optional demo profile)

## What it does

- **Table management** — 8 tables; status is FREE until food is ordered, then OCCUPIED / PAYING
- **Order taking** — lazy order creation (order starts when first item is added), qty +/- controls, duplicate items auto-merge
- **Billing** — subtotal, 6% SST, 10% service charge, balance tracking (RM)
- **Payments** — cash/card, split bill evenly by N guests
- **Menu setup** — manage categories (add/edit/delete) and menu items with prices
- **AI order capture** — staff types natural language; OpenAI parses it into menu line items (requires API key)
- **URL routing** — refresh keeps you on the same page (`/`, `/tables/{id}`, `/menu-setup`)

## Quick start

### Prerequisites
- Java 21, Node.js 18+, Maven
- MySQL running on `localhost:3306` (e.g. MySQL Workbench)
- Database `orderup` is auto-created on first run

### Backend (Windows)

```powershell
# From project root — builds cleanly and loads backend/.env if present
.\run-backend.ps1
```

Or manually:

```bash
cd backend
# Optional: copy .env.example to .env and set OPENAI_API_KEY
mvn clean package -DskipTests
java -jar target/pos-backend-1.0.0.jar
```

MySQL credentials: `application-mysql.properties` (default `root` / `admin123`).

API: http://localhost:8080/api/health

### Frontend

```bash
cd frontend
npm install
npm run dev
```

App: http://localhost:5173

| Route | Page |
|-------|------|
| `/` | Tables overview |
| `/tables/{id}` | Order screen |
| `/menu-setup` | Menu & category admin |

### H2 in-memory (no MySQL)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### Seed / reset data

- SQL scripts: `backend/sql/seed-data.sql`, `backend/sql/cleanup-empty-orders.sql`

## Environment variables

| Variable | Required | Description |
|----------|----------|-------------|
| `OPENAI_API_KEY` | For AI feature | Set in `backend/.env` or env var |
| `SPRING_PROFILES_ACTIVE=h2` | Optional | Use in-memory H2 instead of MySQL |

## API overview

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/health` | Health check + `aiConfigured` flag |
| GET | `/api/tables` | List tables + active order |
| POST | `/api/tables/{id}/orders` | Open or reuse empty draft order |
| DELETE | `/api/orders/{id}` | Cancel empty order (no items) |
| GET | `/api/menu` | Available menu items |
| GET | `/api/orders/{id}` | Order with bill |
| POST | `/api/orders/{id}/items` | Add items (merges same item + notes) |
| POST | `/api/orders/{id}/items/{itemId}/quantity` | Set quantity `{ "quantity": 2 }` |
| DELETE | `/api/orders/{id}/items/{itemId}` | Remove line (deletes order if last item) |
| POST | `/api/orders/{id}/status` | Update status e.g. `SENT_TO_KITCHEN` |
| POST | `/api/orders/{id}/payments` | Record payment |
| POST | `/api/ai/parse-order` | AI natural-language parsing |
| GET | `/api/admin/categories` | List categories |
| POST | `/api/admin/categories` | Create category |
| PUT | `/api/admin/categories/{id}` | Rename category |
| POST | `/api/admin/categories/{id}/delete` | Delete category (blocked if items use it) |
| GET | `/api/admin/menu` | List all items (incl. hidden) |
| POST | `/api/admin/menu` | Add item `{ name, price, categoryId }` |
| PUT | `/api/admin/menu/{id}` | Update name, price, category, availability |
| DELETE | `/api/admin/menu/{id}` | Hide item from POS |

## Menu setup

**In the app:** http://localhost:5173/menu-setup

- Add / rename / delete categories (delete blocked if items still use the category)
- Add menu items, edit prices inline, hide/show items

**Via API (PowerShell):**
```powershell
Invoke-RestMethod -Method POST http://localhost:8080/api/admin/categories -ContentType "application/json" -Body '{"name":"Mains"}'
Invoke-RestMethod -Method POST http://localhost:8080/api/admin/menu -ContentType "application/json" -Body '{"name":"Nasi Lemak","price":8.50,"categoryId":2}'
```

## AI feature

Staff enter free text like *"2 cappuccinos, 1 almond croissant"*. The backend sends the live menu to GPT-4o-mini and returns `{ menuItemId, quantity, notes }` for review before adding.

Set `OPENAI_API_KEY` in `backend/.env` (copy from `.env.example`). Without a key, the AI button shows a configuration error — the rest of the POS works normally.

## What I'd build next

1. Kitchen Display System (real-time ticket queue)
2. WebSocket sync across multiple POS terminals
3. Per-item bill splitting and partial payments UI
4. Daily sales dashboard and inventory depletion
5. Staff auth + role-based permissions
6. Customer QR ordering with upsell recommendations

## Project structure

```
Restaurant/
├── backend/
│   ├── sql/              # seed & cleanup scripts
│   └── src/main/java/    # Spring Boot API
├── frontend/             # React POS UI
├── run-backend.ps1       # Start backend (clean build + .env)
└── README.md
```
