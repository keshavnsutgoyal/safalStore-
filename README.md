# SAFAL · NSUT Café — menu to WhatsApp

A calm, mobile-friendly QR menu. Customers browse dishes, build a cart and open WhatsApp with a prepared message to the café. They review and tap Send. There are no table numbers, checkout, customer order records, order history, receipts or kitchen dashboard in this app.

## Customer data
The cart and note are kept in page memory only and reset when the page reloads. They are never sent to this app's server. The selected cart becomes a WhatsApp message only when the customer opens WhatsApp. The app has no order-recording or payment-recording API. Old prototype local-storage keys are removed when the updated app loads. WhatsApp conversations have WhatsApp's own storage/privacy behaviour; the app does not control that. Ordinary hosting access logs may exist, but the cart is not included in this app's API requests.

## Admin panel
**Admin → enter a price → Save.** Availability can also be switched off. Prices and availability are shared through D1. Only the configured Sites-authenticated owner account can save changes. The contact email `nsutsafal@gmail.com` is a demo label, not a password or a created Gmail account. The menu and business contact settings are the only active app records.

## WhatsApp connection
The configured business number is `+91 9548844115`. The app uses WhatsApp's official click-to-chat URL with a prefilled message containing quantities, dish names, unit prices, an estimated total and the optional note. These drafts are editable, so café staff must confirm the actual bill and availability in chat. Clicking the link does not send a message or charge money. The café can change the destination in the Admin panel.

## Payment and bills
WhatsApp supports payments to registered businesses in India when the relevant accounts are eligible and enabled. The café must set that up in its own WhatsApp/payment account. Alternatively, the café can send its verified UPI or payment-provider link in chat. The website does not start a payment, know whether a payment succeeded or issue a paid invoice. Café staff must confirm receipt in their bank/payment account and send the final bill or receipt in WhatsApp. A screenshot or editable message alone is not proof of payment. No UPI PIN, OTP, bank details or payment credentials are collected by this website.

Official references:
- https://faq.whatsapp.com/5913398998672934/
- https://faq.whatsapp.com/1293279751500598/
- https://faq.whatsapp.com/2224724787918726/

## Artifact
`../artifacts/safal-cafe-demo.html` opens as a standalone interactive demo. Use **Try admin panel** to change demo prices. Only demo menu/contact settings are stored in the browser; customer carts are memory-only. WhatsApp opens a real draft addressed to the supplied café number. The demo has no authentication and is not the production app.

## Build and checks
`npm run build` embeds web assets in `dist/server/index.js`. `npm test` verifies owner authorization, cross-origin protection, valid prices, menu updates, the absence of order endpoints and a memory-only cart. `node scripts/build-demo.mjs` creates the artifact. The production Worker uses Sites authentication and D1. No npm dependencies are required.

## Launch status
Hosted preview is owner-private. Public access must be explicitly enabled before customers can use its QR/menu. Replace the sample dishes, photos and prices with the approved café menu before launch. WhatsApp-number registration and payment eligibility have not been independently verified. No live message or financial transaction was sent during testing. The app has not had an independent security audit.

External services: Sites (hosting/authentication/settings), Unsplash (sample photos), Google Fonts (typography), qrserver.com (menu QR), WhatsApp (customer messaging). The original schema includes an unused prototype order table; this app has no code path that reads or writes it.

The simplified interface has no search, category filters, promotional hero, separate settings screens, WhatsApp test tool or clear-cart button. Quantity controls remove individual items. Admin contains prices, availability, the WhatsApp number and QR printing in one screen.

Campus styling uses a compact NSUT café heading, navy type and a warm red accent. The large promotional banner/image, table selection and My orders are absent.
