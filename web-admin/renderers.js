import {
  collection,
  doc,
  getDocs,
  updateDoc,
  deleteDoc,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

import {
  state,
  clearElement,
  createEl,
  formatInr,
  formatTs,
  tsMillis,
  showToast,
  switchTab,
} from "./app.js";
import { startEditProduct } from "./forms.js";

function isAccountBlockedNow(acc) {
  if (acc.blocked) return true;
  const ms = tsMillis(acc.blockedUntil);
  return ms > Date.now();
}

export function getFlaggedAccounts() {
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

function getVal(id) {
  const el = document.getElementById(id);
  return el ? el.value.trim().toLowerCase() : "";
}

function makeActionBtn(label, className, onClick) {
  const btn = createEl("button", className, label);
  btn.type = "button";
  btn.addEventListener("click", onClick);
  return btn;
}

// 1. OVERVIEW
export function renderOverview() {
  const kpiGrid = document.getElementById("kpiGrid");
  const recentList = document.getElementById("recentOrdersList");
  const alertsList = document.getElementById("pendingAlertsList");
  if (!kpiGrid || !recentList || !alertsList) return;

  clearElement(kpiGrid);
  const activeOrders = state.orders.filter((o) => !["DELIVERED", "CANCELLED", "REFUNDED"].includes(o.status));
  const grossVolume = state.orders
    .filter((o) => o.status !== "CANCELLED" && o.status !== "REFUNDED")
    .reduce((sum, o) => sum + Number(o.totalAmount || 0), 0);
  const pendingVendors = state.vendors.filter((v) => !v.approved && !v.blocked).length;
  const pendingProducts = state.products.filter((p) => !p.approved || p.pendingMenuReview).length;
  const pendingUsers = state.accounts.filter((a) => !a.approved && !a.blocked).length;
  const pendingWithdrawals = state.withdrawals.filter((w) => w.status === "PENDING").length;
  const flaggedCount = getFlaggedAccounts().length;
  const openTickets = state.tickets.filter((t) => t.status === "OPEN").length;

  const kpis = [
    ["Total Orders", state.orders.length],
    ["Active Orders", activeOrders.length],
    ["Gross Volume", formatInr(grossVolume)],
    ["Total Users", state.accounts.length],
    ["Total Stores", state.vendors.length],
    ["Total Products", state.products.length],
    ["Pending Payouts", pendingWithdrawals],
    ["Open Tickets", openTickets],
  ];

  kpis.forEach(([label, value]) => {
    const card = createEl("div", "kpi-card");
    card.appendChild(createEl("div", "kpi-label", label));
    card.appendChild(createEl("div", "kpi-value", value));
    kpiGrid.appendChild(card);
  });

  clearElement(alertsList);
  const alertRows = [
    ["Pending Vendor Approvals", pendingVendors, "vendors"],
    ["Pending User / Partner Approvals", pendingUsers, "users"],
    ["Products Awaiting Review", pendingProducts, "products"],
    ["Flagged / Blocked Customers", flaggedCount, "flagged"],
    ["Pending Withdrawal Payouts", pendingWithdrawals, "ledger"],
    ["Open Support Tickets", openTickets, "support"],
  ];

  alertRows.forEach(([title, count, tabKey]) => {
    const row = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", title));
    hdr.appendChild(createEl("span", count > 0 ? "badge badge-warning" : "badge badge-success", count > 0 ? `${count} pending` : "All clear"));
    row.appendChild(hdr);
    const actions = createEl("div", "actions-row");
    actions.appendChild(makeActionBtn("Open Section", "btn btn-outline btn-sm", () => switchTab(tabKey)));
    row.appendChild(actions);
    alertsList.appendChild(row);
  });

  clearElement(recentList);
  const recent = state.orders.slice(0, 6);
  if (recent.length === 0) {
    recentList.appendChild(createEl("p", "muted", "No orders placed yet."));
    return;
  }
  recent.forEach((order) => {
    const row = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `#${order.id.slice(-6)} • ${order.vendorName || "Shop"} → ${order.customerName || "Customer"}`));
    hdr.appendChild(createEl("span", "badge", order.status || "PLACED"));
    row.appendChild(hdr);
    row.appendChild(
      createEl("div", "item-meta", `${formatInr(order.totalAmount)} • ${order.paymentMethod || "ONLINE"} • ${formatTs(order.createdAt)}`)
    );
    recentList.appendChild(row);
  });
}

// 2. ORDERS
export function renderOrders() {
  const container = document.getElementById("ordersList");
  if (!container) return;
  clearElement(container);

  const q = getVal("orderSearchInput");
  const filter = document.getElementById("orderStatusFilter")?.value || "ALL";
  const filtered = state.orders.filter((o) => {
    if (filter !== "ALL" && o.status !== filter) return false;
    if (!q) return true;
    const hay = `${o.id} ${o.vendorName || ""} ${o.customerName || ""} ${o.customerPhone || ""} ${o.pinCode || ""}`.toLowerCase();
    return hay.includes(q);
  });

  if (filtered.length === 0) {
    container.appendChild(createEl("p", "muted", "No matching orders."));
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

    const itemsSummary = Array.isArray(order.items)
      ? order.items.map((it) => `${it.quantity || 1}x ${it.name || it.productName || "Item"}`).join(", ")
      : "";

    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `Total ${formatInr(order.totalAmount)} (${order.paymentMethod || "ONLINE"} / ${order.paymentStatus || "-"}) • Platform Fee ${formatInr(order.platformFee)} • GST ${formatInr(order.orderGstAmount)} • PIN ${order.pinCode || "-"}`
      )
    );
    if (itemsSummary) card.appendChild(createEl("div", "item-meta", `Items: ${itemsSummary}`));
    card.appendChild(createEl("div", "item-meta", `Address: ${order.deliveryAddress || "-"} • Rider: ${order.partnerName || "Unassigned"} • ${formatTs(order.createdAt)}`));

    const actions = createEl("div", "actions-row");
    const statusSelect = createEl("select", "input select-sm");
    ["PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP", "DRIVER_ASSIGNED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"].forEach((st) => {
      const opt = createEl("option", "", st);
      opt.value = st;
      if (order.status === st) opt.selected = true;
      statusSelect.appendChild(opt);
    });
    actions.appendChild(statusSelect);
    actions.appendChild(
      makeActionBtn("Update Status", "btn btn-primary btn-sm", async () => {
        try {
          const next = statusSelect.value;
          const payload = { status: next, updatedAt: serverTimestamp() };
          if (next === "DELIVERED") {
            payload.otpVerified = true;
            if (order.paymentMethod === "COD") {
              payload.codCollected = true;
              payload.paymentStatus = "PAID";
            }
          }
          await updateDoc(doc(state.db, "orders", order.id), payload);
          showToast(`Order #${order.id.slice(-6)} updated to ${next}.`);
        } catch (err) {
          showToast(`Failed: ${err.message}`);
        }
      })
    );

    if (order.status !== "REFUNDED") {
      actions.appendChild(
        makeActionBtn("Issue Refund", "btn btn-danger btn-sm", async () => {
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
        })
      );
    }

    card.appendChild(actions);
    container.appendChild(card);
  });
}

// 3. VENDORS
export function renderVendors() {
  const container = document.getElementById("vendorsList");
  if (!container) return;
  clearElement(container);

  const q = getVal("vendorSearchInput");
  const filter = document.getElementById("vendorStatusFilter")?.value || "ALL";
  const filtered = state.vendors.filter((v) => {
    if (filter === "PENDING" && (v.approved || v.blocked)) return false;
    if (filter === "APPROVED" && (!v.approved || v.blocked)) return false;
    if (filter === "SUSPENDED" && !v.blocked) return false;
    if (!q) return true;
    const hay = `${v.shopName || ""} ${v.category || ""} ${v.pinCode || ""} ${v.locality || ""}`.toLowerCase();
    return hay.includes(q);
  });

  if (filtered.length === 0) {
    container.appendChild(createEl("p", "muted", "No matching vendors."));
    return;
  }

  filtered.forEach((v) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${v.shopName || "Store"} (${v.category || "FOOD"})`));
    const badges = createEl("div", "badge-row");
    const statusText = v.blocked ? "SUSPENDED" : v.approved ? "APPROVED" : "PENDING APPROVAL";
    const statusCls = v.blocked ? "badge badge-danger" : v.approved ? "badge badge-success" : "badge badge-warning";
    badges.appendChild(createEl("span", statusCls, statusText));
    badges.appendChild(createEl("span", v.active ? "badge badge-info" : "badge", v.active ? "OPEN" : "CLOSED"));
    hdr.appendChild(badges);
    card.appendChild(hdr);

    const storeOrders = state.orders.filter((o) => o.vendorId === v.id).length;
    const storeProducts = state.products.filter((p) => p.vendorId === v.id).length;
    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `${v.locality || "-"} • PIN ${v.pinCode || "-"} • Rating ${Number(v.rating || 0).toFixed(1)} (${v.ratingCount || 0}) • ${storeProducts} items • ${storeOrders} orders • Commission ${v.commissionRate ?? 12}%`
      )
    );

    const actions = createEl("div", "actions-row");
    if (!v.approved || v.blocked) {
      actions.appendChild(
        makeActionBtn("Approve & Activate", "btn btn-primary btn-sm", async () => {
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
        })
      );
    }

    actions.appendChild(
      makeActionBtn(v.active ? "Force Close" : "Force Open", "btn btn-outline btn-sm", async () => {
        try {
          const nextActive = !v.active;
          await updateDoc(doc(state.db, "vendors", v.id), {
            active: nextActive,
            adminStatusOverride: nextActive ? "FORCE_OPEN" : "FORCE_CLOSED",
            updatedAt: serverTimestamp(),
          });
          showToast(`${v.shopName} is now ${nextActive ? "OPEN" : "CLOSED"}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );

    const commInput = createEl("input", "input inline-num");
    commInput.type = "number";
    commInput.step = "0.5";
    commInput.min = "0";
    commInput.max = "60";
    commInput.value = v.commissionRate ?? 12;
    commInput.title = "Commission %";
    actions.appendChild(commInput);
    actions.appendChild(
      makeActionBtn("Set Comm %", "btn btn-outline btn-sm", async () => {
        try {
          const rate = Math.max(0, Math.min(60, Number(commInput.value || 0)));
          await updateDoc(doc(state.db, "vendors", v.id), {
            commissionRate: rate,
            useGlobalCommission: false,
            updatedAt: serverTimestamp(),
          });
          showToast(`Commission for ${v.shopName} set to ${rate}%.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );

    if (!v.blocked) {
      actions.appendChild(
        makeActionBtn("Suspend", "btn btn-danger btn-sm", async () => {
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
        })
      );
    }

    card.appendChild(actions);
    container.appendChild(card);
  });
}

// 4. ALL USERS & APPROVALS
export function renderUsers() {
  const container = document.getElementById("usersList");
  if (!container) return;
  clearElement(container);

  const q = getVal("userSearchInput");
  const filter = document.getElementById("userRoleFilter")?.value || "ALL";
  const filtered = state.accounts.filter((a) => {
    if (filter === "PENDING" && (a.approved || a.blocked)) return false;
    if (["CUSTOMER", "VENDOR", "PARTNER"].includes(filter) && a.role !== filter) return false;
    if (!q) return true;
    const hay = `${a.fullName || ""} ${a.username || ""} ${a.phone || ""} ${a.email || ""} ${a.pinCode || ""}`.toLowerCase();
    return hay.includes(q);
  });

  if (filtered.length === 0) {
    container.appendChild(createEl("p", "muted", "No matching user accounts."));
    return;
  }

  filtered.forEach((acc) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${acc.fullName || acc.username} (@${acc.username || "-"})`));
    const badges = createEl("div", "badge-row");
    badges.appendChild(createEl("span", "badge badge-info", acc.role || "CUSTOMER"));
    badges.appendChild(
      createEl(
        "span",
        acc.blocked ? "badge badge-danger" : acc.approved ? "badge badge-success" : "badge badge-warning",
        acc.blocked ? "BLOCKED" : acc.approved ? "APPROVED" : "PENDING"
      )
    );
    hdr.appendChild(badges);
    card.appendChild(hdr);

    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `Phone: ${acc.phone || "-"} • PIN: ${acc.pinCode || "-"} • Wallet: ${formatInr(acc.walletBalance)} • Referral: ${acc.referralCode || "-"} • Joined: ${formatTs(acc.createdAt)}`
      )
    );

    const actions = createEl("div", "actions-row");
    if (!acc.approved) {
      actions.appendChild(
        makeActionBtn("Approve Account", "btn btn-primary btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "accounts", acc.id), {
              approved: true,
              blocked: false,
              updatedAt: serverTimestamp(),
            });
            showToast(`Approved ${acc.fullName || acc.username}.`);
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
    }

    actions.appendChild(
      makeActionBtn(acc.blocked ? "Unblock" : "Block", acc.blocked ? "btn btn-outline btn-sm" : "btn btn-danger btn-sm", async () => {
        try {
          await updateDoc(doc(state.db, "accounts", acc.id), {
            blocked: !acc.blocked,
            updatedAt: serverTimestamp(),
          });
          showToast(`${acc.fullName || acc.username} ${acc.blocked ? "unblocked" : "blocked"}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );

    const walletInput = createEl("input", "input inline-num");
    walletInput.type = "number";
    walletInput.step = "10";
    walletInput.min = "0";
    walletInput.value = Number(acc.walletBalance || 0);
    walletInput.title = "Wallet Balance (₹)";
    actions.appendChild(walletInput);
    actions.appendChild(
      makeActionBtn("Set Wallet", "btn btn-outline btn-sm", async () => {
        try {
          const val = Math.max(0, Math.min(1000000, Number(walletInput.value || 0)));
          await updateDoc(doc(state.db, "accounts", acc.id), {
            walletBalance: val,
            updatedAt: serverTimestamp(),
          });
          showToast(`Wallet updated to ${formatInr(val)}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );

    card.appendChild(actions);
    container.appendChild(card);
  });
}

// 5. DELIVERY PARTNERS & LIVE PRESENCE
export function renderPartners() {
  const container = document.getElementById("partnersList");
  if (!container) return;
  clearElement(container);

  const presenceMap = new Map(state.partnerPresences.map((p) => [p.accountId || p.id, p]));
  const q = getVal("partnerSearchInput");
  const filter = document.getElementById("partnerStatusFilter")?.value || "ALL";

  const partners = state.accounts.filter((a) => {
    if (a.role !== "PARTNER") return false;
    const pres = presenceMap.get(a.id);
    const isOnline = pres ? pres.online === true : a.online === true;
    const kycDone = a.kycIdVerified && a.kycLicenseVerified && a.kycBankVerified;
    if (filter === "ONLINE" && !isOnline) return false;
    if (filter === "PENDING" && a.approved) return false;
    if (filter === "KYC_INCOMPLETE" && kycDone) return false;
    if (!q) return true;
    const hay = `${a.fullName || ""} ${a.phone || ""} ${a.pinCode || ""} ${a.vehicleNumber || ""}`.toLowerCase();
    return hay.includes(q);
  });

  if (partners.length === 0) {
    container.appendChild(createEl("p", "muted", "No matching delivery partners."));
    return;
  }

  partners.forEach((p) => {
    const pres = presenceMap.get(p.id);
    const isOnline = pres ? pres.online === true : p.online === true;
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${p.fullName || p.username} (${p.vehicleType || "Bike"} • ${p.vehicleNumber || "-"})`));
    const badges = createEl("div", "badge-row");
    badges.appendChild(createEl("span", isOnline ? "badge badge-success" : "badge", isOnline ? "ONLINE" : "OFFLINE"));
    badges.appendChild(createEl("span", p.approved ? "badge badge-info" : "badge badge-warning", p.approved ? "APPROVED" : "PENDING"));
    hdr.appendChild(badges);
    card.appendChild(hdr);

    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `Phone: ${p.phone || "-"} • Zone PIN: ${p.preferredZonePin || p.pinCode || "-"} • Deliveries: ${p.totalDeliveries || 0} • COD Float: ${formatInr(p.codFloatBalance)} • Wallet: ${formatInr(p.walletBalance)}`
      )
    );
    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `KYC: ID ${p.kycIdVerified ? "✓" : "✗"} • License ${p.kycLicenseVerified ? "✓" : "✗"} • Bank ${p.kycBankVerified ? "✓" : "✗"}`
      )
    );

    const actions = createEl("div", "actions-row");
    if (!p.approved) {
      actions.appendChild(
        makeActionBtn("Approve Partner", "btn btn-primary btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "accounts", p.id), { approved: true, blocked: false, updatedAt: serverTimestamp() });
            showToast(`Approved partner ${p.fullName}.`);
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
    }

    if (!(p.kycIdVerified && p.kycLicenseVerified && p.kycBankVerified)) {
      actions.appendChild(
        makeActionBtn("Verify Full KYC", "btn btn-outline btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "accounts", p.id), {
              kycIdVerified: true,
              kycLicenseVerified: true,
              kycBankVerified: true,
              updatedAt: serverTimestamp(),
            });
            showToast(`KYC verified for ${p.fullName}.`);
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
    }

    if (Number(p.codFloatBalance || 0) > 0) {
      actions.appendChild(
        makeActionBtn("Settle COD Float (₹0)", "btn btn-outline btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "accounts", p.id), { codFloatBalance: 0, updatedAt: serverTimestamp() });
            showToast(`COD float cleared for ${p.fullName}.`);
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
    }

    card.appendChild(actions);
    container.appendChild(card);
  });
}

// 6. PRODUCT QUEUE
export function renderProducts() {
  const container = document.getElementById("productsList");
  if (!container) return;
  clearElement(container);

  const q = getVal("productSearchInput");
  const filter = document.getElementById("productStatusFilter")?.value || "ALL";
  const filtered = state.products.filter((p) => {
    if (filter === "PENDING" && p.approved && !p.pendingMenuReview) return false;
    if (filter === "APPROVED" && !p.approved) return false;
    if (filter === "UNAVAILABLE" && p.available) return false;
    if (!q) return true;
    const hay = `${p.name || ""} ${p.vendorName || ""} ${p.category || ""} ${p.subCategory || ""}`.toLowerCase();
    return hay.includes(q);
  });

  if (filtered.length === 0) {
    container.appendChild(createEl("p", "muted", "No matching products."));
    return;
  }

  filtered.forEach((p) => {
    const card = createEl("div", "item-card");
    const topRow = createEl("div", "product-card-top");

    if (typeof p.imageData === "string" && (p.imageData.startsWith("data:image/") || p.imageData.startsWith("https://"))) {
      const thumb = createEl("img", "product-thumb");
      thumb.src = p.imageData;
      thumb.alt = p.name || "Product image";
      topRow.appendChild(thumb);
    }

    const body = createEl("div", "product-card-body");
    const hdr = createEl("div", "item-header");
    const priceSuffix =
      p.mrpPrice && Number(p.mrpPrice) > Number(p.price || 0)
        ? ` (MRP ${formatInr(p.mrpPrice)}${p.discountPercent ? ` • ${p.discountPercent}% OFF` : ""})`
        : "";
    hdr.appendChild(createEl("span", "item-title", `${p.name} — ${formatInr(p.price)}${priceSuffix} / ${p.unit || "unit"}`));
    const badges = createEl("div", "badge-row");
    badges.appendChild(createEl("span", p.approved ? "badge badge-success" : "badge badge-warning", p.approved ? "APPROVED" : "PENDING"));
    if (p.pendingMenuReview) badges.appendChild(createEl("span", "badge badge-warning", "MENU EDIT REVIEW"));
    if (p.offerTag) badges.appendChild(createEl("span", "badge badge-info", p.offerTag));
    badges.appendChild(createEl("span", p.available ? "badge badge-info" : "badge badge-danger", p.available ? "IN STOCK" : "OUT OF STOCK"));
    hdr.appendChild(badges);
    body.appendChild(hdr);

    const stockMeta = p.stockQty !== undefined && p.stockQty !== null ? ` • Stock: ${p.stockQty}` : "";
    body.appendChild(
      createEl(
        "div",
        "item-meta",
        `Store: ${p.vendorName || "-"} • Category: ${p.category || "-"}${p.subCategory ? ` / ${p.subCategory}` : ""} • Food Type: ${p.foodType || "-"}${stockMeta} • Rating: ${Number(p.rating || 0).toFixed(1)}`
      )
    );
    if (p.description) {
      body.appendChild(createEl("div", "item-meta", p.description));
    }
    if (p.pendingChangeSummary) {
      body.appendChild(createEl("div", "item-meta", `Pending Edit: ${p.pendingChangeSummary}`));
    }
    topRow.appendChild(body);
    card.appendChild(topRow);

    const actions = createEl("div", "actions-row");
    if (!p.approved || p.pendingMenuReview) {
      actions.appendChild(
        makeActionBtn("Approve Product", "btn btn-primary btn-sm", async () => {
          try {
            const updates = { approved: true, pendingMenuReview: false, pendingChangeSummary: null, updatedAt: serverTimestamp() };
            if (p.pendingName) {
              updates.name = p.pendingName;
              updates.pendingName = null;
            }
            if (p.pendingPrice && Number(p.pendingPrice) > 0) {
              updates.price = Number(p.pendingPrice);
              updates.pendingPrice = null;
            }
            await updateDoc(doc(state.db, "products", p.id), updates);
            showToast(`Approved ${p.name}.`);
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
    }

    actions.appendChild(
      makeActionBtn("Edit Product", "btn btn-outline btn-sm", () => {
        startEditProduct(p);
      })
    );

    actions.appendChild(
      makeActionBtn(p.available ? "Mark Out of Stock" : "Mark In Stock", "btn btn-outline btn-sm", async () => {
        try {
          await updateDoc(doc(state.db, "products", p.id), { available: !p.available, updatedAt: serverTimestamp() });
          showToast(`Updated stock status for ${p.name}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );

    actions.appendChild(
      makeActionBtn("Delete", "btn btn-danger btn-sm", async () => {
        try {
          await deleteDoc(doc(state.db, "products", p.id));
          showToast(`Deleted ${p.name}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );

    card.appendChild(actions);
    container.appendChild(card);
  });
}

// 7. CATEGORIES, SUB-CATEGORIES & BANNERS
export function renderCatalogAndBanners() {
  const parentSelect = document.getElementById("subParentCategory");
  if (parentSelect) {
    const prev = parentSelect.value;
    clearElement(parentSelect);
    if (state.categories.length === 0) {
      const opt = createEl("option", "", "Create a category first");
      opt.value = "";
      parentSelect.appendChild(opt);
    } else {
      state.categories.forEach((c) => {
        const opt = createEl("option", "", `${c.name} (${c.code})`);
        opt.value = c.id;
        if (c.id === prev) opt.selected = true;
        parentSelect.appendChild(opt);
      });
    }
  }

  const catList = document.getElementById("categoriesList");
  if (catList) {
    clearElement(catList);
    if (state.categories.length === 0) {
      catList.appendChild(createEl("p", "muted", "No categories configured yet."));
    } else {
      state.categories.forEach((c) => {
        const card = createEl("div", "item-card");
        const hdr = createEl("div", "item-header");
        hdr.appendChild(createEl("span", "item-title", `${c.name} (${c.code})`));
        hdr.appendChild(createEl("span", c.active ? "badge badge-success" : "badge", c.active ? "ACTIVE" : "INACTIVE"));
        card.appendChild(hdr);
        card.appendChild(createEl("div", "item-meta", `Icon: ${c.iconName || "-"} • Sort Order: ${c.sortOrder ?? 0}`));
        const actions = createEl("div", "actions-row");
        actions.appendChild(
          makeActionBtn(c.active ? "Disable" : "Enable", "btn btn-outline btn-sm", async () => {
            try {
              await updateDoc(doc(state.db, "catalog_categories", c.id), { active: !c.active, updatedAt: serverTimestamp() });
              showToast(`Updated ${c.name}.`);
            } catch (err) {
              showToast(`Error: ${err.message}`);
            }
          })
        );
        actions.appendChild(
          makeActionBtn("Delete", "btn btn-danger btn-sm", async () => {
            try {
              await deleteDoc(doc(state.db, "catalog_categories", c.id));
              showToast(`Deleted ${c.name}.`);
            } catch (err) {
              showToast(`Error: ${err.message}`);
            }
          })
        );
        card.appendChild(actions);
        catList.appendChild(card);
      });
    }
  }

  const subList = document.getElementById("subCategoriesList");
  if (subList) {
    clearElement(subList);
    if (state.subCategories.length === 0) {
      subList.appendChild(createEl("p", "muted", "No sub-categories yet."));
    } else {
      state.subCategories.forEach((s) => {
        const card = createEl("div", "item-card");
        const hdr = createEl("div", "item-header");
        hdr.appendChild(createEl("span", "item-title", `${s.name} → ${s.categoryName || s.categoryCode}`));
        hdr.appendChild(createEl("span", s.active ? "badge badge-success" : "badge", s.active ? "ACTIVE" : "INACTIVE"));
        card.appendChild(hdr);
        const actions = createEl("div", "actions-row");
        actions.appendChild(
          makeActionBtn(s.active ? "Disable" : "Enable", "btn btn-outline btn-sm", async () => {
            try {
              await updateDoc(doc(state.db, "catalog_subcategories", s.id), { active: !s.active, updatedAt: serverTimestamp() });
              showToast(`Updated ${s.name}.`);
            } catch (err) {
              showToast(`Error: ${err.message}`);
            }
          })
        );
        actions.appendChild(
          makeActionBtn("Delete", "btn btn-danger btn-sm", async () => {
            try {
              await deleteDoc(doc(state.db, "catalog_subcategories", s.id));
              showToast(`Deleted ${s.name}.`);
            } catch (err) {
              showToast(`Error: ${err.message}`);
            }
          })
        );
        card.appendChild(actions);
        subList.appendChild(card);
      });
    }
  }

  const banList = document.getElementById("bannersList");
  if (banList) {
    clearElement(banList);
    if (state.banners.length === 0) {
      banList.appendChild(createEl("p", "muted", "No promotional banners yet."));
    } else {
      state.banners.forEach((b) => {
        const card = createEl("div", "item-card");
        const hdr = createEl("div", "item-header");
        hdr.appendChild(createEl("span", "item-title", b.title || "Banner"));
        hdr.appendChild(createEl("span", b.active ? "badge badge-success" : "badge", b.active ? "ACTIVE" : "HIDDEN"));
        card.appendChild(hdr);
        card.appendChild(
          createEl("div", "item-meta", `${b.subtitle || "-"} • Badge: ${b.badgeText || "-"} • Order #${b.sortOrder ?? 1}`)
        );
        const actions = createEl("div", "actions-row");
        actions.appendChild(
          makeActionBtn(b.active ? "Hide" : "Activate", "btn btn-outline btn-sm", async () => {
            try {
              await updateDoc(doc(state.db, "app_banners", b.id), { active: !b.active, updatedAt: serverTimestamp() });
              showToast("Banner updated.");
            } catch (err) {
              showToast(`Error: ${err.message}`);
            }
          })
        );
        actions.appendChild(
          makeActionBtn("Delete", "btn btn-danger btn-sm", async () => {
            try {
              await deleteDoc(doc(state.db, "app_banners", b.id));
              showToast("Banner deleted.");
            } catch (err) {
              showToast(`Error: ${err.message}`);
            }
          })
        );
        card.appendChild(actions);
        banList.appendChild(card);
      });
    }
  }
}

// 8. COUPONS
export function renderCoupons() {
  const container = document.getElementById("couponsList");
  if (!container) return;
  clearElement(container);
  if (state.coupons.length === 0) {
    container.appendChild(createEl("p", "muted", "No coupons created yet."));
    return;
  }

  state.coupons.forEach((c) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${c.code} — ${c.title || "Offer"}`));
    hdr.appendChild(createEl("span", c.active ? "badge badge-success" : "badge", c.active ? "ACTIVE" : "PAUSED"));
    card.appendChild(hdr);
    const valDesc =
      c.discountType === "PERCENTAGE"
        ? `${c.discountValue}% off (up to ${formatInr(c.maxDiscountAmount)})`
        : c.discountType === "FREE_DELIVERY"
        ? "Free Delivery"
        : `Flat ${formatInr(c.discountValue)} off`;
    const pins = Array.isArray(c.targetPinCodes) && c.targetPinCodes.length > 0 ? c.targetPinCodes.join(", ") : "All Locations";
    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `${valDesc} • Min Order ${formatInr(c.minOrderAmount)} • Used ${c.usedCount || 0}/${c.usageLimit || "∞"} • PINs: ${pins}`
      )
    );
    const actions = createEl("div", "actions-row");
    actions.appendChild(
      makeActionBtn(c.active ? "Pause" : "Activate", "btn btn-outline btn-sm", async () => {
        try {
          await updateDoc(doc(state.db, "coupons", c.id), { active: !c.active, updatedAt: serverTimestamp() });
          showToast(`Coupon ${c.code} updated.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );
    actions.appendChild(
      makeActionBtn("Delete", "btn btn-danger btn-sm", async () => {
        try {
          await deleteDoc(doc(state.db, "coupons", c.id));
          showToast(`Deleted coupon ${c.code}.`);
        } catch (err) {
          showToast(`Error: ${err.message}`);
        }
      })
    );
    card.appendChild(actions);
    container.appendChild(card);
  });
}

// 9. FLAGGED USERS
export function renderFlaggedUsers() {
  const container = document.getElementById("flaggedUsersList");
  if (!container) return;
  clearElement(container);

  const flagged = getFlaggedAccounts();
  if (flagged.length === 0) {
    container.appendChild(createEl("p", "muted", "No flagged or cooldown-blocked customers right now."));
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

    actions.appendChild(
      makeActionBtn("Reset & Unblock", "btn btn-primary btn-sm", async () => {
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
      })
    );

    if (acc.codDisabled) {
      actions.appendChild(
        makeActionBtn("Re-enable COD", "btn btn-outline btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "accounts", acc.id), { codDisabled: false, updatedAt: serverTimestamp() });
            showToast("COD re-enabled.");
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
    }

    actions.appendChild(
      makeActionBtn("View Cancel Logs", "btn btn-outline btn-sm", async () => {
        try {
          const snap = await getDocs(collection(state.db, "accounts", acc.id, "cancellationLogs"));
          clearElement(logsBox);
          if (snap.empty) {
            logsBox.textContent = "No cancellation logs recorded.";
            return;
          }
          const sorted = snap.docs
            .map((d) => d.data())
            .sort((a, b) => tsMillis(b.timestamp) - tsMillis(a.timestamp))
            .slice(0, 8);
          sorted.forEach((log) => {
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
      })
    );

    if (!acc.blocked) {
      actions.appendChild(
        makeActionBtn("Suspend Permanently", "btn btn-danger btn-sm", async () => {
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
        })
      );
    }

    card.appendChild(actions);
    card.appendChild(logsBox);
    container.appendChild(card);
  });
}

// 11. PAYMENT GATEWAY LOGS
export function renderPaymentLogs() {
  const container = document.getElementById("paymentLogsList");
  if (!container) return;
  clearElement(container);
  if (state.paymentLogs.length === 0) {
    container.appendChild(createEl("p", "muted", "No payment gateway logs recorded yet."));
    return;
  }

  state.paymentLogs.slice(0, 50).forEach((log) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${log.gateway || "GATEWAY"} • ${formatInr(log.amount)} • Order #${String(log.orderId || "").slice(-6)}`));
    const cls = log.status === "CAPTURED" ? "badge badge-success" : log.status === "FAILED" ? "badge badge-danger" : "badge badge-warning";
    hdr.appendChild(createEl("span", cls, log.status || "PENDING"));
    card.appendChild(hdr);
    card.appendChild(
      createEl(
        "div",
        "item-meta",
        `Customer: ${log.customerName || "-"} • Store: ${log.vendorName || "-"} • Mode: ${log.mode || "-"} • Method: ${log.paymentMethod || "-"} • ${formatTs(log.createdAt)}`
      )
    );
    if (log.gatewayPaymentId || log.failureReason) {
      card.appendChild(
        createEl("div", "item-meta", `PayID: ${log.gatewayPaymentId || "-"}${log.failureReason ? ` • Error: ${log.failureReason}` : ""}`)
      );
    }
    container.appendChild(card);
  });
}

// 13. WITHDRAWALS, TRANSACTIONS & AUDIT LOGS
export function renderWithdrawals() {
  const container = document.getElementById("withdrawalsList");
  if (!container) return;
  clearElement(container);
  if (state.withdrawals.length === 0) {
    container.appendChild(createEl("p", "muted", "No withdrawal requests yet."));
    return;
  }

  state.withdrawals.forEach((w) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${w.requesterName || "Requester"} (${w.role || "-"}) — ${formatInr(w.amount)}`));
    const cls = w.status === "PAID" || w.status === "APPROVED" ? "badge badge-success" : w.status === "REJECTED" ? "badge badge-danger" : "badge badge-warning";
    hdr.appendChild(createEl("span", cls, w.status || "PENDING"));
    card.appendChild(hdr);
    card.appendChild(
      createEl("div", "item-meta", `Payout UPI/Bank: ${w.upiOrBank || "-"} • Requested: ${formatTs(w.createdAt)}${w.adminNote ? ` • Note: ${w.adminNote}` : ""}`)
    );

    if (w.status === "PENDING" || w.status === "PROCESSING" || w.status === "APPROVED") {
      const actions = createEl("div", "actions-row");
      actions.appendChild(
        makeActionBtn("Mark Paid", "btn btn-primary btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "withdrawals", w.id), {
              status: "PAID",
              adminNote: "Paid via Admin Web Portal",
              updatedAt: serverTimestamp(),
            });
            showToast(`Marked withdrawal (${formatInr(w.amount)}) PAID.`);
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
      actions.appendChild(
        makeActionBtn("Reject", "btn btn-danger btn-sm", async () => {
          try {
            await updateDoc(doc(state.db, "withdrawals", w.id), {
              status: "REJECTED",
              adminNote: "Rejected by Admin",
              updatedAt: serverTimestamp(),
            });
            showToast("Withdrawal rejected.");
          } catch (err) {
            showToast(`Error: ${err.message}`);
          }
        })
      );
      card.appendChild(actions);
    }
    container.appendChild(card);
  });
}

export function renderTransactions() {
  const container = document.getElementById("transactionsList");
  if (!container) return;
  clearElement(container);

  const filter = document.getElementById("txTypeFilter")?.value || "ALL";
  const filtered = filter === "ALL" ? state.transactions : state.transactions.filter((t) => t.type === filter);
  if (filtered.length === 0) {
    container.appendChild(createEl("p", "muted", "No ledger transactions yet."));
    return;
  }

  filtered.slice(0, 60).forEach((t) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${t.type || "TX"} — ${formatInr(t.amount)}`));
    hdr.appendChild(createEl("span", t.direction === "CREDIT" ? "badge badge-success" : "badge badge-warning", t.direction || "CREDIT"));
    card.appendChild(hdr);
    card.appendChild(createEl("div", "item-meta", `${t.description || "-"} • ${formatTs(t.createdAt)}`));
    container.appendChild(card);
  });
}

export function renderAuditLogs() {
  const container = document.getElementById("auditLogsList");
  if (!container) return;
  clearElement(container);

  const combined = [
    ...state.adminAuditLogs.map((l) => ({
      title: `[ADMIN] ${l.actionType || "ACTION"} • ${l.actorName || "Admin"}`,
      meta: `${l.summary || "-"} ${l.details ? `(${l.details})` : ""} • ${formatTs(l.createdAt)}`,
      ts: tsMillis(l.createdAt),
    })),
    ...state.commissionAuditLogs.map((l) => ({
      title: `[COMMISSION] ${l.scope || "GLOBAL"} • ${l.actorName || "Admin"}`,
      meta: `${l.previousSummary || ""} → ${l.newSummary || ""} • ${formatTs(l.createdAt)}`,
      ts: tsMillis(l.createdAt),
    })),
  ].sort((a, b) => b.ts - a.ts);

  if (combined.length === 0) {
    container.appendChild(createEl("p", "muted", "No audit logs recorded yet."));
    return;
  }

  combined.slice(0, 40).forEach((entry) => {
    const card = createEl("div", "item-card");
    card.appendChild(createEl("div", "item-title", entry.title));
    card.appendChild(createEl("div", "item-meta", entry.meta));
    container.appendChild(card);
  });
}

// 14. SUPPORT TICKETS & REFERRALS
export function renderSupportTickets() {
  const container = document.getElementById("supportTicketsList");
  if (!container) return;
  clearElement(container);
  if (state.tickets.length === 0) {
    container.appendChild(createEl("p", "muted", "No support tickets."));
    return;
  }

  state.tickets.forEach((t) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${t.subject || "Ticket"} (${t.userName || "-"} • ${t.userRole || "-"})`));
    hdr.appendChild(createEl("span", t.status === "RESOLVED" ? "badge badge-success" : "badge badge-warning", t.status || "OPEN"));
    card.appendChild(hdr);
    card.appendChild(createEl("div", "item-meta", `${t.message || ""} • ${formatTs(t.createdAt)}`));

    const replyInput = createEl("input", "input");
    replyInput.type = "text";
    replyInput.placeholder = "Type admin reply...";
    replyInput.value = t.adminReply || "";
    card.appendChild(replyInput);

    const actions = createEl("div", "actions-row");
    actions.appendChild(
      makeActionBtn("Send Reply & Resolve", "btn btn-primary btn-sm", async () => {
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
      })
    );
    card.appendChild(actions);
    container.appendChild(card);
  });
}

export function renderReferrals() {
  const container = document.getElementById("referralsList");
  if (!container) return;
  clearElement(container);
  if (state.referrals.length === 0) {
    container.appendChild(createEl("p", "muted", "No referrals recorded yet."));
    return;
  }

  state.referrals.slice(0, 40).forEach((r) => {
    const card = createEl("div", "item-card");
    const hdr = createEl("div", "item-header");
    hdr.appendChild(createEl("span", "item-title", `${r.refereeName || "New User"} used code ${r.codeUsed || "-"}`));
    hdr.appendChild(createEl("span", "badge badge-success", formatInr(r.rewardAmount)));
    card.appendChild(hdr);
    card.appendChild(createEl("div", "item-meta", `Recorded: ${formatTs(r.createdAt)}`));
    container.appendChild(card);
  });
}
