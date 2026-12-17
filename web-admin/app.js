import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  onAuthStateChanged,
  signOut,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  onSnapshot,
  setDoc,
  updateDoc,
  query,
  orderBy,
  limit,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

const DATABASE_ID = "ai-studio-android-emokartn-f835b03c-8a82-406f-8acd-2c3d053c1083";
const ADMIN_EMAILS = new Set(["emokart27@gmail.com", "debibratam@gmail.com"]);

const state = {
  orders: [],
  vendors: [],
  accounts: [],
  tickets: [],
  deliverySettings: null,
  cancellationPolicy: null,
  unsubscribers: [],
  auth: null,
  db: null,
};

const els = {
  themeToggleBtn: document.getElementById("themeToggleBtn"),
  userChip: document.getElementById("userChip"),
  userEmailLabel: document.getElementById("userEmailLabel"),
  signOutBtn: document.getElementById("signOutBtn"),
  loginView: document.getElementById("loginView"),
  dashboardView: document.getElementById("dashboardView"),
  loginStatusBanner: document.getElementById("loginStatusBanner"),
  googleSignInBtn: document.getElementById("googleSignInBtn"),
  toastBanner: document.getElementById("toastBanner"),
  refreshAllBtn: document.getElementById("refreshAllBtn"),
  kpiGrid: document.getElementById("kpiGrid"),
  recentOrdersList: document.getElementById("recentOrdersList"),
  ordersList: document.getElementById("ordersList"),
  orderStatusFilter: document.getElementById("orderStatusFilter"),
  vendorsList: document.getElementById("vendorsList"),
  flaggedUsersList: document.getElementById("flaggedUsersList"),
  supportTicketsList: document.getElementById("supportTicketsList"),
  deliverySettingsForm: document.getElementById("deliverySettingsForm"),
  cancellationPolicyForm: document.getElementById("cancellationPolicyForm"),
};

function initTheme() {
  const saved = localStorage.getItem("emokart_admin_theme");
  const prefersDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  const theme = saved || (prefersDark ? "dark" : "light");
  applyTheme(theme);
  els.themeToggleBtn.addEventListener("click", () => {
    const next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
    applyTheme(next);
    localStorage.setItem("emokart_admin_theme", next);
  });
}

function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  els.themeToggleBtn.textContent = theme === "dark" ? "Day Mode" : "Night Mode";
}

function showBanner(message) {
  if (!message) {
    els.loginStatusBanner.classList.add("hidden");
    els.loginStatusBanner.textContent = "";
    return;
  }
  els.loginStatusBanner.textContent = message;
  els.loginStatusBanner.classList.remove("hidden");
}

let toastTimer = null;
function showToast(message) {
  els.toastBanner.textContent = message;
  els.toastBanner.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    els.toastBanner.classList.add("hidden");
  }, 3200);
}

function formatInr(amount) {
  const num = Number(amount || 0);
  return `₹${num.toFixed(2)}`;
}

function formatTs(ts) {
  if (!ts) return "-";
  const date = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
  if (Number.isNaN(date.getTime())) return "-";
  return date.toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" });
}

function clearElement(node) {
  while (node.firstChild) {
    node.removeChild(node.firstChild);
  }
}

function createEl(tag, className, text) {
  const el = document.createElement(tag);
  if (className) el.className = className;
  if (text !== undefined && text !== null) el.textContent = String(text);
  return el;
}

function initTabs() {
  const buttons = document.querySelectorAll(".tab-btn");
  const panels = document.querySelectorAll(".tab-panel");
  buttons.forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = btn.getAttribute("data-tab");
      buttons.forEach((b) => b.classList.toggle("active", b === btn));
      panels.forEach((p) => {
        const match = p.id === `tab-${target}`;
        p.classList.toggle("hidden", !match);
        p.classList.toggle("active", match);
      });
    });
  });
}

async function loadFirebaseWebConfig() {
  const endpoints = ["/__/firebase/init.json", "./firebase-config.json"];
  for (const url of endpoints) {
    try {
      const res = await fetch(url, { cache: "no-store" });
      if (res.ok) {
        const cfg = await res.json();
        if (cfg && cfg.apiKey && cfg.projectId) {
          return cfg;
        }
      }
    } catch (_) {
      // Try next config endpoint
    }
  }
  throw new Error(
    "Firebase Web configuration not found. Host this portal on Firebase Hosting or configure FIREBASE_WEB_API_KEY on the EmoKart backend."
  );
}

async function verifyIsAuthorizedAdmin(user) {
  if (!user) return false;
  if (user.email && user.emailVerified && ADMIN_EMAILS.has(user.email.toLowerCase())) {
    return true;
  }
  try {
    const adminMarker = await getDoc(doc(state.db, "admins", user.uid));
    return adminMarker.exists();
  } catch (_) {
    return false;
  }
}

function detachListeners() {
  state.unsubscribers.forEach((u) => {
    try {
      u();
    } catch (_) {
      // ignore
    }
  });
  state.unsubscribers = [];
}

function startRealtimeSubscriptions() {
  detachListeners();

  state.unsubscribers.push(
    onSnapshot(
      query(collection(state.db, "orders"), orderBy("createdAt", "desc"), limit(100)),
      (snap) => {
        state.orders = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderOverview();
        renderOrders();
      },
      (err) => showToast(`Orders sync error: ${err.message}`)
    )
  );

  state.unsubscribers.push(
    onSnapshot(
      collection(state.db, "vendors"),
      (snap) => {
        state.vendors = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderOverview();
        renderVendors();
      },
      (err) => showToast(`Vendors sync error: ${err.message}`)
    )
  );

  state.unsubscribers.push(
    onSnapshot(
      collection(state.db, "accounts"),
      (snap) => {
        state.accounts = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderOverview();
        renderFlaggedUsers();
      },
      (err) => showToast(`Accounts sync error: ${err.message}`)
    )
  );

  state.unsubscribers.push(
    onSnapshot(
      query(collection(state.db, "support_tickets"), orderBy("createdAt", "desc"), limit(60)),
      (snap) => {
        state.tickets = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderOverview();
        renderSupportTickets();
      },
      (err) => showToast(`Support sync error: ${err.message}`)
    )
  );

  state.unsubscribers.push(
    onSnapshot(doc(state.db, "app_settings", "delivery_settings"), (snap) => {
      state.deliverySettings = snap.exists() ? snap.data() : null;
      populateDeliverySettingsForm();
    })
  );

  state.unsubscribers.push(
    onSnapshot(doc(state.db, "app_settings", "cancellation_policy"), (snap) => {
      state.cancellationPolicy = snap.exists() ? snap.data() : null;
      populateCancellationPolicyForm();
    })
  );
}

function isAccountBlockedNow(acc) {
  if (acc.blocked) return true;
  if (acc.blockedUntil && typeof acc.blockedUntil.toDate === "function") {
    return acc.blockedUntil.toDate().getTime() > Date.now();
  }
  return false;
}

function getFlaggedAccounts() {
  return state.accounts.filter(
    (a) =>
      a.role === "CUSTOMER" &&
      (a.isFlagged === true ||
        a.codDisabled === true ||
        a.blocked === true ||
        isAccountBlockedNow(a) ||
        Number(a.cancellationCount24h || 0) >= 2 ||
        Number(a.pendingCancellationFee || 0) > 0)
  );
}

function renderOverview() {
  clearElement(els.kpiGrid);
  const activeOrders = state.orders.filter(
    (o) => !["DELIVERED", "CANCELLED", "REFUNDED"].includes(o.status)
  );
  const grossRevenue = state.orders
    .filter((o) => o.status !== "CANCELLED" && o.status !== "REFUNDED")
    .reduce((sum, o) => sum + Number(o.totalAmount || 0), 0);
  const pendingVendors = state.vendors.filter((v) => !v.approved).length;
  const flaggedCount = getFlaggedAccounts().length;
  const openTickets = state.tickets.filter((t) => t.status === "OPEN").length;

  const kpis = [
    ["Total Orders", state.orders.length],
    ["Active Orders", activeOrders.length],
    ["Gross Volume", formatInr(grossRevenue)],
    ["Pending Vendors", pendingVendors],
    ["Flagged Users", flaggedCount],
    ["Open Tickets", openTickets],
  ];

  kpis.forEach(([label, value]) => {
    const card = createEl("div", "kpi-card");
    card.appendChild(createEl("div", "kpi-label", label));
    card.appendChild(createEl("div", "kpi-value", value));
    els.kpiGrid.appendChild(card);
  });

  clearElement(els.recentOrdersList);
  const recent = state.orders.slice(0, 6);
  if (recent.length === 0) {
    els.recentOrdersList.appendChild(createEl("p", "muted", "No orders placed yet."));
    return;
  }
  recent.forEach((order) => {
    const row = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${order.vendorName || "Shop"} → ${order.customerName || "Customer"}`));
    hdr.appendChild(createEl("span", "badge", order.status || "PLACED"));
    row.appendChild(hdr);
    row.appendChild(
      createEl(
        "div",
        "item-meta",
        `${formatInr(order.totalAmount)} • ${order.paymentMethod || "ONLINE"} • ${formatTs(order.createdAt)}`
      )
    );
    els.recentOrdersList.appendChild(row);
  });
}

function renderOrders() {
  clearElement(els.ordersList);
  const filter = els.orderStatusFilter.value;
  const filtered = filter === "ALL" ? state.orders : state.orders.filter((o) => o.status === filter);
  if (filtered.length === 0) {
    els.ordersList.appendChild(createEl("p", "muted", "No matching orders."));
    return;
  }

  filtered.forEach((order) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `#${order.id.slice(-6)} • ${order.vendorName || "Shop"} → ${order.customerName || "Customer"}`));
    const badgeClass =
      order.status === "DELIVERED"
        ? "badge badge-success"
        : order.status === "CANCELLED" || order.status === "REFUNDED"
        ? "badge badge-danger"
        : "badge badge-warning";
    hdr.appendChild(createEl("span", badgeClass, order.status || "PLACED"));
    card.appendChild(hdr);

    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `Total ${formatInr(order.totalAmount)} (${order.paymentMethod || "ONLINE"}) • Platform Fee ${formatInr(order.platformFee)} • GST ${formatInr(order.orderGstAmount)} • PIN ${order.pinCode || "-"}`
      )
    );
    card.appendChild(createEl("div", "item-meta", `Address: ${order.deliveryAddress || "-"}`));

    const actions = createEl("div", "actions-row");
    if (!["DELIVERED", "CANCELLED", "REFUNDED"].includes(order.status)) {
      const deliverBtn = createEl("button", "btn btn-primary btn-sm", "Mark Delivered");
      deliverBtn.type = "button";
      deliverBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(state.db, "orders", order.id), {
            status: "DELIVERED",
            paymentStatus: "PAID",
            updatedAt: serverTimestamp(),
          });
          showToast("Order marked Delivered.");
        } catch (err) {
          showToast(`Failed: ${err.message}`);
        }
      });
      actions.appendChild(deliverBtn);
    }

    if (order.status !== "REFUNDED") {
      const refundBtn = createEl("button", "btn btn-danger btn-sm", "Issue Refund");
      refundBtn.type = "button";
      refundBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(state.db, "orders", order.id), {
            status: "REFUNDED",
            paymentStatus: "REFUNDED",
            refundStatus: "PROCESSED",
            refundAmount: Number(order.totalAmount || 0),
            refundReason: "Admin-issued refund from Web Portal",
            updatedAt: serverTimestamp(),
          });
          showToast("Order marked Refunded.");
        } catch (err) {
          showToast(`Failed: ${err.message}`);
        }
      });
      actions.appendChild(refundBtn);
    }

    if (actions.childNodes.length > 0) card.appendChild(actions);
    els.ordersList.appendChild(card);
  });
}

function renderVendors() {
  clearElement(els.vendorsList);
  if (state.vendors.length === 0) {
    els.vendorsList.appendChild(createEl("p", "muted", "No registered vendors yet."));
    return;
  }

  state.vendors.forEach((v) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${v.shopName || "Store"} (${v.category || "FOOD"})`));
    const statusText = v.blocked ? "SUSPENDED" : v.approved ? "APPROVED" : "PENDING APPROVAL";
    const statusCls = v.blocked ? "badge badge-danger" : v.approved ? "badge badge-success" : "badge badge-warning";
    hdr.appendChild(createEl("span", statusCls, statusText));
    card.appendChild(hdr);

    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `${v.locality || "-"} • PIN ${v.pinCode || "-"} • Commission ${v.commissionRate ?? 12}% • Store ${v.active ? "Open" : "Closed"}`
      )
    );

    const actions = createEl("div", "actions-row");
    if (!v.approved || v.blocked) {
      const approveBtn = createEl("button", "btn btn-primary btn-sm", "Approve & Activate");
      approveBtn.type = "button";
      approveBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(state.db, "vendors", v.id), {
            approved: true,
            blocked: false,
            active: true,
            vendorStatus: "ACTIVE",
            updatedAt: serverTimestamp(),
          });
          showToast(`Approved ${v.shopName}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      });
      actions.appendChild(approveBtn);
    }

    if (!v.blocked) {
      const suspendBtn = createEl("button", "btn btn-danger btn-sm", "Suspend Store");
      suspendBtn.type = "button";
      suspendBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(state.db, "vendors", v.id), {
            blocked: true,
            active: false,
            vendorStatus: "SUSPENDED",
            updatedAt: serverTimestamp(),
          });
          showToast(`Suspended ${v.shopName}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      });
      actions.appendChild(suspendBtn);
    }

    card.appendChild(actions);
    els.vendorsList.appendChild(card);
  });
}

function renderFlaggedUsers() {
  clearElement(els.flaggedUsersList);
  const flagged = getFlaggedAccounts();
  if (flagged.length === 0) {
    els.flaggedUsersList.appendChild(createEl("p", "muted", "No flagged or cooldown-blocked customers right now."));
    return;
  }

  flagged.forEach((acc) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${acc.fullName || acc.username} (${acc.phone || "-"})`));
    const statusLabel = acc.blocked
      ? "PERMANENTLY SUSPENDED"
      : isAccountBlockedNow(acc)
      ? "COOLDOWN BLOCKED"
      : "FLAGGED";
    hdr.appendChild(createEl("span", "badge badge-danger", statusLabel));
    card.appendChild(hdr);

    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `24h Cancels: ${acc.cancellationCount24h || 0} • COD Disabled: ${acc.codDisabled ? "Yes" : "No"} • Pending Fee: ${formatInr(acc.pendingCancellationFee)} • Blocked Until: ${formatTs(acc.blockedUntil)}`
      )
    );

    const logsBox = createEl("div", "item-meta");
    const actions = createEl("div", "actions-row");

    const unblockBtn = createEl("button", "btn btn-primary btn-sm", "Reset & Unblock");
    unblockBtn.type = "button";
    unblockBtn.addEventListener("click", async () => {
      try {
        await updateDoc(doc(state.db, "accounts", acc.id), {
          blocked: false,
          isFlagged: false,
          cancellationCount24h: 0,
          blockedUntil: null,
          pendingCancellationFee: 0,
          updatedAt: serverTimestamp(),
        });
        showToast(`Unblocked ${acc.fullName || acc.username}.`);
      } catch (err) {
        showToast(`Error: ${err.message}`);
      }
    });
    actions.appendChild(unblockBtn);

    if (acc.codDisabled) {
      const codBtn = createEl("button", "btn btn-outline btn-sm", "Re-enable COD");
      codBtn.type = "button";
      codBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(state.db, "accounts", acc.id), {
            codDisabled: false,
            updatedAt: serverTimestamp(),
          });
          showToast("COD re-enabled.");
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      });
      actions.appendChild(codBtn);
    }

    const viewLogsBtn = createEl("button", "btn btn-outline btn-sm", "View Cancel Logs");
    viewLogsBtn.type = "button";
    viewLogsBtn.addEventListener("click", async () => {
      try {
        const snap = await getDocs(
          query(collection(state.db, "accounts", acc.id, "cancellationLogs"), orderBy("timestamp", "desc"), limit(5))
        );
        clearElement(logsBox);
        if (snap.empty) {
          logsBox.textContent = "No cancellation logs recorded.";
          return;
        }
        snap.docs.forEach((d) => {
          const log = d.data();
          logsBox.appendChild(
            createEl(
              "div",
              "item-meta",
              `• Order #${String(log.orderId || "").slice(-6)} [${log.orderStatusAtCancel || "-"}] Fee ${formatInr(log.cancellationFeeAmount)} — ${log.reason || "No reason"} (${formatTs(log.timestamp)})`
            )
          );
        });
      } catch (err) {
        showToast(`Logs error: ${err.message}`);
      }
    });
    actions.appendChild(viewLogsBtn);

    if (!acc.blocked) {
      const suspendBtn = createEl("button", "btn btn-danger btn-sm", "Suspend Permanently");
      suspendBtn.type = "button";
      suspendBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(state.db, "accounts", acc.id), {
            blocked: true,
            isFlagged: true,
            codDisabled: true,
            updatedAt: serverTimestamp(),
          });
          showToast(`Suspended ${acc.fullName || acc.username}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      });
      actions.appendChild(suspendBtn);
    }

    card.appendChild(actions);
    card.appendChild(logsBox);
    els.flaggedUsersList.appendChild(card);
  });
}

function populateDeliverySettingsForm() {
  const s = state.deliverySettings || {};
  document.getElementById("inputPlatformFee").value = s.platformFee ?? 5;
  document.getElementById("inputOrderGst").value = s.orderGstPercent ?? 5;
  document.getElementById("inputBaseDelivery").value = s.baseDeliveryCharge ?? 25;
  document.getElementById("inputPerKm").value = s.perKmCharge ?? 8;
  document.getElementById("inputFreeDelivery").value = s.freeDeliveryAmount ?? 499;
  document.getElementById("inputGlobalMinOrder").value = s.globalMinOrderAmount ?? 99;
  document.getElementById("inputDeliveryRadius").value = s.deliveryRadiusKm ?? 12;
  document.getElementById("inputCodEnabled").checked = s.codEnabled !== false;
}

function populateCancellationPolicyForm() {
  const p = state.cancellationPolicy || {};
  document.getElementById("inputCancelEnabled").checked = p.enabled !== false;
  document.getElementById("inputFreeBeforeAccept").checked = p.freeBeforeVendorAccept !== false;
  document.getElementById("inputAfterAcceptPct").value = p.afterAcceptPercent ?? 20;
  document.getElementById("inputAfterPrepPct").value = p.afterPreparingPercent ?? 50;
  document.getElementById("inputAfterReadyPct").value = p.afterReadyOrPickedUpPercent ?? 100;
  document.getElementById("inputFlatMinFee").value = p.flatMinimumFee ?? 20;
  document.getElementById("inputMaxPenaltyCap").value = p.maxPenaltyCap ?? 250;
  document.getElementById("inputNotifyVendor").checked = p.notifyVendorOnSuspiciousCancel !== false;
  document.getElementById("inputNotifyRider").checked = p.notifyRiderOnSuspiciousCancel !== false;
}

function renderSupportTickets() {
  clearElement(els.supportTicketsList);
  if (state.tickets.length === 0) {
    els.supportTicketsList.appendChild(createEl("p", "muted", "No support tickets."));
    return;
  }

  state.tickets.forEach((t) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${t.subject || "Ticket"} (${t.userName || "-"} • ${t.userRole || "-"})`));
    hdr.appendChild(createEl("span", t.status === "RESOLVED" ? "badge badge-success" : "badge badge-warning", t.status || "OPEN"));
    card.appendChild(hdr);
    card.appendChild(createEl("div", "item-meta", t.message || ""));

    const replyInput = createEl("input", "input");
    replyInput.type = "text";
    replyInput.placeholder = "Type admin reply...";
    replyInput.value = t.adminReply || "";
    card.appendChild(replyInput);

    const btn = createEl("button", "btn btn-primary btn-sm", "Send Reply & Resolve");
    btn.type = "button";
    btn.addEventListener("click", async () => {
      try {
        await updateDoc(doc(state.db, "support_tickets", t.id), {
          adminReply: replyInput.value.trim(),
          status: "RESOLVED",
          updatedAt: serverTimestamp(),
        });
        showToast("Support ticket resolved.");
      } catch (err) {
        showToast(`Error: ${err.message}`);
      }
    });
    const actions = createEl("div", "actions-row");
    actions.appendChild(btn);
    card.appendChild(actions);
    els.supportTicketsList.appendChild(card);
  });
}

function bindForms() {
  els.orderStatusFilter.addEventListener("change", renderOrders);
  els.refreshAllBtn.addEventListener("click", () => showToast("Live data is synced in real time."));

  els.deliverySettingsForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      const existing = state.deliverySettings || {};
      await setDoc(doc(state.db, "app_settings", "delivery_settings"), {
        enableShopWiseMinOrder: existing.enableShopWiseMinOrder === true,
        globalMinOrderAmount: Number(document.getElementById("inputGlobalMinOrder").value || 0),
        freeDeliveryAmount: Number(document.getElementById("inputFreeDelivery").value || 0),
        baseDeliveryCharge: Number(document.getElementById("inputBaseDelivery").value || 0),
        perKmCharge: Number(document.getElementById("inputPerKm").value || 0),
        deliveryRadiusKm: Number(document.getElementById("inputDeliveryRadius").value || 10),
        platformFee: Number(document.getElementById("inputPlatformFee").value || 0),
        orderGstPercent: Number(document.getElementById("inputOrderGst").value || 0),
        partnerDispatchRadiusKm: Number(existing.partnerDispatchRadiusKm ?? 10),
        offerTimeoutSeconds: Math.round(Number(existing.offerTimeoutSeconds ?? 45)),
        codEnabled: document.getElementById("inputCodEnabled").checked,
        updatedAt: serverTimestamp(),
      });
      showToast("Platform fee, GST & delivery settings saved!");
    } catch (err) {
      showToast(`Save failed: ${err.message}`);
    }
  });

  els.cancellationPolicyForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await setDoc(doc(state.db, "app_settings", "cancellation_policy"), {
        enabled: document.getElementById("inputCancelEnabled").checked,
        freeBeforeVendorAccept: document.getElementById("inputFreeBeforeAccept").checked,
        afterAcceptPercent: Number(document.getElementById("inputAfterAcceptPct").value || 0),
        afterPreparingPercent: Number(document.getElementById("inputAfterPrepPct").value || 0),
        afterReadyOrPickedUpPercent: Number(document.getElementById("inputAfterReadyPct").value || 0),
        flatMinimumFee: Number(document.getElementById("inputFlatMinFee").value || 0),
        maxPenaltyCap: Number(document.getElementById("inputMaxPenaltyCap").value || 0),
        notifyVendorOnSuspiciousCancel: document.getElementById("inputNotifyVendor").checked,
        notifyRiderOnSuspiciousCancel: document.getElementById("inputNotifyRider").checked,
        updatedAt: serverTimestamp(),
      });
      showToast("Cancellation policy saved!");
    } catch (err) {
      showToast(`Save failed: ${err.message}`);
    }
  });
}

async function bootstrap() {
  initTheme();
  initTabs();
  bindForms();

  try {
    const firebaseConfig = await loadFirebaseWebConfig();
    const app = initializeApp(firebaseConfig);
    state.auth = getAuth(app);
    state.db = getFirestore(app, DATABASE_ID);

    // Handle redirect sign-in on mobile browsers
    getRedirectResult(state.auth).catch((err) => {
      if (err && err.code !== "auth/null-user") {
        showBanner(`Sign-in error: ${err.message}`);
      }
    });

    els.googleSignInBtn.addEventListener("click", async () => {
      showBanner("");
      els.googleSignInBtn.disabled = true;
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ prompt: "select_account" });
      try {
        await signInWithPopup(state.auth, provider);
      } catch (err) {
        if (err && (err.code === "auth/popup-blocked" || err.code === "auth/operation-not-supported-in-this-environment")) {
          await signInWithRedirect(state.auth, provider);
        } else {
          showBanner(`Sign-in failed: ${err.message}`);
          els.googleSignInBtn.disabled = false;
        }
      }
    });

    els.signOutBtn.addEventListener("click", async () => {
      detachListeners();
      await signOut(state.auth);
    });

    onAuthStateChanged(state.auth, async (user) => {
      els.googleSignInBtn.disabled = false;
      if (!user) {
        detachListeners();
        els.userChip.classList.add("hidden");
        els.dashboardView.classList.add("hidden");
        els.loginView.classList.remove("hidden");
        return;
      }

      const isAdmin = await verifyIsAuthorizedAdmin(user);
      if (!isAdmin) {
        detachListeners();
        await signOut(state.auth);
        showBanner(
          `Access denied for ${user.email || "this account"}. Please sign in with an authorized EmoKart Admin Google account.`
        );
        return;
      }

      showBanner("");
      els.userEmailLabel.textContent = user.email || "Admin";
      els.userChip.classList.remove("hidden");
      els.loginView.classList.add("hidden");
      els.dashboardView.classList.remove("hidden");
      startRealtimeSubscriptions();
    });
  } catch (err) {
    els.googleSignInBtn.disabled = true;
    showBanner(err.message);
  }
}

bootstrap();
