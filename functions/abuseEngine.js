"use strict";

const WINDOW_24H_MS = 24 * 60 * 60 * 1000;
const WINDOW_15M_MS = 15 * 60 * 1000;
const BLOCK_DURATION_24H_MS = 24 * 60 * 60 * 1000;
const MAX_CANCELS_24H = 3;
const MAX_RAPID_PLACE_AND_CANCEL_15M = 2;

const DEFAULT_POLICY = Object.freeze({
  enabled: true,
  freeBeforeVendorAccept: true,
  afterAcceptPercent: 10,
  afterPreparingPercent: 50,
  afterReadyOrPickedUpPercent: 100,
  flatMinimumFee: 20,
  maxPenaltyCap: 250,
  notifyVendorOnSuspiciousCancel: true,
  notifyRiderOnSuspiciousCancel: true,
});

function round2(value) {
  return Math.round(Number(value || 0) * 100) / 100;
}

function clamp(value, min, max) {
  const n = Number(value);
  if (!Number.isFinite(n)) return min;
  return Math.min(Math.max(n, min), max);
}

function toMillis(ts) {
  if (ts == null) return null;
  if (typeof ts === "number" && Number.isFinite(ts)) return ts;
  if (ts instanceof Date) return ts.getTime();
  if (typeof ts.toMillis === "function") return ts.toMillis();
  if (typeof ts.toDate === "function") return ts.toDate().getTime();
  if (typeof ts._seconds === "number") {
    return ts._seconds * 1000 + Math.floor((ts._nanoseconds || 0) / 1e6);
  }
  return null;
}

function normalizePolicy(raw) {
  const src = raw && typeof raw === "object" ? raw : {};
  return {
    enabled: typeof src.enabled === "boolean" ? src.enabled : DEFAULT_POLICY.enabled,
    freeBeforeVendorAccept:
      typeof src.freeBeforeVendorAccept === "boolean"
        ? src.freeBeforeVendorAccept
        : DEFAULT_POLICY.freeBeforeVendorAccept,
    afterAcceptPercent: clamp(
      src.afterAcceptPercent ?? DEFAULT_POLICY.afterAcceptPercent,
      0,
      100
    ),
    afterPreparingPercent: clamp(
      src.afterPreparingPercent ?? DEFAULT_POLICY.afterPreparingPercent,
      0,
      100
    ),
    afterReadyOrPickedUpPercent: clamp(
      src.afterReadyOrPickedUpPercent ?? DEFAULT_POLICY.afterReadyOrPickedUpPercent,
      0,
      100
    ),
    flatMinimumFee: clamp(src.flatMinimumFee ?? DEFAULT_POLICY.flatMinimumFee, 0, 500),
    maxPenaltyCap: clamp(src.maxPenaltyCap ?? DEFAULT_POLICY.maxPenaltyCap, 0, 5000),
    notifyVendorOnSuspiciousCancel:
      typeof src.notifyVendorOnSuspiciousCancel === "boolean"
        ? src.notifyVendorOnSuspiciousCancel
        : DEFAULT_POLICY.notifyVendorOnSuspiciousCancel,
    notifyRiderOnSuspiciousCancel:
      typeof src.notifyRiderOnSuspiciousCancel === "boolean"
        ? src.notifyRiderOnSuspiciousCancel
        : DEFAULT_POLICY.notifyRiderOnSuspiciousCancel,
  };
}

function normalizeOrderStatusAtCancel(rawStatus) {
  const upper = String(rawStatus || "").trim().toUpperCase();
  if (["PLACED", "PAYMENT_PENDING", "PENDING"].includes(upper)) return "pending";
  if (upper === "ACCEPTED") return "accepted";
  if (upper === "PREPARING") return "preparing";
  if (["READY_FOR_PICKUP", "DRIVER_ASSIGNED", "REACHED_SHOP", "PICKED_UP"].includes(upper)) {
    return "ready_for_pickup";
  }
  if (upper === "OUT_FOR_DELIVERY") return "out_for_delivery";
  return upper ? upper.toLowerCase() : "pending";
}

function stageDisplayName(stageCode) {
  switch (stageCode) {
    case "pending":
      return "Before Vendor Acceptance";
    case "accepted":
      return "After Vendor Accepted";
    case "preparing":
      return "Cooking / Preparing Started";
    case "ready_for_pickup":
      return "Ready / Rider Assigned";
    case "out_for_delivery":
      return "Out for Delivery";
    default:
      return String(stageCode || "pending").replace(/_/g, " ");
  }
}

function calculateCancellationFee(rawStatus, orderSubtotal, orderTotal, rawPolicy) {
  const policy = normalizePolicy(rawPolicy);
  const stageCode = normalizeOrderStatusAtCancel(rawStatus);
  const subtotal = Math.max(0, Number(orderSubtotal || 0));
  const total = Math.max(0, Number(orderTotal || 0));
  const baseAmount = subtotal > 0 ? subtotal : total;
  const maxChargeable = Math.max(total, baseAmount, 0);

  if (!policy.enabled || maxChargeable <= 0) {
    return {
      stageCode,
      stageLabel: stageDisplayName(stageCode),
      feePercent: 0,
      feeAmount: 0,
      isFree: true,
      explanation: "No cancellation fee applies.",
    };
  }

  let pct = 0;
  let stageLabel = stageDisplayName(stageCode);
  let explanation = "Free cancellation before the store accepts your order.";

  if (stageCode === "pending") {
    if (!policy.freeBeforeVendorAccept) {
      pct = policy.afterAcceptPercent;
      stageLabel = "Order Placed";
      explanation = "A cancellation fee applies to prevent order spam.";
    }
  } else if (stageCode === "accepted") {
    pct = policy.afterAcceptPercent;
    explanation = "The store has already accepted your order; a partial cancellation fee applies.";
  } else if (stageCode === "preparing") {
    pct = policy.afterPreparingPercent;
    explanation = "Food preparation has started; a stage penalty covers kitchen costs.";
  } else {
    pct = policy.afterReadyOrPickedUpPercent;
    explanation = "Order is packed or out with a rider; full stage cancellation penalty applies.";
  }

  if (pct <= 0) {
    return {
      stageCode,
      stageLabel,
      feePercent: 0,
      feeAmount: 0,
      isFree: true,
      explanation,
    };
  }

  const rawPercentFee = baseAmount * (pct / 100);
  const withMin = Math.max(rawPercentFee, policy.flatMinimumFee);
  const capped = policy.maxPenaltyCap > 0 ? Math.min(withMin, policy.maxPenaltyCap) : withMin;
  const feeAmount = round2(Math.max(0, Math.min(capped, maxChargeable)));

  return {
    stageCode,
    stageLabel,
    feePercent: round2(pct),
    feeAmount,
    isFree: feeAmount <= 0,
    explanation,
  };
}

function evaluateAbuse(logs, serverNowMillis, existingAccount = {}) {
  const cutoff24h = serverNowMillis - WINDOW_24H_MS;
  const cutoff15m = serverNowMillis - WINDOW_15M_MS;
  const futureSkewMs = 60 * 1000;

  const validLogs = Array.isArray(logs) ? logs : [];
  const logsWithin24h = validLogs.filter((log) => {
    const tsMs = toMillis(log.timestamp) ?? serverNowMillis;
    return tsMs >= cutoff24h && tsMs <= serverNowMillis + futureSkewMs;
  });

  const rapidLogsWithin15m = validLogs.filter((log) => {
    const cancelMs = toMillis(log.timestamp) ?? serverNowMillis;
    if (cancelMs < cutoff15m || cancelMs > serverNowMillis + futureSkewMs) {
      return false;
    }
    const createdMs = toMillis(log.orderCreatedAt);
    if (createdMs == null) return true;
    const delta = Math.max(0, cancelMs - createdMs);
    return createdMs >= cutoff15m - WINDOW_15M_MS && delta <= WINDOW_15M_MS;
  });

  const cancellationCount24h = logsWithin24h.length;
  const rapidPlaceAndCancelCount15m = rapidLogsWithin15m.length;
  const triggeredBy24hThreshold = cancellationCount24h >= MAX_CANCELS_24H;
  const triggeredBy15mRapidThreshold =
    rapidPlaceAndCancelCount15m >= MAX_RAPID_PLACE_AND_CANCEL_15M;
  const abuseTriggered = triggeredBy24hThreshold || triggeredBy15mRapidThreshold;

  const existingBlockedUntilMs = toMillis(existingAccount.blockedUntil);
  const newBlockedUntilMillis = abuseTriggered
    ? Math.max(existingBlockedUntilMs || 0, serverNowMillis + BLOCK_DURATION_24H_MS)
    : existingBlockedUntilMs && existingBlockedUntilMs > serverNowMillis
      ? existingBlockedUntilMs
      : null;

  const newCodDisabled = Boolean(existingAccount.codDisabled) || abuseTriggered;
  const newIsFlagged = Boolean(existingAccount.isFlagged) || abuseTriggered;

  return {
    cancellationCount24h,
    rapidPlaceAndCancelCount15m,
    triggeredBy24hThreshold,
    triggeredBy15mRapidThreshold,
    abuseTriggered,
    newBlockedUntilMillis,
    newCodDisabled,
    newIsFlagged,
  };
}

function isSuspiciousCancellation(decision, stageCode) {
  if (!decision) return false;
  if (decision.abuseTriggered) return true;
  if (decision.cancellationCount24h >= 2) return true;
  if (
    decision.rapidPlaceAndCancelCount15m >= 1 &&
    ["accepted", "preparing", "ready_for_pickup", "out_for_delivery"].includes(stageCode)
  ) {
    return true;
  }
  return false;
}

function validateOrderAgainstAbuse(order, account, serverNowMillis) {
  if (!account) {
    return { allowed: false, reasonCode: "ACCOUNT_MISSING", message: "Customer account not found." };
  }
  if (account.blocked === true) {
    return {
      allowed: false,
      reasonCode: "PERMANENTLY_SUSPENDED",
      message: "Account is permanently suspended by Admin.",
    };
  }
  const blockedUntilMs = toMillis(account.blockedUntil);
  if (blockedUntilMs != null && blockedUntilMs > serverNowMillis) {
    return {
      allowed: false,
      reasonCode: "COOLDOWN_ACTIVE",
      message: "Account is currently in a 24-hour cancellation cooldown.",
    };
  }
  const method = String(order?.paymentMethod || "").trim().toUpperCase();
  if (method === "COD" && account.codDisabled === true) {
    return {
      allowed: false,
      reasonCode: "COD_DISABLED",
      message: "Cash on Delivery is disabled for this account.",
    };
  }
  const pendingFee = Math.max(0, Number(account.pendingCancellationFee || 0));
  const includedFee = Math.max(0, Number(order?.previousCancellationFeeDue || 0));
  if (pendingFee > 0 && includedFee + 0.01 < pendingFee) {
    return {
      allowed: false,
      reasonCode: "UNPAID_CANCELLATION_FEE",
      message: `Order missing required pending cancellation fee of ₹${pendingFee.toFixed(2)}.`,
    };
  }
  return { allowed: true, reasonCode: "OK", message: "" };
}

function buildVendorAlertNotification(order, orderId, feeEstimate, decision, autoBlockedReason = null) {
  const shortId = String(orderId || "").slice(-6);
  const customerName = order?.customerName || "Customer";
  if (autoBlockedReason) {
    return {
      recipientAuthUid: order.vendorOwnerAuthUid,
      orderId,
      title: `Suspicious Order Auto-Blocked • Do Not Prep (#${shortId})`,
      body: `Order #${shortId} from ${customerName} was automatically blocked by server abuse protection (${autoBlockedReason}). Do not prepare this order.`,
      type: "SUSPICIOUS_CANCEL_ALERT",
      read: false,
    };
  }
  const feeNote =
    feeEstimate && feeEstimate.feeAmount > 0
      ? ` Penalty ₹${feeEstimate.feeAmount.toFixed(2)} applied.`
      : "";
  const blockNote = decision?.abuseTriggered
    ? " Customer auto-blocked for 24h & COD disabled."
    : "";
  return {
    recipientAuthUid: order.vendorOwnerAuthUid,
    orderId,
    title: `Suspicious Cancel Alert • Stop Prep (#${shortId})`,
    body: `${customerName} cancelled at stage '${feeEstimate?.stageLabel || "In Progress"}' (${decision?.cancellationCount24h || 1} cancels in 24h). Stop preparation immediately.${feeNote}${blockNote}`,
    type: "SUSPICIOUS_CANCEL_ALERT",
    read: false,
  };
}

function buildRiderAlertNotification(order, orderId, decision, autoBlockedReason = null) {
  const riderUid = order?.partnerAuthUid || order?.offeredPartnerAuthUid || "";
  const shortId = String(orderId || "").slice(-6);
  const vendorName = order?.vendorName || "Store";
  const customerName = order?.customerName || "Customer";
  if (autoBlockedReason) {
    return {
      recipientAuthUid: riderUid,
      orderId,
      title: `Suspicious Order Auto-Blocked • Trip Cancelled (#${shortId})`,
      body: `Order #${shortId} at ${vendorName} was auto-blocked by abuse protection (${autoBlockedReason}). Do not proceed to pickup.`,
      type: "SUSPICIOUS_CANCEL_ALERT",
      read: false,
    };
  }
  const blockNote = decision?.abuseTriggered
    ? " Customer auto-blocked for 24h & COD disabled."
    : "";
  return {
    recipientAuthUid: riderUid,
    orderId,
    title: `Suspicious Cancel Alert • Trip Stopped (#${shortId})`,
    body: `Order #${shortId} from ${vendorName} was flagged & cancelled by ${customerName} (${decision?.cancellationCount24h || 1} cancels in 24h). Do not proceed to pickup/drop.${blockNote}`,
    type: "SUSPICIOUS_CANCEL_ALERT",
    read: false,
  };
}

module.exports = {
  WINDOW_24H_MS,
  WINDOW_15M_MS,
  BLOCK_DURATION_24H_MS,
  MAX_CANCELS_24H,
  MAX_RAPID_PLACE_AND_CANCEL_15M,
  DEFAULT_POLICY,
  round2,
  toMillis,
  normalizePolicy,
  normalizeOrderStatusAtCancel,
  stageDisplayName,
  calculateCancellationFee,
  evaluateAbuse,
  isSuspiciousCancellation,
  validateOrderAgainstAbuse,
  buildVendorAlertNotification,
  buildRiderAlertNotification,
};
