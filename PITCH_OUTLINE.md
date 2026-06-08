# OrderUp POS — Pitch Proposal (convert to PDF)

## Problem
Small F&B businesses still take orders by hand — slow during rush, error-prone when modifiers are spoken quickly, and painful at checkout when guests split bills.

## Solution: OrderUp POS
A mobile-friendly web POS that models how a real café runs: tables, live orders, kitchen handoff, tax/service charges, and payments — with an **AI order capture** assistant that turns spoken-style text into billable line items.

## What we built (90 min MVP)
- **Backend-first** Spring Boot REST API with JPA entities: tables, menu, orders, payments
- **React UI** — table grid, order screen, payment flow (functional, not polished)
- **End-to-end AI** — `POST /api/ai/parse-order` calls OpenAI with the live menu and returns structured items for staff review
- **H2 demo DB** + MySQL profile for production alignment

## Why the AI feature matters
Waitstaff hear: *"Two caps, oat latte no sugar, and that almond pastry thing."*  
Instead of 6+ taps, they paste/type once → AI maps to menu IDs → staff confirm → order is on the bill.  
**Impact:** faster table turns, fewer mis-keys, works especially well on mobile web during floor service.

## Architecture highlights
- Clear domain model mirroring restaurant operations
- Stateless API, easy to add KDS / websocket sync later
- AI isolated in `AiOrderParsingService` with validation against real menu items
- Bill calculator centralizes SST (6%) and service (10%)

## Tradeoffs (intentional)
| Choice | Why |
|--------|-----|
| No auth in MVP | Speed; assume staff-only network |
| H2 default | Runs without MySQL install in interview |
| Simple split (even N) | Covers common case; item-level split later |
| Thin frontend | Time boxed; backend is the product core |

## What I'd build next (given more time)
1. Kitchen Display System with order status pipeline
2. WebSocket multi-terminal sync
3. Per-guest item splitting
4. Sales dashboard + low-stock alerts
5. Staff roles and shift reports

## Why choose this solution
- **Works end-to-end today** — not a slide deck
- **Grounded in real restaurant flow** — tables, mid-order edits, pay & free table
- **AI with purpose** — accelerates order entry, not a gimmick chatbot
- **Clean extension path** — Spring + React + MySQL matches enterprise F&B stack
