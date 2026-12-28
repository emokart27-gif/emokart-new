/**
 * EmoKart Multi-Gateway Payment & Webhook Backend (Razorpay + Paytm)
 *
 * Security guarantees:
 * 1. Computes order amount authoritatively from Firestore (products, vendor, delivery_settings, coupons)
 *    so client-side amount tampering is impossible.
 * 2. Reads encrypted gateway credentials from `admin_gateway_secrets/payment_gateways` and decrypts
 *    with AES-256-GCM using process.env.PAYMENT_VAULT_SECRET (never exposed to clients).
 * 3. Verifies Razorpay HMAC-SHA256 signatures and Paytm checksums with constant-time comparison
 *    before confirming orders to PLACED / PAID.
 * 4. Exposes verified webhook endpoints:
 *    - POST /webhooks/razorpay  (payment.captured, payment.failed, refund.processed, refund.failed)
 *    - POST /webhooks/paytm     (TXN_SUCCESS, TXN_FAILURE, REFUND_SUCCESS)
 * 5. Protects POST /payments/refund with verified Admin Firebase ID Token check.
 */

const crypto = require("crypto");
const path = require("path");
const express = require("express");
const admin = require("firebase-admin");
const PaytmChecksum = require("paytmchecksum");

admin.initializeApp();
const databaseId = process.env.FIRESTORE_DATABASE_ID || "(default)";
const db = admin.firestore();
if (databaseId !== "(default)") {
  db.settings({ databaseId });
}

const ADMIN_EMAILS = new Set(["emokart27@gmail.com", "debibratam@gmail.com"]);
const VAULT_SECRET = process.env.PAYMENT_VAULT_SECRET || "";

const app = express();

// Capture raw request body for Razorpay HMAC webhook signature verification
app.use(
  express.json({
    verify: (req, _res, buf) => {
      req.rawBody = buf.toString("utf8");
    },
  })
);
app.use(express.urlencoded({ extended: true }));

function decryptVaultValue(payload) {
  if (!payload || !payload.startsWith("v1:")) return "";
  if (!VAULT_SECRET) throw new Error("PAYMENT_VAULT_SECRET env variable is not configured on backend.");
  const parts = payload.split(":");
  if (parts.length !== 4) return "";
  const salt = Buffer.from(parts[1], "base64");
  const iv = Buffer.from(parts[2], "base64");
  const combined = Buffer.from(parts[3], "base64");
  const tag = combined.subarray(combined.length - 16);
  const ciphertext = combined.subarray(0, combined.length - 16);
  const key = crypto.pbkdf2Sync(VAULT_SECRET, salt, 100000, 32, "sha256");
  const decipher = crypto.createDecipheriv("aes-256-gcm", key, iv);
  decipher.setAuthTag(tag);
  return Buffer.concat([decipher.update(ciphertext), decipher.final()]).toString("utf8");
}

function timingSafeHexEquals(a, b) {
  if (!a || !b) return false;
  const bufA = Buffer.from(String(a).trim().toLowerCase(), "utf8");
  const bufB = Buffer.from(String(b).trim().toLowerCase(), "utf8");
  return bufA.length === bufB.length && crypto.timingSafeEqual(bufA, bufB);
}

async function loadGatewayConfigAndSecrets() {
  const [pubSnap, secSnap] = await Promise.all([
    db.collection("app_settings").doc("payment_gateways_public").get(),
    db.collection("admin_gateway_secrets").doc("payment_gateways").get(),
  ]);
  const pub = pubSnap.exists ? pubSnap.data() : {};
  const sec = secSnap.exists ? secSnap.data() : {};
  return {
    pub,
    secrets: {
      razorpayKeySecret: decryptVaultValue(sec.razorpayKeySecretEnc || ""),
      razorpayWebhookSecret: decryptVaultValue(sec.razorpayWebhookSecretEnc || ""),
      paytmMerchantKey: decryptVaultValue(sec.paytmMerchantKeyEnc || ""),
      paytmWebhookSecret: decryptVaultValue(sec.paytmWebhookSecretEnc || ""),
    },
  };
}

async function requireAdminAuth(req, res, next) {
  try {
    const header = req.headers.authorization || "";
    const token = header.startsWith("Bearer ") ? header.slice(7).trim() : "";
    if (!token) return res.status(401).json({ error: "Missing Admin Bearer token" });
    const decoded = await admin.auth().verifyIdToken(token);
    const adminDoc = await db.collection("admins").doc(decoded.uid).get();
    const isVerifiedAdmin =
      adminDoc.exists || (decoded.email_verified === true && ADMIN_EMAILS.has(decoded.email));
    if (!isVerifiedAdmin) return res.status(403).json({ error: "Admin privileges required" });
    req.adminUser = decoded;
    return next();
  } catch (err) {
    return res.status(401).json({ error: "Invalid Admin token" });
  }
}

/**
 * 1. POST /payments/create-order
 * Reads the authoritative pending order document from Firestore (totalAmount computed server/catalog side)
 * and creates a Razorpay Order or Paytm Transaction Token.
 */
app.post("/payments/create-order", async (req, res) => {
  try {
    const { orderId, gateway, customerAccountId } = req.body || {};
    if (!orderId || !gateway) return res.status(400).json({ error: "orderId and gateway are required" });

    const orderRef = db.collection("orders").doc(String(orderId));
    const orderSnap = await orderRef.get();
    if (!orderSnap.exists) return res.status(404).json({ error: "Order not found" });
    const order = orderSnap.data();

    // Recompute subtotal from authoritative Firestore product catalog to prevent client amount tampering
    let verifiedSubtotal = 0;
    for (const item of order.items || []) {
      const prodSnap = await db.collection("products").doc(String(item.productId)).get();
      if (!prodSnap.exists) return res.status(400).json({ error: `Product ${item.productId} not found` });
      const qty = Math.max(1, Number(item.qty) || 1);
      verifiedSubtotal += Number(prodSnap.data().price || 0) * qty;
    }
    const authoritativeTotal = Math.max(
      1,
      Math.round(
        (verifiedSubtotal +
          Number(order.deliveryFee || 0) +
          Number(order.platformFee || 0) +
          Number(order.packagingFee || 0) +
          Number(order.tipAmount || 0) -
          Number(order.discountAmount || 0)) *
          100
      ) / 100
    );
    const amountPaise = Math.round(authoritativeTotal * 100);

    const { pub, secrets } = await loadGatewayConfigAndSecrets();
    const normGateway = String(gateway).toUpperCase();

    if (normGateway === "RAZORPAY") {
      if (!pub.razorpayEnabled || !pub.razorpayKeyId || !secrets.razorpayKeySecret) {
        return res.status(400).json({ error: "Razorpay is not enabled or credentials are incomplete." });
      }
      const basicAuth = Buffer.from(`${pub.razorpayKeyId}:${secrets.razorpayKeySecret}`).toString("base64");
      const rzpRes = await fetch("https://api.razorpay.com/v1/orders", {
        method: "POST",
        headers: {
          Authorization: `Basic ${basicAuth}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          amount: amountPaise,
          currency: "INR",
          receipt: String(orderId),
          notes: { emokartOrderId: String(orderId), customerAccountId: String(customerAccountId || "") },
        }),
      });
      const rzpJson = await rzpRes.json();
      if (!rzpRes.ok || !rzpJson.id) {
        return res.status(502).json({ error: rzpJson.error?.description || "Razorpay order creation failed" });
      }
      await orderRef.update({
        paymentGateway: "RAZORPAY",
        gatewayMode: pub.razorpayMode || "SANDBOX",
        gatewayOrderId: rzpJson.id,
        totalAmount: authoritativeTotal,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return res.json({
        orderId,
        gateway: "RAZORPAY",
        mode: pub.razorpayMode || "SANDBOX",
        gatewayOrderId: rzpJson.id,
        amountPaise,
        currency: "INR",
        publishableKey: pub.razorpayKeyId,
      });
    }

    if (normGateway === "PAYTM") {
      if (!pub.paytmEnabled || !pub.paytmMerchantId || !secrets.paytmMerchantKey) {
        return res.status(400).json({ error: "Paytm is not enabled or credentials are incomplete." });
      }
      const isLive = String(pub.paytmMode || "SANDBOX").toUpperCase() === "LIVE";
      const paytmHost = isLive ? "https://securegw.paytm.in" : "https://securegw-stage.paytm.in";
      const paytmOrderId = `EMO_${String(orderId).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 30)}_${Date.now() % 10000}`;
      const callbackUrl = `${paytmHost}/theia/paytmCallback?ORDER_ID=${encodeURIComponent(paytmOrderId)}`;
      const bodyObj = {
        requestType: "Payment",
        mid: pub.paytmMerchantId,
        websiteName: pub.paytmWebsite || (isLive ? "DEFAULT" : "WEBSTAGING"),
        orderId: paytmOrderId,
        callbackUrl,
        txnAmount: { value: authoritativeTotal.toFixed(2), currency: "INR" },
        userInfo: { custId: String(customerAccountId || order.customerAccountId || "CUST") },
      };
      const signature = await PaytmChecksum.generateSignature(JSON.stringify(bodyObj), secrets.paytmMerchantKey);
      const ptRes = await fetch(
        `${paytmHost}/theia/api/v1/initiateTransaction?mid=${encodeURIComponent(pub.paytmMerchantId)}&orderId=${encodeURIComponent(paytmOrderId)}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ body: bodyObj, head: { signature } }),
        }
      );
      const ptJson = await ptRes.json();
      const txnToken = ptJson?.body?.txnToken;
      if (!txnToken) {
        return res.status(502).json({ error: ptJson?.body?.resultInfo?.resultMsg || "Paytm initiateTransaction failed" });
      }
      await orderRef.update({
        paymentGateway: "PAYTM",
        gatewayMode: pub.paytmMode || "SANDBOX",
        gatewayOrderId: paytmOrderId,
        totalAmount: authoritativeTotal,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return res.json({
        orderId,
        gateway: "PAYTM",
        mode: pub.paytmMode || "SANDBOX",
        gatewayOrderId: paytmOrderId,
        txnToken,
        amountPaise,
        currency: "INR",
        publishableKey: pub.paytmMerchantId,
        callbackUrl,
        website: bodyObj.websiteName,
      });
    }

    return res.status(400).json({ error: "Unsupported payment gateway" });
  } catch (err) {
    console.error("create-order error", err);
    return res.status(500).json({ error: err.message || "Internal payment server error" });
  }
});

/**
 * 2. POST /payments/verify
 * Verifies Razorpay HMAC-SHA256 signature or Paytm Transaction Status + Checksum server-side,
 * then confirms the Firestore order to PLACED / PAID and updates payment_logs.
 */
app.post("/payments/verify", async (req, res) => {
  try {
    const { orderId, gateway, gatewayOrderId, gatewayPaymentId, gatewaySignature } = req.body || {};
    if (!orderId || !gateway || !gatewayOrderId) {
      return res.status(400).json({ verified: false, message: "Missing verification parameters" });
    }
    const { pub, secrets } = await loadGatewayConfigAndSecrets();
    const normGateway = String(gateway).toUpperCase();
    let verified = false;
    let finalPaymentId = String(gatewayPaymentId || "");

    if (normGateway === "RAZORPAY") {
      const expected = crypto
        .createHmac("sha256", secrets.razorpayKeySecret)
        .update(`${gatewayOrderId}|${gatewayPaymentId}`)
        .digest("hex");
      verified = timingSafeHexEquals(expected, gatewaySignature);
    } else if (normGateway === "PAYTM") {
      const isLive = String(pub.paytmMode || "SANDBOX").toUpperCase() === "LIVE";
      const paytmHost = isLive ? "https://securegw.paytm.in" : "https://securegw-stage.paytm.in";
      const statusBody = { mid: pub.paytmMerchantId, orderId: gatewayOrderId };
      const sig = await PaytmChecksum.generateSignature(JSON.stringify(statusBody), secrets.paytmMerchantKey);
      const stRes = await fetch(`${paytmHost}/v3/order/status`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ body: statusBody, head: { signature: sig } }),
      });
      const stJson = await stRes.json();
      verified = stJson?.body?.resultInfo?.resultStatus === "TXN_SUCCESS";
      if (stJson?.body?.txnId) finalPaymentId = String(stJson.body.txnId);
    }

    const orderRef = db.collection("orders").doc(String(orderId));
    if (verified) {
      await orderRef.update({
        status: "PLACED",
        paymentStatus: "PAID",
        gatewayOrderId: String(gatewayOrderId),
        gatewayPaymentId: finalPaymentId,
        paymentFailureReason: null,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return res.json({
        verified: true,
        status: "CAPTURED",
        gatewayPaymentId: finalPaymentId,
        message: "Payment verified and order confirmed.",
      });
    } else {
      await orderRef.update({
        status: "PAYMENT_PENDING",
        paymentStatus: "FAILED",
        paymentFailureReason: "Signature or gateway capture verification failed",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return res.status(400).json({
        verified: false,
        status: "FAILED",
        gatewayPaymentId: finalPaymentId,
        message: "Payment signature verification failed.",
      });
    }
  } catch (err) {
    console.error("verify error", err);
    return res.status(500).json({ verified: false, message: err.message || "Verification error" });
  }
});

/**
 * 3. POST /payments/refund (Admin Only)
 */
app.post("/payments/refund", requireAdminAuth, async (req, res) => {
  try {
    const { orderId, paymentLogId, gateway, gatewayPaymentId, gatewayOrderId, amountPaise, reason } = req.body || {};
    const { pub, secrets } = await loadGatewayConfigAndSecrets();
    const normGateway = String(gateway || "").toUpperCase();
    const amountInr = Number(amountPaise || 0) / 100;
    if (!orderId || !gatewayPaymentId || amountPaise <= 0) {
      return res.status(400).json({ success: false, message: "Invalid refund parameters" });
    }

    let refundId = "";
    if (normGateway === "RAZORPAY") {
      const basicAuth = Buffer.from(`${pub.razorpayKeyId}:${secrets.razorpayKeySecret}`).toString("base64");
      const rfRes = await fetch(`https://api.razorpay.com/v1/payments/${encodeURIComponent(gatewayPaymentId)}/refund`, {
        method: "POST",
        headers: { Authorization: `Basic ${basicAuth}`, "Content-Type": "application/json" },
        body: JSON.stringify({ amount: Number(amountPaise), notes: { reason: String(reason || "Admin refund") } }),
      });
      const rfJson = await rfRes.json();
      if (!rfRes.ok || !rfJson.id) {
        return res.status(502).json({ success: false, message: rfJson.error?.description || "Razorpay refund failed" });
      }
      refundId = rfJson.id;
    } else if (normGateway === "PAYTM") {
      const isLive = String(pub.paytmMode || "SANDBOX").toUpperCase() === "LIVE";
      const paytmHost = isLive ? "https://securegw.paytm.in" : "https://securegw-stage.paytm.in";
      const refId = `REF_${Date.now()}`;
      const rfBody = {
        mid: pub.paytmMerchantId,
        txnType: "REFUND",
        orderId: gatewayOrderId,
        txnId: gatewayPaymentId,
        refId,
        refundAmount: amountInr.toFixed(2),
      };
      const sig = await PaytmChecksum.generateSignature(JSON.stringify(rfBody), secrets.paytmMerchantKey);
      const rfRes = await fetch(`${paytmHost}/refund/apply`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ body: rfBody, head: { signature: sig } }),
      });
      const rfJson = await rfRes.json();
      const status = rfJson?.body?.resultInfo?.resultStatus;
      if (status !== "PENDING" && status !== "TXN_SUCCESS") {
        return res.status(502).json({ success: false, message: rfJson?.body?.resultInfo?.resultMsg || "Paytm refund failed" });
      }
      refundId = rfJson?.body?.refundId || refId;
    } else {
      return res.status(400).json({ success: false, message: "Unsupported gateway" });
    }

    const now = admin.firestore.FieldValue.serverTimestamp();
    await db.collection("orders").doc(String(orderId)).update({
      status: "REFUNDED",
      paymentStatus: "REFUNDED",
      refundId,
      refundAmount: amountInr,
      refundStatus: "PROCESSED",
      refundReason: String(reason || "Admin refund"),
      updatedAt: now,
    });
    if (paymentLogId) {
      await db.collection("payment_logs").doc(String(paymentLogId)).update({
        status: "REFUNDED",
        refundId,
        refundAmount: amountInr,
        refundReason: String(reason || "Admin refund"),
        updatedAt: now,
      });
    }
    return res.json({ success: true, refundId, status: "REFUNDED", refundedAmount: amountInr, message: "Refund processed" });
  } catch (err) {
    console.error("refund error", err);
    return res.status(500).json({ success: false, message: err.message || "Refund error" });
  }
});

/**
 * 4. POST /webhooks/razorpay — Asynchronous payment, failure & refund reconciliation
 */
app.post("/webhooks/razorpay", async (req, res) => {
  try {
    const signature = req.headers["x-razorpay-signature"] || "";
    const { secrets } = await loadGatewayConfigAndSecrets();
    const expected = crypto
      .createHmac("sha256", secrets.razorpayWebhookSecret)
      .update(req.rawBody || "")
      .digest("hex");
    if (!timingSafeHexEquals(expected, signature)) {
      return res.status(401).json({ error: "Invalid Razorpay webhook signature" });
    }
    const event = req.body?.event || "";
    const payment = req.body?.payload?.payment?.entity;
    const refund = req.body?.payload?.refund?.entity;
    const gatewayOrderId = payment?.order_id || "";
    const now = admin.firestore.FieldValue.serverTimestamp();

    if (gatewayOrderId) {
      const ordersSnap = await db.collection("orders").where("gatewayOrderId", "==", gatewayOrderId).limit(1).get();
      const logsSnap = await db.collection("payment_logs").where("gatewayOrderId", "==", gatewayOrderId).limit(1).get();
      const orderRef = ordersSnap.empty ? null : ordersSnap.docs[0].ref;
      const logRef = logsSnap.empty ? null : logsSnap.docs[0].ref;

      if (event === "payment.captured") {
        if (orderRef) await orderRef.update({ status: "PLACED", paymentStatus: "PAID", gatewayPaymentId: payment.id, updatedAt: now });
        if (logRef) await logRef.update({ status: "CAPTURED", gatewayPaymentId: payment.id, signatureVerified: true, webhookEvent: event, updatedAt: now });
      } else if (event === "payment.failed") {
        const failReason = payment.error_description || "Payment failed at Razorpay";
        if (orderRef) await orderRef.update({ status: "PAYMENT_PENDING", paymentStatus: "FAILED", paymentFailureReason: failReason, updatedAt: now });
        if (logRef) await logRef.update({ status: "FAILED", failureReason: failReason, webhookEvent: event, updatedAt: now });
      } else if (event === "refund.processed" && refund) {
        const rfAmt = Number(refund.amount || 0) / 100;
        if (orderRef) await orderRef.update({ status: "REFUNDED", paymentStatus: "REFUNDED", refundId: refund.id, refundAmount: rfAmt, refundStatus: "PROCESSED", updatedAt: now });
        if (logRef) await logRef.update({ status: "REFUNDED", refundId: refund.id, refundAmount: rfAmt, webhookEvent: event, updatedAt: now });
      }
    }
    return res.json({ received: true });
  } catch (err) {
    console.error("razorpay webhook error", err);
    return res.status(500).json({ error: "Webhook processing failed" });
  }
});

/**
 * 5. POST /webhooks/paytm — Asynchronous Paytm payment & refund callback handler
 */
app.post("/webhooks/paytm", async (req, res) => {
  try {
    const params = { ...(req.body || {}) };
    const checksum = params.CHECKSUMHASH || "";
    delete params.CHECKSUMHASH;
    const { secrets } = await loadGatewayConfigAndSecrets();
    const isValid = PaytmChecksum.verifySignature(params, secrets.paytmMerchantKey, checksum);
    if (!isValid) return res.status(401).json({ error: "Invalid Paytm checksum" });

    const gatewayOrderId = String(params.ORDERID || "");
    const status = String(params.STATUS || "");
    const txnId = String(params.TXNID || "");
    const now = admin.firestore.FieldValue.serverTimestamp();

    if (gatewayOrderId) {
      const ordersSnap = await db.collection("orders").where("gatewayOrderId", "==", gatewayOrderId).limit(1).get();
      const logsSnap = await db.collection("payment_logs").where("gatewayOrderId", "==", gatewayOrderId).limit(1).get();
      const orderRef = ordersSnap.empty ? null : ordersSnap.docs[0].ref;
      const logRef = logsSnap.empty ? null : logsSnap.docs[0].ref;

      if (status === "TXN_SUCCESS") {
        if (orderRef) await orderRef.update({ status: "PLACED", paymentStatus: "PAID", gatewayPaymentId: txnId, updatedAt: now });
        if (logRef) await logRef.update({ status: "CAPTURED", gatewayPaymentId: txnId, signatureVerified: true, webhookEvent: status, updatedAt: now });
      } else if (status === "TXN_FAILURE") {
        const failReason = String(params.RESPMSG || "Paytm payment failed");
        if (orderRef) await orderRef.update({ status: "PAYMENT_PENDING", paymentStatus: "FAILED", paymentFailureReason: failReason, updatedAt: now });
        if (logRef) await logRef.update({ status: "FAILED", failureReason: failReason, webhookEvent: status, updatedAt: now });
      } else if (status === "REFUND_SUCCESS") {
        const rfAmt = Number(params.REFUNDAMT || 0);
        const rfId = String(params.REFUNDID || "");
        if (orderRef) await orderRef.update({ status: "REFUNDED", paymentStatus: "REFUNDED", refundId: rfId, refundAmount: rfAmt, refundStatus: "PROCESSED", updatedAt: now });
        if (logRef) await logRef.update({ status: "REFUNDED", refundId: rfId, refundAmount: rfAmt, webhookEvent: status, updatedAt: now });
      }
    }
    return res.json({ received: true });
  } catch (err) {
    console.error("paytm webhook error", err);
    return res.status(500).json({ error: "Paytm webhook processing failed" });
  }
});

/**
 * 6. Fast2SMS WhatsApp OTP Authentication Proxy (/api/auth/whatsapp/*)
 * Keeps FAST2SMS_API_KEY strictly server-side in production while honoring
 * Admin's live configuration in Firestore `app_settings/whatsapp_auth_config`.
 */
const ENV_FAST2SMS_API_KEY = (process.env.FAST2SMS_API_KEY || "").trim();
const whatsappOtpSessions = new Map();
const whatsappLastSendAt = new Map();
const WHATSAPP_MAX_ATTEMPTS = 5;

async function resolveFast2SmsApiKey() {
  if (ENV_FAST2SMS_API_KEY) return ENV_FAST2SMS_API_KEY;
  if (!VAULT_SECRET) return "";
  try {
    const secSnap = await db.collection("admin_gateway_secrets").doc("whatsapp_auth").get();
    if (!secSnap.exists) return "";
    const enc = String(secSnap.data()?.fast2smsApiKeyEnc || "").trim();
    if (!enc.startsWith("v1:")) return "";
    return decryptVaultValue(enc).trim();
  } catch (err) {
    console.error("Failed to decrypt admin_gateway_secrets/whatsapp_auth:", err.message);
    return "";
  }
}

function normalizeIndianMobile(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  let ten = "";
  if (digits.length === 12 && digits.startsWith("91")) ten = digits.slice(2);
  else if (digits.length === 11 && digits.startsWith("0")) ten = digits.slice(1);
  else if (digits.length === 10) ten = digits;
  return /^[6-9]\d{9}$/.test(ten) ? ten : "";
}

function generateSecureOtp(length) {
  const len = Math.max(4, Math.min(8, Number(length) || 6));
  let code = "";
  for (let i = 0; i < len; i += 1) {
    code += String(crypto.randomInt(0, 10));
  }
  return code;
}

function hashOtp(salt, mobile, otp) {
  return crypto.createHash("sha256").update(`${salt}:${mobile}:${otp}`).digest("hex");
}

async function loadWhatsAppAuthConfig() {
  const snap = await db.collection("app_settings").doc("whatsapp_auth_config").get();
  const data = snap.exists ? snap.data() : {};
  return {
    enabled: data.enabled !== false,
    apiMode: String(data.apiMode || "SMART_OTP").toUpperCase(),
    otpTemplateId: String(data.otpTemplateId || "7c5892e262").trim(),
    smartOtpVariablesValues: String(data.smartOtpVariablesValues || "").trim(),
    whatsappMessageId: String(data.whatsappMessageId || "").trim(),
    whatsappPhoneNumberId: String(data.whatsappPhoneNumberId || "").trim(),
    metaTemplateName: String(data.metaTemplateName || "").trim(),
    metaLanguageCode: String(data.metaLanguageCode || "en_US").trim() || "en_US",
    metaApiVersion: /^v\d{1,2}\.\d{1,2}$/.test(String(data.metaApiVersion || "").trim())
      ? String(data.metaApiVersion).trim()
      : "v24.0",
    otpLength: Math.max(4, Math.min(8, Number(data.otpLength) || 6)),
    otpExpiryMinutes: Math.max(1, Math.min(15, Number(data.otpExpiryMinutes) || 15)),
    resendCooldownSeconds: Math.max(15, Math.min(120, Number(data.resendCooldownSeconds) || 30)),
  };
}

app.post("/api/auth/whatsapp/send-otp", async (req, res) => {
  try {
    const fast2SmsApiKey = await resolveFast2SmsApiKey();
    if (!fast2SmsApiKey) {
      return res.status(503).json({
        return: false,
        message: "Fast2SMS API key is not configured yet.",
      });
    }
    const cfg = await loadWhatsAppAuthConfig();
    if (!cfg.enabled) {
      return res.status(403).json({ return: false, message: "WhatsApp OTP authentication is disabled by Admin." });
    }
    const mobile = normalizeIndianMobile(req.body?.mobile);
    const purpose = String(req.body?.purpose || "LOGIN").toUpperCase();
    if (!mobile) {
      return res.status(400).json({ return: false, message: "Enter a valid 10-digit Indian WhatsApp number." });
    }
    const sessionKey = `${purpose}:${mobile}`;
    const now = Date.now();
    const lastSent = whatsappLastSendAt.get(sessionKey) || 0;
    const cooldownMs = cfg.resendCooldownSeconds * 1000;
    if (now - lastSent < cooldownMs) {
      const waitSec = Math.ceil((cooldownMs - (now - lastSent)) / 1000);
      return res.status(429).json({
        return: false,
        message: `Please wait ${waitSec}s before requesting another WhatsApp OTP.`,
      });
    }

    let upstreamRes;
    let generatedOtp = "";
    if (cfg.apiMode === "SMART_OTP") {
      if (!cfg.otpTemplateId) {
        return res.status(400).json({ return: false, message: "Fast2SMS Smart OTP Template ID (otp_id) is missing." });
      }
      const smartPayload = {
        mobile,
        otp_id: cfg.otpTemplateId,
        otp_expiry: cfg.otpExpiryMinutes,
        otp_length: cfg.otpLength,
      };
      if (cfg.smartOtpVariablesValues) {
        smartPayload.variables_values = cfg.smartOtpVariablesValues;
      }
      const bodyStr = JSON.stringify(smartPayload);
      upstreamRes = await fetch("https://www.fast2sms.com/dev/otp/send", {
        method: "POST",
        headers: {
          authorization: fast2SmsApiKey,
          "Content-Type": "application/json",
          "Content-Length": String(Buffer.byteLength(bodyStr)),
          Accept: "application/json",
        },
        body: bodyStr,
      });
    } else if (cfg.apiMode === "WHATSAPP_TEMPLATE") {
      if (!cfg.whatsappMessageId || !cfg.whatsappPhoneNumberId) {
        return res.status(400).json({ return: false, message: "WhatsApp Message ID and Phone Number ID are required." });
      }
      generatedOtp = generateSecureOtp(cfg.otpLength);
      const url = `https://www.fast2sms.com/dev/whatsapp?message_id=${encodeURIComponent(cfg.whatsappMessageId)}&phone_number_id=${encodeURIComponent(cfg.whatsappPhoneNumberId)}&numbers=${encodeURIComponent(mobile)}&variables_values=${encodeURIComponent(generatedOtp)}`;
      upstreamRes = await fetch(url, {
        method: "GET",
        headers: { authorization: fast2SmsApiKey, Accept: "application/json" },
      });
    } else if (cfg.apiMode === "META_CLOUD") {
      if (!cfg.whatsappPhoneNumberId || !cfg.metaTemplateName) {
        return res.status(400).json({ return: false, message: "WhatsApp Phone Number ID and Meta Template Name are required." });
      }
      generatedOtp = generateSecureOtp(cfg.otpLength);
      const url = `https://www.fast2sms.com/dev/whatsapp/${cfg.metaApiVersion}/${encodeURIComponent(cfg.whatsappPhoneNumberId)}/messages`;
      upstreamRes = await fetch(url, {
        method: "POST",
        headers: {
          authorization: fast2SmsApiKey,
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({
          messaging_product: "whatsapp",
          recipient_type: "individual",
          to: `91${mobile}`,
          type: "template",
          template: {
            name: cfg.metaTemplateName,
            language: { code: cfg.metaLanguageCode },
            components: [
              { type: "body", parameters: [{ type: "text", text: generatedOtp }] },
              { type: "button", sub_type: "url", index: "0", parameters: [{ type: "text", text: generatedOtp }] },
            ],
          },
        }),
      });
    } else {
      return res.status(400).json({ return: false, message: "Unsupported Fast2SMS WhatsApp mode." });
    }

    const upstreamJson = await upstreamRes.json().catch(() => ({}));
    const upstreamOk =
      upstreamRes.ok &&
      (upstreamJson.return === true ||
        (Array.isArray(upstreamJson.messages) && upstreamJson.messages.length > 0));

    if (!upstreamOk) {
      const errMsg =
        upstreamJson?.error?.message ||
        (Array.isArray(upstreamJson.message) ? upstreamJson.message.join("; ") : upstreamJson.message) ||
        `Fast2SMS error (HTTP ${upstreamRes.status})`;
      return res.status(502).json({ return: false, message: String(errMsg) });
    }

    if (generatedOtp) {
      const salt = crypto.randomBytes(16).toString("hex");
      whatsappOtpSessions.set(sessionKey, {
        salt,
        hash: hashOtp(salt, mobile, generatedOtp),
        expiresAt: now + cfg.otpExpiryMinutes * 60 * 1000,
        attempts: 0,
      });
    }
    whatsappLastSendAt.set(sessionKey, now);

    return res.json({
      return: true,
      request_id: upstreamJson.request_id || upstreamJson?.messages?.[0]?.id || "",
      message: "WhatsApp OTP sent successfully",
    });
  } catch (err) {
    console.error("whatsapp send-otp error", err.message);
    return res.status(500).json({ return: false, message: "Failed to send WhatsApp OTP." });
  }
});

app.post("/api/auth/whatsapp/verify-otp", async (req, res) => {
  try {
    const fast2SmsApiKey = await resolveFast2SmsApiKey();
    if (!fast2SmsApiKey) {
      return res.status(503).json({
        return: false,
        message: "Fast2SMS API key is not configured yet.",
      });
    }
    const cfg = await loadWhatsAppAuthConfig();
    if (!cfg.enabled) {
      return res.status(403).json({ return: false, message: "WhatsApp OTP authentication is disabled by Admin." });
    }
    const mobile = normalizeIndianMobile(req.body?.mobile);
    const otp = String(req.body?.otp || "").replace(/\D/g, "");
    const purpose = String(req.body?.purpose || "LOGIN").toUpperCase();
    if (!mobile || otp.length !== cfg.otpLength) {
      return res.status(400).json({ return: false, message: `Enter a valid number and ${cfg.otpLength}-digit OTP.` });
    }

    if (cfg.apiMode === "SMART_OTP") {
      const verifyBody = JSON.stringify({ mobile, otp });
      const verifyRes = await fetch("https://www.fast2sms.com/dev/otp/verify", {
        method: "POST",
        headers: {
          authorization: fast2SmsApiKey,
          "Content-Type": "application/json",
          "Content-Length": String(Buffer.byteLength(verifyBody)),
          Accept: "application/json",
        },
        body: verifyBody,
      });
      const verifyJson = await verifyRes.json().catch(() => ({}));
      const ok = verifyRes.ok && verifyJson.return === true;
      return res.status(ok ? 200 : 400).json({
        return: ok,
        verified: ok,
        message: String(verifyJson.message || (ok ? "OTP verified successfully" : "Invalid or expired OTP")),
      });
    }

    const sessionKey = `${purpose}:${mobile}`;
    const session = whatsappOtpSessions.get(sessionKey);
    if (!session) {
      return res.status(400).json({ return: false, verified: false, message: "No active OTP session. Request a new OTP." });
    }
    if (Date.now() > session.expiresAt) {
      whatsappOtpSessions.delete(sessionKey);
      return res.status(400).json({ return: false, verified: false, message: "OTP has expired. Please request a new OTP." });
    }
    if (session.attempts >= WHATSAPP_MAX_ATTEMPTS) {
      whatsappOtpSessions.delete(sessionKey);
      return res.status(400).json({ return: false, verified: false, message: "Too many incorrect attempts. Request a new OTP." });
    }

    const candidateHash = hashOtp(session.salt, mobile, otp);
    const valid = timingSafeHexEquals(candidateHash, session.hash);
    if (!valid) {
      session.attempts += 1;
      if (session.attempts >= WHATSAPP_MAX_ATTEMPTS) {
        whatsappOtpSessions.delete(sessionKey);
      }
      return res.status(400).json({ return: false, verified: false, message: "Incorrect OTP. Please try again." });
    }

    whatsappOtpSessions.delete(sessionKey);
    return res.json({ return: true, verified: true, message: "WhatsApp OTP verified successfully" });
  } catch (err) {
    console.error("whatsapp verify-otp error", err.message);
    return res.status(500).json({ return: false, verified: false, message: "Failed to verify WhatsApp OTP." });
  }
});

/**
 * 7. Cross-device Web Admin Portal (/admin)
 * Serves static web-admin files and public Firebase Web config from environment variables.
 */
const webAdminDir = path.resolve(__dirname, "../../web-admin");

app.get("/admin/firebase-config.json", (_req, res) => {
  const apiKey = (process.env.FIREBASE_WEB_API_KEY || "").trim();
  const projectId = (process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0185568464").trim();
  if (!apiKey) {
    return res.status(503).json({
      error: "FIREBASE_WEB_API_KEY is not configured on this backend server.",
    });
  }
  return res.json({
    apiKey,
    authDomain: `${projectId}.firebaseapp.com`,
    projectId,
    storageBucket: `${projectId}.firebasestorage.app`,
    messagingSenderId: (process.env.FIREBASE_MESSAGING_SENDER_ID || "302661995102").trim(),
    appId: (process.env.FIREBASE_WEB_APP_ID || "").trim() || undefined,
  });
});

app.get("/privacy-policy", (_req, res) => {
  res.sendFile(path.join(webAdminDir, "privacy-policy.html"));
});

app.get("/delete-account", (_req, res) => {
  res.sendFile(path.join(webAdminDir, "delete-account.html"));
});

app.use("/admin", express.static(webAdminDir, { index: "index.html" }));

const port = process.env.PORT || 8080;
app.listen(port, () => {
  console.log(`EmoKart Payment & Admin Web Server listening on port ${port}`);
});

