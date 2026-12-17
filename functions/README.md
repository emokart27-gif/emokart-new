# EmoKart Cloud Functions — Abuse Protection Backend

Firebase Cloud Functions v2 backend enforcement for EmoKart's named Firestore database (`ai-studio-android-emokartn-f835b03c-8a82-406f-8acd-2c3d053c1083`).

## Exported Functions
- **`onOrderCancelledEnforceAbuse`** (`orders/{orderId}` update trigger): Authoritatively calculates stage-based cancellation fees from the order's prior stage, writes server-timestamped `cancellationLogs` (idempotent), enforces 24-hour (`>= 3`) and 15-minute rapid (`>= 2`) cooldown/COD rules, updates `pendingCancellationFee`, and sends `SUSPICIOUS_CANCEL_ALERT` notifications to the Vendor and assigned Rider.
- **`onOrderCreatedGuardAbuse`** (`orders/{orderId}` create trigger): Defense-in-depth server check that automatically cancels orders (`status = "CANCELLED"`, `paymentStatus = "AUTO_BLOCKED"`) if the customer is suspended, inside a 24h cooldown, attempting COD while `codDisabled`, or missing `previousCancellationFeeDue`, and immediately alerts Vendor and Rider.
- **`adminManageFlaggedUser`** (`onCall`): Admin-verified callable supporting `RESET_UNBLOCK`, `REENABLE_COD`, `WAIVE_FEE`, and `PERMANENT_SUSPEND` with audit logging.

## Local Unit Tests
```bash
cd functions && node --test test/abuseEngine.test.js
```

## Deploy to Firebase
```bash
cd functions && npm install
firebase deploy --only functions
```
