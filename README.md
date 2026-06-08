# OrderUp POS

A lightweight Point of Sale system for a modern café/restaurant, built for a timed case study.

**Stack:** React (Vite) · Java 21 · Spring Boot 3 · MySQL (default) / H2 (optional demo profile)

## What it does

- **Table management** — 8 tables with status (FREE / OCCUPIED / PAYING)
- **Order taking** — open order, add/remove items, send to kitchen
- **Billing** — subtotal, 6% SST, 10% service charge, balance tracking
- **Payments** — cash/card, split bill evenly by N guests
- **AI order capture** — staff types natural language; OpenAI parses it into menu line items

## Quick start

### Prerequisites
- MySQL running on `localhost:3306` (e.g. MySQL Workbench)
- Database `orderup` is auto-created on first run

### Backend

```bash
cd backend
# Set your OpenAI API key — copy backend/.env.example to backend/.env
# Get key at: https://platform.openai.com/api-keys

mvn spring-boot:run
```

MySQL credentials are in `application-mysql.properties` (default: `root` / `admin123`).

API: http://localhost:8080/api/health

### Frontend

```bash
cd frontend
npm install
npm run dev
```

App: http://localhost:5173

### H2 in-memory (no MySQL)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

## Environment variables

| Variable | Required | Description |
|----------|----------|-------------|
| `OPENAI_API_KEY` | For AI feature | OpenAI API key from platform.openai.com |
| `SPRING_PROFILES_ACTIVE=mysql` | Optional | Switch from H2 to MySQL |

## API overview

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/tables` | List tables + active order |
| POST | `/api/tables/{id}/orders` | Open order |
| GET | `/api/menu` | Available menu items |
| GET | `/api/orders/{id}` | Order with bill |
| POST | `/api/orders/{id}/items` | Add line items |
| DELETE | `/api/orders/{id}/items/{itemId}` | Remove line |
| PATCH | `/api/orders/{id}/status` | Update status |
| POST | `/api/orders/{id}/payments` | Record payment |
| POST | `/api/ai/parse-order` | AI natural-language parsing |
| GET | `/api/admin/categories` | List menu categories |
| POST | `/api/admin/categories` | Create category |
| PUT | `/api/admin/categories/{id}` | Rename category |
| DELETE | `/api/admin/categories/{id}` | Delete category (blocked if items use it) |
| GET | `/api/admin/menu` | List all items (incl. hidden) |
| POST | `/api/admin/menu` | Add item `{ name, price, categoryId }` |
| PUT | `/api/admin/menu/{id}` | Update name, price, category, availability |
| DELETE | `/api/admin/menu/{id}` | Hide item from POS |

## Menu setup

**In the app:** open http://localhost:5173 → click **Menu Setup** → add categories, items, and edit prices.

**Via API (PowerShell example):**
```powershell
# Add category
Invoke-RestMethod -Method POST http://localhost:8080/api/admin/categories -ContentType "application/json" -Body '{"name":"Mains"}'

# Add item (RM 12.50 under category id 2)
Invoke-RestMethod -Method POST http://localhost:8080/api/admin/menu -ContentType "application/json" -Body '{"name":"Pasta Carbonara","price":12.50,"categoryId":2}'

# Update price
Invoke-RestMethod -Method PUT http://localhost:8080/api/admin/menu/5 -ContentType "application/json" -Body '{"price":13.00}'
```

**Via MySQL Workbench:** edit `menu_items` and `menu_categories` tables directly (not recommended during service).

## AI feature

Staff enter free text like *"2 cappuccinos, 1 almond croissant, latte oat milk no sugar"*. The backend sends the current menu to GPT-4o-mini and returns structured `{ menuItemId, quantity, notes }` for review before adding to the order.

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
├── backend/          # Spring Boot REST API
├── frontend/         # React POS UI
└── README.md
```
