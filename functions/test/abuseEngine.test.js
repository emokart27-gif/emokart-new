"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  DEFAULT_POLICY,
  calculateCancellationFee,
  evaluateAbuse,
  isSuspiciousCancellation,
  validateOrderAgainstAbuse,
  buildVendorAlertNotification,
  buildRiderAlertNotification,
} = require("../abuseEngine");

test("Stage-based fee is FREE before vendor acceptance", () => {
  const res = calculateCancellationFee("PLACED", 400, 440, DEFAULT_POLICY);
  assert.equal(res.isFree, true);
  assert.equal(res.feeAmount, 0);
  assert.equal(res.stageCode, "pending");
});

test("Stage-based fee applies 10% after vendor accept with minimum fee floor", () => {
  // 10% of ₹150 = ₹15, floored to flatMinimumFee ₹20
  const low = calculateCancellationFee("ACCEPTED", 150, 180, DEFAULT_POLICY);
  assert.equal(low.isFree, false);
  assert.equal(low.feeAmount, 20);

  // 10% of ₹400 = ₹40
  const mid = calculateCancellationFee("ACCEPTED", 400, 440, DEFAULT_POLICY);
  assert.equal(mid.feeAmount, 40);
});

test("Stage-based fee applies 50% after cooking starts and respects maxPenaltyCap", () => {
  const prep = calculateCancellationFee("PREPARING", 400, 440, DEFAULT_POLICY);
  assert.equal(prep.stageCode, "preparing");
  assert.equal(prep.feeAmount, 200);

  // 50% of ₹800 = ₹400, capped at maxPenaltyCap ₹250
  const capped = calculateCancellationFee("PREPARING", 800, 860, DEFAULT_POLICY);
  assert.equal(capped.feeAmount, 250);
});

test("Stage-based fee applies 100% after ready/out for delivery up to cap and order total", () => {
  const ready = calculateCancellationFee("READY_FOR_PICKUP", 220, 250, DEFAULT_POLICY);
  assert.equal(ready.feeAmount, 220);

  const big = calculateCancellationFee("OUT_FOR_DELIVERY", 900, 950, DEFAULT_POLICY);
  assert.equal(big.feeAmount, 250);
});

test("Disabling stage-based cancellation policy yields zero fee at any stage", () => {
  const res = calculateCancellationFee("PREPARING", 500, 540, { ...DEFAULT_POLICY, enabled: false });
  assert.equal(res.isFree, true);
  assert.equal(res.feeAmount, 0);
});

test("Abuse engine triggers 24h block & COD disable on 3 cancellations within 24h", () => {
  const now = 1_760_000_000_000;
  const logs = [
    { timestamp: now - 5 * 60_000, orderCreatedAt: now - 60 * 60_000 },
    { timestamp: now - 2 * 3600_000, orderCreatedAt: now - 3 * 3600_000 },
    { timestamp: now - 6 * 3600_000, orderCreatedAt: now - 7 * 3600_000 },
  ];
  const decision = evaluateAbuse(logs, now, {});
  assert.equal(decision.triggeredBy24hThreshold, true);
  assert.equal(decision.abuseTriggered, true);
  assert.equal(decision.newCodDisabled, true);
  assert.equal(decision.newIsFlagged, true);
  assert.ok(decision.newBlockedUntilMillis > now);
  assert.equal(isSuspiciousCancellation(decision, "pending"), true);
});

test("Abuse engine triggers on 2 rapid place-and-cancel orders within 15 minutes", () => {
  const now = 1_760_000_000_000;
  const logs = [
    { timestamp: now - 2 * 60_000, orderCreatedAt: now - 6 * 60_000 },
    { timestamp: now - 8 * 60_000, orderCreatedAt: now - 12 * 60_000 },
  ];
  const decision = evaluateAbuse(logs, now, {});
  assert.equal(decision.triggeredBy15mRapidThreshold, true);
  assert.equal(decision.abuseTriggered, true);
});

test("Order creation guard blocks suspended, cooled-down, COD-disabled, and unpaid-fee orders", () => {
  const now = 1_760_000_000_000;
  assert.equal(
    validateOrderAgainstAbuse({ paymentMethod: "UPI" }, { blocked: true }, now).reasonCode,
    "PERMANENTLY_SUSPENDED"
  );
  assert.equal(
    validateOrderAgainstAbuse({ paymentMethod: "UPI" }, { blockedUntil: now + 60_000 }, now).reasonCode,
    "COOLDOWN_ACTIVE"
  );
  assert.equal(
    validateOrderAgainstAbuse({ paymentMethod: "COD" }, { codDisabled: true }, now).reasonCode,
    "COD_DISABLED"
  );
  assert.equal(
    validateOrderAgainstAbuse(
      { paymentMethod: "UPI", previousCancellationFeeDue: 0 },
      { pendingCancellationFee: 85 },
      now
    ).reasonCode,
    "UNPAID_CANCELLATION_FEE"
  );
  assert.equal(
    validateOrderAgainstAbuse(
      { paymentMethod: "UPI", previousCancellationFeeDue: 85 },
      { pendingCancellationFee: 85, codDisabled: true },
      now
    ).allowed,
    true
  );
});

test("Vendor and Rider suspicious alert builders set SUSPICIOUS_CANCEL_ALERT type", () => {
  const order = {
    vendorOwnerAuthUid: "vendor_1",
    vendorName: "Spice Garden",
    partnerAuthUid: "rider_1",
    customerName: "Priya Nair",
  };
  const vAlert = buildVendorAlertNotification(
    order,
    "ord_123456",
    { stageLabel: "Cooking / Preparing Started", feeAmount: 120 },
    { cancellationCount24h: 3, abuseTriggered: true }
  );
  assert.equal(vAlert.type, "SUSPICIOUS_CANCEL_ALERT");
  assert.equal(vAlert.recipientAuthUid, "vendor_1");
  assert.match(vAlert.body, /120\.00/);

  const rAlert = buildRiderAlertNotification(order, "ord_123456", null, "COOLDOWN_ACTIVE");
  assert.equal(rAlert.type, "SUSPICIOUS_CANCEL_ALERT");
  assert.equal(rAlert.recipientAuthUid, "rider_1");
  assert.match(rAlert.body, /COOLDOWN_ACTIVE/);
});
