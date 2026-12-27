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
  onSnapshot,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

import {
  renderOverview,
  renderOrders,
  renderVendors,
  renderUsers,
  renderPartners,
  renderProducts,
  renderCatalogAndBanners,
  renderCoupons,
  renderFlaggedUsers,
  renderPaymentLogs,
  renderWithdrawals,
  renderTransactions,
  renderAuditLogs,
  renderSupportTickets,
  renderReferrals,
  getFlaggedAccounts,
} from "./renderers.js";

import {
  bindAllForms,
  populateDeliverySettingsForm,
  populateCancellationPolicyForm,
  populatePaymentGatewayForm,
  populateVendorCommissionForm,
  populateCommissionEngineForm,
  populatePartnerPayoutForm,
  populateCustomerFiltersForm,
  populateReferEarnForm,
  populateMapsConfigForm,
  populateLegalForm,
  populateAppReleaseForm,
  populateBannerSettingsForm,
  populateWhatsAppAuthForm,
  populateProductFormOptions,
  renderAuthorizedReviewAdmins,
} from "./forms.js";

export const DATABASE_ID = "ai-studio-android-emokartn-f835b03c-8a82-406f-8acd-2c3d053c1083";
export const ADMIN_EMAILS = new Set(["emokart27@gmail.com", "debibratam@gmail.com"]);

export const state = {
  orders: [],
  vendors: [],
  accounts: [],
  partnerPresences: [],
  products: [],
  categories: [],
  subCategories: [],
  banners: [],
  coupons: [],
  withdrawals: [],
  transactions: [],
  paymentLogs: [],
  tickets: [],
  referrals: [],
  commissionAuditLogs: [],
  adminAuditLogs: [],
  deliverySettings: null,
  cancellationPolicy: null,
  paymentGatewayPublic: null,
  vendorCommissionConfig: null,
  commissionEngine: null,
  partnerPayoutConfig: null,
  customerFilters: null,
  referEarn: null,
  mapsConfig: null,
  legal: null,
  appRelease: null,
  bannerSettings: null,
  whatsAppAuthConfig: null,
  authorizedReviewAdmins: [],
  isPrimaryAdmin: false,
  syncErrors: {},
  unsubscribers: [],
  auth: null,
  db: null,
};

const els = {
  headerLiveSummary: document.getElementById("headerLiveSummary"),
  syncStatusPill: document.getElementById("syncStatusPill"),
  syncErrorBanner: document.getElementById("syncErrorBanner"),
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
};

export function showBanner(message) {
  if (!message) {
    els.loginStatusBanner.classList.add("hidden");
    els.loginStatusBanner.textContent = "";
    return;
  }
  els.loginStatusBanner.textContent = message;
  els.loginStatusBanner.classList.remove("hidden");
}

let toastTimer = null;
export function showToast(message) {
  els.toastBanner.textContent = message;
  els.toastBanner.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    els.toastBanner.classList.add("hidden");
  }, 3400);
}

export function formatInr(amount) {
  const num = Number(amount || 0);
  return `₹${num.toFixed(2)}`;
}

export function tsMillis(ts) {
  if (!ts) return 0;
  if (typeof ts.toDate === "function") return ts.toDate().getTime();
  if (typeof ts === "number") return ts;
  const parsed = new Date(ts).getTime();
  return Number.isNaN(parsed) ? 0 : parsed;
}

export function formatTs(ts) {
  const ms = tsMillis(ts);
  if (!ms) return "-";
  return new Date(ms).toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" });
}

export function sortByCreatedDesc(items) {
  return [...items].sort((a, b) => tsMillis(b.createdAt || b.updatedAt) - tsMillis(a.createdAt || a.updatedAt));
}

export function clearElement(node) {
  while (node && node.firstChild) {
    node.removeChild(node.firstChild);
  }
}

export function createEl(tag, className, text) {
  const el = document.createElement(tag);
  if (className) el.className = className;
  if (text !== undefined && text !== null) el.textContent = String(text);
  return el;
}

export function newDocId(prefix) {
  const rand = Math.random().toString(36).slice(2, 10) + Date.now().toString(36);
  return `${prefix}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, "");
}

function updateSyncErrorsBanner() {
  const entries = Object.entries(state.syncErrors);
  if (entries.length === 0) {
    els.syncErrorBanner.classList.add("hidden");
    els.syncErrorBanner.textContent = "";
    return;
  }
  els.syncErrorBanner.textContent = `Some sections had sync errors: ${entries.map(([k, v]) => `${k} (${v})`).join(" | ")}`;
  els.syncErrorBanner.classList.remove("hidden");
}

function setCountBadge(key, value) {
  const node = document.querySelector(`.tab-count[data-count="${key}"]`);
  if (node) node.textContent = String(value);
}

export function updateTabCountsAndHeader() {
  const partnersCount = state.accounts.filter((a) => a.role === "PARTNER").length;
  const flaggedCount = getFlaggedAccounts().length;
  const pendingWithdrawals = state.withdrawals.filter((w) => w.status === "PENDING").length;
  const openTickets = state.tickets.filter((t) => t.status === "OPEN").length;

  setCountBadge("orders", state.orders.length);
  setCountBadge("vendors", state.vendors.length);
  setCountBadge("users", state.accounts.length);
  setCountBadge("partners", partnersCount);
  setCountBadge("products", state.products.length);
  setCountBadge("catalog", state.categories.length + state.banners.length);
  setCountBadge("coupons", state.coupons.length);
  setCountBadge("flagged", flaggedCount);
  setCountBadge("payment_logs", state.paymentLogs.length);
  setCountBadge("withdrawals", pendingWithdrawals || state.withdrawals.length);
  setCountBadge("tickets", openTickets || state.tickets.length);

  els.headerLiveSummary.textContent = `${state.accounts.length} Users • ${state.vendors.length} Stores • ${state.products.length} Products • ${state.orders.length} Orders`;
}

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

export function switchTab(target) {
  const buttons = document.querySelectorAll(".tab-btn");
  const panels = document.querySelectorAll(".tab-panel");
  buttons.forEach((b) => b.classList.toggle("active", b.getAttribute("data-tab") === target));
  panels.forEach((p) => {
    const match = p.id === `tab-${target}`;
    p.classList.toggle("hidden", !match);
    p.classList.toggle("active", match);
  });
}

function initTabs() {
  document.querySelectorAll(".tab-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      switchTab(btn.getAttribute("data-tab"));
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
      // try next
    }
  }
  throw new Error(
    "Firebase Web configuration not found. Ensure FIREBASE_WEB_API_KEY and FIREBASE_WEB_APP_ID are set in GitHub Actions secrets or host on Firebase Hosting."
  );
}

async function verifyIsAuthorizedAdmin(user) {
  if (!user) return false;
  const emailLower = (user.email || "").trim().toLowerCase();
  if (emailLower && user.emailVerified && ADMIN_EMAILS.has(emailLower)) {
    state.isPrimaryAdmin = true;
    return true;
  }
  state.isPrimaryAdmin = false;
  if (emailLower && user.emailVerified) {
    try {
      const reviewMarker = await getDoc(doc(state.db, "authorized_review_admins", emailLower));
      if (reviewMarker.exists()) return true;
    } catch (_) {
      // fall through to admins marker check
    }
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
  state.syncErrors = {};
  updateSyncErrorsBanner();
}

function watchCollection(name, onData) {
  const unsub = onSnapshot(
    collection(state.db, name),
    (snap) => {
      delete state.syncErrors[name];
      updateSyncErrorsBanner();
      const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      onData(rows);
      updateTabCountsAndHeader();
    },
    (err) => {
      state.syncErrors[name] = err.code || err.message;
      updateSyncErrorsBanner();
    }
  );
  state.unsubscribers.push(unsub);
}

function watchSettingDoc(docId, onData) {
  const key = `app_settings/${docId}`;
  const unsub = onSnapshot(
    doc(state.db, "app_settings", docId),
    (snap) => {
      delete state.syncErrors[key];
      updateSyncErrorsBanner();
      onData(snap.exists() ? snap.data() : null);
    },
    (err) => {
      state.syncErrors[key] = err.code || err.message;
      updateSyncErrorsBanner();
    }
  );
  state.unsubscribers.push(unsub);
}

function startRealtimeSubscriptions() {
  detachListeners();
  els.syncStatusPill.classList.remove("hidden");

  // All 15 live Firestore collections (subscribed directly without fragile orderBy filters)
  watchCollection("orders", (rows) => {
    state.orders = sortByCreatedDesc(rows);
    renderOverview();
    renderOrders();
  });

  watchCollection("vendors", (rows) => {
    state.vendors = sortByCreatedDesc(rows);
    renderOverview();
    renderVendors();
    populateProductFormOptions();
  });

  watchCollection("accounts", (rows) => {
    state.accounts = sortByCreatedDesc(rows);
    renderOverview();
    renderUsers();
    renderPartners();
    renderFlaggedUsers();
  });

  watchCollection("partner_presence", (rows) => {
    state.partnerPresences = rows;
    renderPartners();
  });

  watchCollection("products", (rows) => {
    state.products = sortByCreatedDesc(rows);
    renderOverview();
    renderProducts();
  });

  watchCollection("catalog_categories", (rows) => {
    state.categories = [...rows].sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0));
    renderCatalogAndBanners();
    populateProductFormOptions();
  });

  watchCollection("catalog_subcategories", (rows) => {
    state.subCategories = [...rows].sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0));
    renderCatalogAndBanners();
    populateProductFormOptions();
  });

  watchCollection("app_banners", (rows) => {
    state.banners = [...rows].sort((a, b) => Number(a.sortOrder || 0) - Number(b.sortOrder || 0));
    renderCatalogAndBanners();
  });

  watchCollection("coupons", (rows) => {
    state.coupons = sortByCreatedDesc(rows);
    renderCoupons();
  });

  watchCollection("withdrawals", (rows) => {
    state.withdrawals = sortByCreatedDesc(rows);
    renderOverview();
    renderWithdrawals();
  });

  watchCollection("transactions", (rows) => {
    state.transactions = sortByCreatedDesc(rows);
    renderTransactions();
  });

  watchCollection("payment_logs", (rows) => {
    state.paymentLogs = sortByCreatedDesc(rows);
    renderPaymentLogs();
  });

  watchCollection("support_tickets", (rows) => {
    state.tickets = sortByCreatedDesc(rows);
    renderOverview();
    renderSupportTickets();
  });

  watchCollection("referrals", (rows) => {
    state.referrals = sortByCreatedDesc(rows);
    renderReferrals();
  });

  watchCollection("commission_audit_logs", (rows) => {
    state.commissionAuditLogs = sortByCreatedDesc(rows);
    renderAuditLogs();
  });

  watchCollection("admin_audit_logs", (rows) => {
    state.adminAuditLogs = sortByCreatedDesc(rows);
    renderAuditLogs();
  });

  // All 11 app_settings documents
  watchSettingDoc("delivery_settings", (data) => {
    state.deliverySettings = data;
    populateDeliverySettingsForm();
  });
  watchSettingDoc("cancellation_policy", (data) => {
    state.cancellationPolicy = data;
    populateCancellationPolicyForm();
  });
  watchSettingDoc("payment_gateways_public", (data) => {
    state.paymentGatewayPublic = data;
    populatePaymentGatewayForm();
  });
  watchSettingDoc("vendor_commission_config", (data) => {
    state.vendorCommissionConfig = data;
    populateVendorCommissionForm();
  });
  watchSettingDoc("commission_engine", (data) => {
    state.commissionEngine = data;
    populateCommissionEngineForm();
  });
  watchSettingDoc("partner_payout_config", (data) => {
    state.partnerPayoutConfig = data;
    populatePartnerPayoutForm();
  });
  watchSettingDoc("customer_filters", (data) => {
    state.customerFilters = data;
    populateCustomerFiltersForm();
  });
  watchSettingDoc("refer_earn", (data) => {
    state.referEarn = data;
    populateReferEarnForm();
  });
  watchSettingDoc("maps_config", (data) => {
    state.mapsConfig = data;
    populateMapsConfigForm();
  });
  watchSettingDoc("legal", (data) => {
    state.legal = data;
    populateLegalForm();
  });
  watchSettingDoc("app_release", (data) => {
    state.appRelease = data;
    populateAppReleaseForm();
  });
  watchSettingDoc("banner_settings", (data) => {
    state.bannerSettings = data;
    populateBannerSettingsForm();
  });
  watchSettingDoc("whatsapp_auth_config", (data) => {
    state.whatsAppAuthConfig = data;
    populateWhatsAppAuthForm();
  });

  if (state.isPrimaryAdmin) {
    watchCollection("authorized_review_admins", (rows) => {
      state.authorizedReviewAdmins = sortByCreatedDesc(rows);
      renderAuthorizedReviewAdmins();
    });
  } else {
    state.authorizedReviewAdmins = [];
    renderAuthorizedReviewAdmins();
  }
}

function bindFilterInputs() {
  const bindings = [
    ["orderSearchInput", "input", renderOrders],
    ["orderStatusFilter", "change", renderOrders],
    ["vendorSearchInput", "input", renderVendors],
    ["vendorStatusFilter", "change", renderVendors],
    ["userSearchInput", "input", renderUsers],
    ["userRoleFilter", "change", renderUsers],
    ["partnerSearchInput", "input", renderPartners],
    ["partnerStatusFilter", "change", renderPartners],
    ["productSearchInput", "input", renderProducts],
    ["productStatusFilter", "change", renderProducts],
    ["txTypeFilter", "change", renderTransactions],
  ];
  bindings.forEach(([id, event, fn]) => {
    const el = document.getElementById(id);
    if (el) el.addEventListener(event, fn);
  });

  if (els.refreshAllBtn) {
    els.refreshAllBtn.addEventListener("click", () => {
      startRealtimeSubscriptions();
      showToast("Re-synced all live Firestore collections & settings.");
    });
  }
}

async function bootstrap() {
  initTheme();
  initTabs();
  bindFilterInputs();
  bindAllForms();
  populateProductFormOptions();

  try {
    const firebaseConfig = await loadFirebaseWebConfig();
    const app = initializeApp(firebaseConfig);
    state.auth = getAuth(app);
    state.db = getFirestore(app, DATABASE_ID);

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
        els.syncStatusPill.classList.add("hidden");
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
          `Access denied for ${user.email || "this account"}. Please sign in with an authorized Aaharee Admin Google account.`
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
