"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue, Timestamp } = require("firebase-admin/firestore");
const { onDocumentUpdated, onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { logger } = require("firebase-functions");
const {
  WINDOW_24H_MS,
  round2,
  toMillis,
  normalizePolicy,
  calculateCancellationFee,
  evaluateAbuse,
  isSuspiciousCancellation,
  validateOrderAgainstAbuse,
  buildVendorAlertNotification,
  buildRiderAlertNotification,
} = require("./abuseEngine");

const DATABASE_ID = "ai-studio-android-emokartn-f835b03c-8a82-406f-8acd-2c3d053c1083";
const ADMIN_EMAILS = (process.env.ADMIN_EMAILS || "emokart27@gmail.com,debibratam@gmail.com")
  .split(",")
  .map((e) => e.trim().toLowerCase())
  .filter(Boolean);

const app = initializeApp();
const db = getFirestore(app, DATABASE_ID);

async function loadCancellationPolicy() {
  const snap = await db.collection("app_settings").doc("cancellation_policy").get();
  return normalizePolicy(snap.exists ? snap.data() : null);
}

/**
 * Trigger 1: Authoritative backend enforcement whenever an order transitions to CANCELLED.
 * - Computes stage-based cancellation fee server-side from before.status (tamper-proof).
 * - Idempotently creates a server-timestamped cancellationLog if not already recorded.
 * - Evaluates 3-in-24h & 2-in-15m rapid place-and-cancel rules on authoritative server time.
 * - Atomically updates blockedUntil, codDisabled, isFlagged, and pendingCancellationFee.
 * - Dispatches automatic Vendor & Rider SUSPICIOUS_CANCEL_ALERT notifications.
 */
exports.onOrderCancelledEnforceAbuse = onDocumentUpdated(
  {
    document: "orders/{orderId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    const orderId = event.params.orderId;

    if (!before || !after) return;
    if (before.status === "CANCELLED" || after.status !== "CANCELLED") return;
    if (after.paymentStatus === "AUTO_BLOCKED") return; // Already handled by creation guard

    const accountId = String(after.customerAccountId || "").trim();
    if (!accountId) return;

    const policy = await loadCancellationPolicy();
    const feeEstimate = calculateCancellationFee(
      before.status,
      after.subtotal,
      after.totalAmount,
      policy
    );

    const serverNow = Timestamp.now();
    const serverNowMs = serverNow.toMillis();
    const accountRef = db.collection("accounts").doc(accountId);
    const logsCol = accountRef.collection("cancellationLogs");

    // Idempotency check: reuse client-written log if already created for this orderId
    const existingForOrder = await logsCol.where("orderId", "==", orderId).limit(1).get();
    let alreadyLoggedByClient = !existingForOrder.empty;

    if (!alreadyLoggedByClient) {
      await logsCol.doc(`cf_clg_${orderId}`).set({
        accountId,
        userAuthUid: after.customerAuthUid || "",
        orderId,
        vendorName: String(after.vendorName || "").slice(0, 120),
        orderTotal: Math.max(0, Number(after.totalAmount || 0)),
        orderStatusAtCancel: feeEstimate.stageCode,
        reason: "Cancelled by customer (server enforced)",
        cancellationFeeAmount: feeEstimate.feeAmount,
        suspiciousAlertSent: false,
        orderCreatedAt: before.createdAt || serverNow,
        timestamp: FieldValue.serverTimestamp(),
      });
    }

    // Reconcile authoritative stage fee on order doc if client omitted or under-reported it
    const reportedFee = Number(after.cancellationFeeAmount || 0);
    if (Math.abs(reportedFee - feeEstimate.feeAmount) > 0.01) {
      await event.data.after.ref.update({
        cancellationFeeAmount: feeEstimate.feeAmount,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    // Fetch authoritative account + last 25 server logs
    const [accountSnap, recentLogsSnap] = await Promise.all([
      accountRef.get(),
      logsCol.orderBy("timestamp", "desc").limit(25).get(),
    ]);
    if (!accountSnap.exists) return;

    const account = accountSnap.data();
    const logs = recentLogsSnap.docs.map((d) => d.data());
    const decision = evaluateAbuse(logs, serverNowMs, account);

    // Compute tamper-proof pending fee reconciliation (only add delta if client under-charged)
    const feeDelta = alreadyLoggedByClient
      ? Math.max(0, round2(feeEstimate.feeAmount - reportedFee))
      : feeEstimate.feeAmount;
    const nextPendingFee = round2(Math.max(0, Number(account.pendingCancellationFee || 0)) + feeDelta);

    const lastCancelMs = toMillis(account.lastCancellationAt);
    const withinPrev24h = lastCancelMs != null && serverNowMs - lastCancelMs < WINDOW_24H_MS;
    const effectiveCount24h = withinPrev24h
      ? Math.max(Number(account.cancellationCount24h || 0), decision.cancellationCount24h, 1)
      : Math.max(decision.cancellationCount24h, 1);

    const accountUpdates = {
      cancellationCount24h: effectiveCount24h,
      lastCancellationAt: FieldValue.serverTimestamp(),
      codDisabled: decision.newCodDisabled,
      isFlagged: decision.newIsFlagged,
      pendingCancellationFee: nextPendingFee,
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (decision.abuseTriggered && decision.newBlockedUntilMillis != null) {
      accountUpdates.blockedUntil = Timestamp.fromMillis(decision.newBlockedUntilMillis);
    }

    await accountRef.update(accountUpdates);

    const finalDecision = { ...decision, cancellationCount24h: effectiveCount24h };
    const suspicious = isSuspiciousCancellation(finalDecision, feeEstimate.stageCode);

    // Dispatch idempotent Vendor & Rider alerts if suspicious and not already sent
    if (suspicious) {
      const batch = db.batch();
      let writes = 0;

      if (
        policy.notifyVendorOnSuspiciousCancel &&
        after.vendorOwnerAuthUid &&
        after.vendorOwnerAuthUid !== after.customerAuthUid
      ) {
        const vendorNotifRef = db.collection("notifications").doc(`cf_alert_vendor_${orderId}`);
        const existingVendorNotif = await vendorNotifRef.get();
        if (!existingVendorNotif.exists) {
          batch.set(vendorNotifRef, {
            ...buildVendorAlertNotification(after, orderId, feeEstimate, finalDecision),
            createdAt: FieldValue.serverTimestamp(),
          });
          writes += 1;
        }
      }

      const riderUid = after.partnerAuthUid || after.offeredPartnerAuthUid || "";
      if (policy.notifyRiderOnSuspiciousCancel && riderUid && riderUid !== after.customerAuthUid) {
        const riderNotifRef = db.collection("notifications").doc(`cf_alert_rider_${orderId}`);
        const existingRiderNotif = await riderNotifRef.get();
        if (!existingRiderNotif.exists) {
          batch.set(riderNotifRef, {
            ...buildRiderAlertNotification(after, orderId, finalDecision),
            createdAt: FieldValue.serverTimestamp(),
          });
          writes += 1;
        }
      }

      if (writes > 0) {
        await batch.commit();
      }
    }

    logger.info("onOrderCancelledEnforceAbuse completed", {
      orderId,
      accountId,
      stage: feeEstimate.stageCode,
      feeAmount: feeEstimate.feeAmount,
      count24h: effectiveCount24h,
      abuseTriggered: decision.abuseTriggered,
      suspicious,
    });
  }
);

/**
 * Trigger 2: Defense-in-depth guard on order creation.
 * Automatically blocks/cancels any order that slipped past client checks (e.g., stale cache,
 * active cooldown, permanent suspension, COD while codDisabled, or omitted pendingCancellationFee)
 * and alerts Vendor + Rider immediately so zero kitchen/travel effort is wasted.
 */
exports.onOrderCreatedGuardAbuse = onDocumentCreated(
  {
    document: "orders/{orderId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const snap = event.data;
    const order = snap?.data();
    const orderId = event.params.orderId;
    if (!order || order.status === "CANCELLED") return;

    const accountId = String(order.customerAccountId || "").trim();
    if (!accountId) return;

    const [accountSnap, policy] = await Promise.all([
      db.collection("accounts").doc(accountId).get(),
      loadCancellationPolicy(),
    ]);
    const account = accountSnap.exists ? accountSnap.data() : null;
    const check = validateOrderAgainstAbuse(order, account, Date.now());
    if (check.allowed) return;

    // Auto-cancel suspicious order on backend
    await snap.ref.update({
      status: "CANCELLED",
      paymentStatus: "AUTO_BLOCKED",
      updatedAt: FieldValue.serverTimestamp(),
    });

    const batch = db.batch();
    if (order.customerAuthUid) {
      batch.set(db.collection("notifications").doc(`cf_autoblock_cust_${orderId}`), {
        recipientAuthUid: order.customerAuthUid,
        orderId,
        title: "Order Auto-Blocked by Abuse Protection",
        body: `Order #${orderId.slice(-6)} could not be processed: ${check.message}`,
        type: "CANCELLED",
        read: false,
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    if (
      policy.notifyVendorOnSuspiciousCancel &&
      order.vendorOwnerAuthUid &&
      order.vendorOwnerAuthUid !== order.customerAuthUid
    ) {
      batch.set(db.collection("notifications").doc(`cf_autoblock_vendor_${orderId}`), {
        ...buildVendorAlertNotification(order, orderId, null, null, check.reasonCode),
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    const riderUid = order.partnerAuthUid || order.offeredPartnerAuthUid || "";
    if (policy.notifyRiderOnSuspiciousCancel && riderUid && riderUid !== order.customerAuthUid) {
      batch.set(db.collection("notifications").doc(`cf_autoblock_rider_${orderId}`), {
        ...buildRiderAlertNotification(order, orderId, null, check.reasonCode),
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    await batch.commit();
    logger.warn("onOrderCreatedGuardAbuse auto-blocked order", {
      orderId,
      accountId,
      reasonCode: check.reasonCode,
    });
  }
);

/**
 * Callable 3: Admin-verified abuse moderation endpoint.
 * Actions: RESET_UNBLOCK | REENABLE_COD | WAIVE_FEE | PERMANENT_SUSPEND
 */
exports.adminManageFlaggedUser = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Authentication required.");
    }

    const email = String(request.auth.token?.email || "").toLowerCase();
    const isVerifiedAdminEmail =
      request.auth.token?.email_verified === true && ADMIN_EMAILS.includes(email);

    let isAdmin = isVerifiedAdminEmail;
    if (!isAdmin) {
      const adminMarkerSnap = await db.collection("admins").doc(request.auth.uid).get();
      isAdmin = adminMarkerSnap.exists;
    }

    if (!isAdmin) {
      throw new HttpsError("permission-denied", "Admin privileges required.");
    }

    const accountId = String(request.data?.accountId || "").trim();
    const action = String(request.data?.action || "").trim().toUpperCase();
    if (!accountId || !["RESET_UNBLOCK", "REENABLE_COD", "WAIVE_FEE", "PERMANENT_SUSPEND"].includes(action)) {
      throw new HttpsError("invalid-argument", "Provide valid accountId and action.");
    }

    const accountRef = db.collection("accounts").doc(accountId);
    const snap = await accountRef.get();
    if (!snap.exists) {
      throw new HttpsError("not-found", "Target account not found.");
    }
    const target = snap.data();

    let updates = { updatedAt: FieldValue.serverTimestamp() };
    let auditType = "ABUSE_ADMIN_ACTION";
    let summary = "";

    if (action === "RESET_UNBLOCK") {
      updates = {
        ...updates,
        cancellationCount24h: 0,
        blockedUntil: null,
        isFlagged: false,
        blocked: false,
        pendingCancellationFee: 0,
      };
      auditType = "ABUSE_RESET_UNBLOCK";
      summary = `Reset warnings, waived pending fees & unblocked ${target.fullName || accountId}`;
    } else if (action === "REENABLE_COD") {
      updates = { ...updates, codDisabled: false };
      auditType = "ABUSE_REENABLE_COD";
      summary = `Re-enabled COD for ${target.fullName || accountId}`;
    } else if (action === "WAIVE_FEE") {
      updates = { ...updates, pendingCancellationFee: 0 };
      auditType = "ABUSE_WAIVE_CANCELLATION_FEE";
      summary = `Waived pending cancellation fee for ${target.fullName || accountId}`;
    } else if (action === "PERMANENT_SUSPEND") {
      updates = { ...updates, blocked: true, isFlagged: true, codDisabled: true };
      auditType = "ABUSE_PERMANENT_SUSPEND";
      summary = `Permanently suspended ${target.fullName || accountId}`;
    }

    await accountRef.update(updates);
    await db.collection("admin_audit_logs").add({
      actorAuthUid: request.auth.uid,
      actorName: request.auth.token?.name || "Platform Admin",
      actionType: auditType,
      targetVendorId: "",
      targetVendorName: "",
      targetEntityId: accountId,
      summary,
      details: `Cloud Function adminManageFlaggedUser(${action})`,
      createdAt: FieldValue.serverTimestamp(),
    });

    return { ok: true, accountId, action, summary };
  }
);
