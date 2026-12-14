# SAFAL College Café

A responsive café app served by a Cloudflare Worker with shared D1 storage.

## Features
Searchable menu, categories, vegetarian filtering, cart, table-specific QR codes, kitchen notes, server-priced pay-at-counter orders, order status, printable bills, WhatsApp order drafts and an owner dashboard.

## Change prices
Open **Café owner → Manage menu & prices**, enter a rupee price, choose availability and press **Save**. The server permits changes only when the Sites-authenticated email matches the `ADMIN_EMAIL` environment variable. The configured placeholder is `nsutsafal@gmail.com`; no Gmail account was created or verified. Replace it with the actual owner's login email before operating. Old bills keep original item names and prices.

## Build and validation
`npm run build` embeds the web assets into `dist/server/index.js`. `npm test` verifies API authorization, cross-origin rejection, server-calculated totals, receipt access and invalid baskets. Tables are declared in `drizzle/0000_cafe.sql`; Sites provisions D1 and applies migrations on deployment. No npm dependencies are required.

## Operating limits
Online payments are not connected. Orders are unpaid and settled at the counter; bills are not tax invoices. Replace sample menu, prices, photos and sample 5% tax before use. WhatsApp currently opens a customer-reviewed message, not automatic Business API notifications. Add verified payment webhooks for online payments. Settings are shared in D1; order receipt tokens are kept in the customer browser. A lost browser loses access to that customer's receipt history; the owner retains order access. The dashboard lists the latest 100 orders. Review privacy/retention and abuse protection before opening the café to public traffic. No security audit has been performed.

## External services
Sites supplies authentication and hosting. Unsplash supplies sample food photos; Google Fonts supplies fonts; qrserver.com creates table QR images. Preview is private. Public audience must be explicitly enabled before distributing customer QR codes.
