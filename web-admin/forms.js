import {
  doc,
  setDoc,
  deleteDoc,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

import { state, showToast, newDocId, clearElement, createEl, formatTs } from "./app.js";

function setVal(id, val) {
  const el = document.getElementById(id);
  if (el) el.value = val ?? "";
}

function setChk(id, val) {
  const el = document.getElementById(id);
  if (el) el.checked = Boolean(val);
}

function getNum(id, fallback = 0) {
  const el = document.getElementById(id);
  const n = Number(el?.value);
  return Number.isFinite(n) ? n : fallback;
}

function getStr(id, fallback = "") {
  const el = document.getElementById(id);
  return el ? el.value.trim() : fallback;
}

function getChk(id) {
  const el = document.getElementById(id);
  return Boolean(el?.checked);
}

// --- FORM POPULATORS ---
export function populateDeliverySettingsForm() {
  const s = state.deliverySettings || {};
  setVal("inputPlatformFee", s.platformFee ?? 5);
  setVal("inputDefaultPackagingCharge", s.defaultPackagingCharge ?? 0);
  setVal("inputOrderGst", s.orderGstPercent ?? 0);
  setVal("inputBaseDelivery", s.baseDeliveryCharge ?? 25);
  setVal("inputPerKm", s.perKmCharge ?? 8);
  setVal("inputFreeDelivery", s.freeDeliveryAmount ?? 499);
  setVal("inputGlobalMinOrder", s.globalMinOrderAmount ?? 149);
  setVal("inputDeliveryRadius", s.deliveryRadiusKm ?? 10);
  setVal("inputDispatchRadius", s.partnerDispatchRadiusKm ?? 5);
  setVal("inputOfferTimeout", s.offerTimeoutSeconds ?? 30);
  setChk("inputShopWiseMinOrder", s.enableShopWiseMinOrder === true);
  setChk("inputCodEnabled", s.codEnabled !== false);
}

export function populateCancellationPolicyForm() {
  const p = state.cancellationPolicy || {};
  setChk("inputCancelEnabled", p.enabled !== false);
  setChk("inputFreeBeforeAccept", p.freeBeforeVendorAccept !== false);
  setVal("inputAfterAcceptPct", p.afterAcceptPercent ?? 10);
  setVal("inputAfterPrepPct", p.afterPreparingPercent ?? 50);
  setVal("inputAfterReadyPct", p.afterReadyOrPickedUpPercent ?? 100);
  setVal("inputFlatMinFee", p.flatMinimumFee ?? 20);
  setVal("inputMaxPenaltyCap", p.maxPenaltyCap ?? 250);
  setChk("inputNotifyVendor", p.notifyVendorOnSuspiciousCancel !== false);
  setChk("inputNotifyRider", p.notifyRiderOnSuspiciousCancel !== false);
}

export function populatePaymentGatewayForm() {
  const g = state.paymentGatewayPublic || {};
  setChk("gwRzpEnabled", g.razorpayEnabled === true);
  setVal("gwRzpMode", g.razorpayMode || "SANDBOX");
  setVal("gwRzpKeyId", g.razorpayKeyId || "");
  setChk("gwPtmEnabled", g.paytmEnabled === true);
  setVal("gwPtmMode", g.paytmMode || "SANDBOX");
  setVal("gwPtmMid", g.paytmMerchantId || "");
  setVal("gwPtmWebsite", g.paytmWebsite || "WEBSTAGING");
  setVal("gwPtmIndustry", g.paytmIndustryType || "Retail");
  setVal("gwPrimary", g.primaryGateway || "RAZORPAY");
  setVal("gwBackendUrl", g.paymentBackendBaseUrl || "");
  setChk("gwAllowChoice", g.allowCustomerChoice !== false);
}

export function populateVendorCommissionForm() {
  const c = state.vendorCommissionConfig || {};
  setVal("vcModel", c.commissionModel || "PERCENTAGE");
  setVal("vcBase", c.calculationBase || "SUBTOTAL");
  setVal("vcPercent", c.defaultCommissionPercent ?? 15);
  setVal("vcFlatFee", c.defaultFlatFeePerOrder ?? 0);
  setVal("vcCycle", c.payoutCycle || "WEEKLY");
  setVal("vcMinPayout", c.minPayoutThreshold ?? 200);
  setVal("vcApplyMode", c.applyMode || "NEW_ONLY");
}

export function populateCommissionEngineForm() {
  const e = state.commissionEngine || {};
  setVal("ceFood", e.foodCommissionPercent ?? 18);
  setVal("ceBakery", e.bakeryCommissionPercent ?? 16);
  setVal("ceGrocery", e.groceryCommissionPercent ?? 10);
  setVal("ceVeg", e.vegetablesCommissionPercent ?? 8);
  setVal("ceGst", e.gstOnCommissionPercent ?? 18);
  setVal("ceTcs", e.tcsPercent ?? 1);
  setVal("ceVendorTds", e.vendorTdsPercent ?? 1);
  setVal("ceRiderTds", e.riderTdsPercent ?? 1);
  setVal("ceCodLimit", e.codLimitAmount ?? 5000);
}

export function populatePartnerPayoutForm() {
  const p = state.partnerPayoutConfig || {};
  setVal("ppBase", p.baseDeliveryAmount ?? 20);
  setVal("ppBaseKm", p.baseDistanceThresholdKm ?? 2);
  setVal("ppPerKm", p.perKmRate ?? 8);
  setVal("ppDailyOrders", p.dailyTargetOrders ?? 10);
  setVal("ppDailyBonus", p.dailyTargetBonus ?? 150);
  setVal("ppBatchBonus", p.batchOrderBonus ?? 15);
  setVal("ppCommType", p.partnerCommissionType || "PERCENTAGE");
  setVal("ppCommVal", p.partnerCommissionValue ?? 10);
  setVal("ppSurgeMult", p.surgeMultiplier ?? 1);
  setVal("ppWaitGrace", p.waitingGraceMinutes ?? 5);
  setVal("ppWaitRate", p.waitingChargePerMin ?? 1.5);
  setVal("ppTipPct", p.tipPassThroughPercent ?? 100);
  setChk("ppIncentivesOn", p.incentivesEnabled !== false);
  setChk("ppPeakOn", p.peakHourBonusEnabled === true);
  setChk("ppCommOn", p.partnerCommissionEnabled !== false);
  setChk("ppSurgeOn", p.surgeEnabled === true);
  setChk("ppWaitOn", p.waitingPayEnabled !== false);
  setChk("ppTipsOn", p.tipsPassThroughEnabled !== false);
}

export function populateCustomerFiltersForm() {
  const f = state.customerFilters || {};
  setChk("cfBarEnabled", f.filtersBarEnabled !== false);
  setChk("cfShowSort", f.showSortSection !== false);
  setChk("cfShowDietary", f.showDietarySection !== false);
  setChk("cfShowPrice", f.showPriceRangeSection !== false);
  setChk("cfShowRating", f.showRatingSection !== false);
  setChk("cfShowOffers", f.showOffersOnlyToggle !== false);
  setChk("cfShowFast", f.showFastDeliveryToggle !== false);
  setVal("cfMaxPrice", f.maxPriceSliderCap ?? 1000);
}

export function populateReferEarnForm() {
  const r = state.referEarn || {};
  setChk("reEnabled", r.referEnabled !== false);
  setVal("reReferrerBonus", r.referrerBonus ?? 50);
  setVal("reRefereeBonus", r.refereeBonus ?? 30);
}

export function populateMapsConfigForm() {
  const m = state.mapsConfig || {};
  setVal("mcApiKey", m.googleMapsApiKey || "");
  setVal("mcDefaultComm", m.defaultCommissionPercent ?? 12);
}

export function populateLegalForm() {
  const l = state.legal || {};
  setVal("legalTerms", l.termsAndConditions || "");
  setVal("legalPrivacy", l.privacyPolicy || "");
  setVal("legalRefund", l.refundRules || "");
}

export function populateAppReleaseForm() {
  const r = state.appRelease || {};
  setVal("relMinVersion", r.minSupportedVersionCode ?? 1);
  setVal("relLatestVersion", r.latestVersionCode ?? 1);
  setVal("relUpdateMode", r.recommendedUpdateMode || "FLEXIBLE");
  setVal("relPackageName", r.playStorePackageName || "com.aistudio.emokart.xkqtzm");
  setChk("relMaintenanceMode", r.maintenanceMode === true);
  setChk("relPlayRecovery", r.playRecoveryPromptEnabled !== false);
  setVal("relUpdateTitle", r.updateTitle || "New Update Available on Google Play");
  setVal("relUpdateMessage", r.updateMessage || "A newer version of Aaharee is available on Google Play with stability and security improvements.");
  setVal("relMaintenanceTitle", r.maintenanceTitle || "Scheduled Maintenance");
  setVal("relMaintenanceMessage", r.maintenanceMessage || "Aaharee is undergoing brief maintenance to improve performance. Please check back shortly.");
  setVal("relNotes", r.releaseNotes || "");
}

// --- FORM SUBMIT HANDLERS ---
function onForm(id, handler) {
  const form = document.getElementById(id);
  if (!form) return;
  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await handler(form);
    } catch (err) {
      showToast(`Save failed: ${err.message}`);
    }
  });
}

export function bindAllForms() {
  // Delivery, Platform Fee & GST
  onForm("deliverySettingsForm", async () => {
    await setDoc(doc(state.db, "app_settings", "delivery_settings"), {
      enableShopWiseMinOrder: getChk("inputShopWiseMinOrder"),
      globalMinOrderAmount: getNum("inputGlobalMinOrder", 149),
      freeDeliveryAmount: getNum("inputFreeDelivery", 499),
      baseDeliveryCharge: getNum("inputBaseDelivery", 25),
      perKmCharge: getNum("inputPerKm", 8),
      deliveryRadiusKm: getNum("inputDeliveryRadius", 10),
      platformFee: getNum("inputPlatformFee", 5),
      defaultPackagingCharge: Math.max(0, Math.min(1000, getNum("inputDefaultPackagingCharge", 0))),
      orderGstPercent: Math.max(0, Math.min(28, getNum("inputOrderGst", 0))),
      partnerDispatchRadiusKm: Math.max(1, Math.min(100, getNum("inputDispatchRadius", 5))),
      offerTimeoutSeconds: Math.max(10, Math.min(180, Math.round(getNum("inputOfferTimeout", 30)))),
      codEnabled: getChk("inputCodEnabled"),
      updatedAt: serverTimestamp(),
    });
    showToast("Platform fee, packaging, GST & delivery settings saved!");
  });

  // Cancellation Policy
  onForm("cancellationPolicyForm", async () => {
    await setDoc(doc(state.db, "app_settings", "cancellation_policy"), {
      enabled: getChk("inputCancelEnabled"),
      freeBeforeVendorAccept: getChk("inputFreeBeforeAccept"),
      afterAcceptPercent: getNum("inputAfterAcceptPct", 10),
      afterPreparingPercent: getNum("inputAfterPrepPct", 50),
      afterReadyOrPickedUpPercent: getNum("inputAfterReadyPct", 100),
      flatMinimumFee: getNum("inputFlatMinFee", 20),
      maxPenaltyCap: getNum("inputMaxPenaltyCap", 250),
      notifyVendorOnSuspiciousCancel: getChk("inputNotifyVendor"),
      notifyRiderOnSuspiciousCancel: getChk("inputNotifyRider"),
      updatedAt: serverTimestamp(),
    });
    showToast("Cancellation policy saved!");
  });

  // Payment Gateways Public Config
  onForm("paymentGatewayForm", async () => {
    const existing = state.paymentGatewayPublic || {};
    const defaultMethods = ["UPI", "CARD", "NETBANKING", "WALLET"];
    await setDoc(doc(state.db, "app_settings", "payment_gateways_public"), {
      razorpayEnabled: getChk("gwRzpEnabled"),
      razorpayMode: getStr("gwRzpMode") || "SANDBOX",
      razorpayKeyId: getStr("gwRzpKeyId"),
      razorpayMethods: Array.isArray(existing.razorpayMethods) && existing.razorpayMethods.length > 0 ? existing.razorpayMethods : defaultMethods,
      paytmEnabled: getChk("gwPtmEnabled"),
      paytmMode: getStr("gwPtmMode") || "SANDBOX",
      paytmMerchantId: getStr("gwPtmMid"),
      paytmWebsite: getStr("gwPtmWebsite") || "WEBSTAGING",
      paytmIndustryType: getStr("gwPtmIndustry") || "Retail",
      paytmMethods: Array.isArray(existing.paytmMethods) && existing.paytmMethods.length > 0 ? existing.paytmMethods : defaultMethods,
      primaryGateway: getStr("gwPrimary") || "RAZORPAY",
      allowCustomerChoice: getChk("gwAllowChoice"),
      paymentBackendBaseUrl: getStr("gwBackendUrl"),
      updatedAt: serverTimestamp(),
    });
    showToast("Payment gateway configuration saved!");
  });

  // Global Vendor Commission Config
  onForm("vendorCommissionForm", async () => {
    await setDoc(doc(state.db, "app_settings", "vendor_commission_config"), {
      commissionModel: getStr("vcModel") || "PERCENTAGE",
      defaultCommissionPercent: getNum("vcPercent", 15),
      defaultFlatFeePerOrder: getNum("vcFlatFee", 0),
      calculationBase: getStr("vcBase") || "SUBTOTAL",
      payoutCycle: getStr("vcCycle") || "WEEKLY",
      minPayoutThreshold: getNum("vcMinPayout", 200),
      applyMode: getStr("vcApplyMode") || "NEW_ONLY",
      updatedAt: serverTimestamp(),
    });
    showToast("Vendor commission config saved!");
  });

  // Commission Engine
  onForm("commissionEngineForm", async () => {
    const ex = state.commissionEngine || {};
    await setDoc(doc(state.db, "app_settings", "commission_engine"), {
      foodCommissionPercent: getNum("ceFood", 18),
      bakeryCommissionPercent: getNum("ceBakery", 16),
      groceryCommissionPercent: getNum("ceGrocery", 10),
      vegetablesCommissionPercent: getNum("ceVeg", 8),
      tieredVolumeDiscountPercent: Number(ex.tieredVolumeDiscountPercent ?? 2),
      excludePackagingFromCommission: ex.excludePackagingFromCommission !== false,
      promoPlatformSharePercent: Number(ex.promoPlatformSharePercent ?? 50),
      riderBasePickupFee: Number(ex.riderBasePickupFee ?? 20),
      riderPerKmRate: Number(ex.riderPerKmRate ?? 8),
      riderWaitingPayPerMin: Number(ex.riderWaitingPayPerMin ?? 1.5),
      defaultSurgeMultiplier: Number(ex.defaultSurgeMultiplier ?? 1),
      batchOrderBonus: Number(ex.batchOrderBonus ?? 15),
      streakTargetOrders: Math.max(1, Math.round(Number(ex.streakTargetOrders ?? 15))),
      streakBonusAmount: Number(ex.streakBonusAmount ?? 200),
      hourlyGuaranteeAmount: Number(ex.hourlyGuaranteeAmount ?? 120),
      tipPassThroughPercent: Number(ex.tipPassThroughPercent ?? 100),
      codLimitAmount: getNum("ceCodLimit", 5000),
      gstOnCommissionPercent: getNum("ceGst", 18),
      tcsPercent: getNum("ceTcs", 1),
      vendorTdsPercent: getNum("ceVendorTds", 1),
      riderTdsPercent: getNum("ceRiderTds", 1),
      vendorSettlementCycle: ex.vendorSettlementCycle || "WEEKLY",
      partnerSettlementCycle: ex.partnerSettlementCycle || "DAILY",
      updatedAt: serverTimestamp(),
    });
    showToast("Commission engine saved!");
  });

  // Partner Payout Config
  onForm("partnerPayoutForm", async () => {
    const ex = state.partnerPayoutConfig || {};
    await setDoc(doc(state.db, "app_settings", "partner_payout_config"), {
      baseDeliveryAmount: getNum("ppBase", 20),
      baseDistanceThresholdKm: getNum("ppBaseKm", 2),
      perKmRate: getNum("ppPerKm", 8),
      incentivesEnabled: getChk("ppIncentivesOn"),
      dailyTargetOrders: Math.max(1, Math.round(getNum("ppDailyOrders", 10))),
      dailyTargetBonus: getNum("ppDailyBonus", 150),
      peakHourBonusEnabled: getChk("ppPeakOn"),
      peakHourBonusAmount: Number(ex.peakHourBonusAmount ?? 20),
      batchOrderBonus: getNum("ppBatchBonus", 15),
      partnerCommissionEnabled: getChk("ppCommOn"),
      partnerCommissionType: getStr("ppCommType") || "PERCENTAGE",
      partnerCommissionValue: getNum("ppCommVal", 10),
      surgeEnabled: getChk("ppSurgeOn"),
      surgeMultiplier: Math.max(1, getNum("ppSurgeMult", 1)),
      rainSurgeFlatBonus: Number(ex.rainSurgeFlatBonus ?? 0),
      waitingPayEnabled: getChk("ppWaitOn"),
      waitingGraceMinutes: Math.max(0, Math.round(getNum("ppWaitGrace", 5))),
      waitingChargePerMin: getNum("ppWaitRate", 1.5),
      tipsPassThroughEnabled: getChk("ppTipsOn"),
      tipPassThroughPercent: Math.max(0, Math.min(100, getNum("ppTipPct", 100))),
      updatedAt: serverTimestamp(),
    });
    showToast("Partner payout configuration saved!");
  });

  // Customer Filters
  onForm("customerFiltersForm", async () => {
    const ex = state.customerFilters || {};
    await setDoc(doc(state.db, "app_settings", "customer_filters"), {
      filtersBarEnabled: getChk("cfBarEnabled"),
      showSortSection: getChk("cfShowSort"),
      showDietarySection: getChk("cfShowDietary"),
      showPriceRangeSection: getChk("cfShowPrice"),
      showRatingSection: getChk("cfShowRating"),
      showOffersOnlyToggle: getChk("cfShowOffers"),
      showFastDeliveryToggle: getChk("cfShowFast"),
      maxPriceSliderCap: Math.max(100, Math.min(50000, getNum("cfMaxPrice", 1000))),
      customOptions: Array.isArray(ex.customOptions) ? ex.customOptions : [],
      updatedAt: serverTimestamp(),
    });
    showToast("Customer discovery filters saved!");
  });

  // Refer & Earn
  onForm("referEarnForm", async () => {
    await setDoc(doc(state.db, "app_settings", "refer_earn"), {
      referEnabled: getChk("reEnabled"),
      referrerBonus: getNum("reReferrerBonus", 50),
      refereeBonus: getNum("reRefereeBonus", 30),
      updatedAt: serverTimestamp(),
    });
    showToast("Refer & Earn settings saved!");
  });

  // Maps Config
  onForm("mapsConfigForm", async () => {
    await setDoc(doc(state.db, "app_settings", "maps_config"), {
      googleMapsApiKey: getStr("mcApiKey"),
      defaultCommissionPercent: Math.max(0, Math.min(60, getNum("mcDefaultComm", 12))),
      updatedAt: serverTimestamp(),
    });
    showToast("Maps & default commission saved!");
  });

  // Legal Policies
  onForm("legalSettingsForm", async () => {
    await setDoc(doc(state.db, "app_settings", "legal"), {
      termsAndConditions: getStr("legalTerms"),
      privacyPolicy: getStr("legalPrivacy"),
      refundRules: getStr("legalRefund"),
      updatedAt: serverTimestamp(),
    });
    showToast("Legal rules saved!");
  });

  // Add Category
  onForm("addCategoryForm", async (form) => {
    const code = getStr("catCode").toUpperCase().replace(/[^A-Z0-9_]/g, "");
    const name = getStr("catName");
    if (code.length < 2 || name.length < 2) {
      throw new Error("Category code and name must be at least 2 characters.");
    }
    const id = newDocId("cat");
    await setDoc(doc(state.db, "catalog_categories", id), {
      code,
      name,
      iconName: getStr("catIcon") || "category",
      active: true,
      sortOrder: Math.max(0, Math.min(1000, Math.round(getNum("catSort", 1)))),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    form.reset();
    showToast(`Created category ${name}.`);
  });

  // Add Sub-Category
  onForm("addSubCategoryForm", async (form) => {
    const parentId = getStr("subParentCategory");
    const parent = state.categories.find((c) => c.id === parentId);
    if (!parent) throw new Error("Select a parent category first.");
    const name = getStr("subName");
    if (name.length < 2) throw new Error("Sub-category name must be at least 2 characters.");
    const id = newDocId("sub");
    await setDoc(doc(state.db, "catalog_subcategories", id), {
      categoryId: parent.id,
      categoryCode: parent.code,
      categoryName: parent.name,
      name,
      iconName: parent.iconName || "category",
      active: true,
      sortOrder: Math.max(0, Math.min(1000, Math.round(getNum("subSort", 1)))),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    form.reset();
    showToast(`Created sub-category ${name}.`);
  });

  // Add Promo Banner
  onForm("addBannerForm", async (form) => {
    const title = getStr("bannerTitle");
    if (title.length < 2) throw new Error("Banner title must be at least 2 characters.");
    const id = newDocId("ban");
    const targetCat = getStr("bannerTargetCat").toUpperCase();
    await setDoc(doc(state.db, "app_banners", id), {
      title,
      subtitle: getStr("bannerSubtitle") || null,
      badgeText: getStr("bannerBadge") || null,
      targetCategoryCode: targetCat || null,
      active: true,
      sortOrder: Math.max(1, Math.min(10, Math.round(getNum("bannerSort", 1)))),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    form.reset();
    showToast("Promo banner published!");
  });

  // Add Coupon
  onForm("addCouponForm", async (form) => {
    const code = getStr("cpnCode").toUpperCase().replace(/[^A-Z0-9_-]/g, "");
    const title = getStr("cpnTitle");
    if (code.length < 3 || title.length < 2) {
      throw new Error("Coupon code (min 3 chars) and title are required.");
    }
    const rawPins = getStr("cpnPinCodes")
      .split(",")
      .map((s) => s.trim())
      .filter((s) => /^[0-9]{6}$/.test(s));
    const id = newDocId("cpn");
    await setDoc(doc(state.db, "coupons", id), {
      code,
      title,
      discountType: getStr("cpnType") || "PERCENTAGE",
      discountValue: Math.max(0, getNum("cpnValue", 10)),
      maxDiscountAmount: Math.max(0, getNum("cpnMaxDiscount", 100)),
      minOrderAmount: Math.max(0, getNum("cpnMinOrder", 149)),
      targetLocationType: rawPins.length > 0 ? "PIN_CODES" : "ALL",
      targetPinCodes: rawPins,
      targetLocationNames: [],
      usageLimit: Math.max(0, Math.round(getNum("cpnUsageLimit", 0))),
      usedCount: 0,
      active: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    form.reset();
    showToast(`Created coupon ${code}!`);
  });

  // Play App Release & Maintenance Mode
  onForm("appReleaseForm", async () => {
    const minV = Math.max(1, Math.round(getNum("relMinVersion", 1)));
    const latestV = Math.max(1, Math.round(getNum("relLatestVersion", 1)));
    if (latestV < minV) {
      throw new Error("Latest version code must be greater than or equal to minimum supported version code.");
    }
    const pkg = getStr("relPackageName") || "com.aistudio.emokart.xkqtzm";
    if (!/^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$/.test(pkg)) {
      throw new Error("Enter a valid Google Play package name (e.g. com.aistudio.emokart.xkqtzm).");
    }
    const mode = ["NONE", "FLEXIBLE", "IMMEDIATE"].includes(getStr("relUpdateMode"))
      ? getStr("relUpdateMode")
      : "FLEXIBLE";
    const prevRev = Number(state.appRelease?.catalogRevision || 0);
    const nextRev = Number.isFinite(prevRev) && prevRev >= 0 ? prevRev + 1 : 1;
    const maintenanceMode = getChk("relMaintenanceMode");
    await setDoc(doc(state.db, "app_settings", "app_release"), {
      minSupportedVersionCode: minV,
      latestVersionCode: latestV,
      recommendedUpdateMode: mode,
      maintenanceMode,
      maintenanceTitle: (getStr("relMaintenanceTitle") || "Scheduled Maintenance").slice(0, 120),
      maintenanceMessage: (getStr("relMaintenanceMessage") || "Aaharee is undergoing brief maintenance.").slice(0, 400),
      updateTitle: (getStr("relUpdateTitle") || "New Update Available on Google Play").slice(0, 120),
      updateMessage: (getStr("relUpdateMessage") || "A newer version of Aaharee is available on Google Play.").slice(0, 400),
      releaseNotes: getStr("relNotes").slice(0, 600),
      playStorePackageName: pkg,
      playRecoveryPromptEnabled: getChk("relPlayRecovery"),
      catalogRevision: nextRev,
      updatedAt: serverTimestamp(),
    });
    const eventId = newDocId("sync");
    await setDoc(doc(state.db, "sync_events", eventId), {
      idempotencyKey: `web_release_${nextRev}_${Date.now()}`,
      scope: "GLOBAL",
      eventType: maintenanceMode ? "MAINTENANCE_TOGGLED" : "RELEASE_UPDATED",
      entityType: "APP_RELEASE",
      entityId: "app_release",
      actorRole: "ADMIN",
      actorAuthUid: state.auth?.currentUser?.uid || "admin",
      summary: `App release v${minV}-${latestV} (${mode}) published from Web Admin`,
      createdAt: serverTimestamp(),
    });
    showToast(maintenanceMode ? "Maintenance Mode enabled & broadcast!" : "Play release policy published to all devices!");
  });

  // Google Play Console Review Team — Live Cloud Admin Whitelist (Primary Admin only)
  onForm("playReviewAdminForm", async (form) => {
    if (!state.isPrimaryAdmin) {
      throw new Error("Only Primary Admins can authorize or revoke Play Console review accounts.");
    }
    const email = getStr("playReviewerEmail").toLowerCase();
    if (!/^[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$/.test(email)) {
      throw new Error("Enter a valid Google account email address.");
    }
    const label = (getStr("playReviewerLabel") || "Google Play Console Reviewer").slice(0, 120);
    await setDoc(doc(state.db, "authorized_review_admins", email), {
      email,
      label,
      addedByEmail: state.auth?.currentUser?.email || "primary-admin",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    setVal("playReviewerEmail", "");
    showToast(`Authorized ${email} for full Live Cloud Admin Sync!`);
  });
}

export function renderAuthorizedReviewAdmins() {
  const container = document.getElementById("playReviewAdminsList");
  const form = document.getElementById("playReviewAdminForm");
  if (!container) return;
  if (form && !state.isPrimaryAdmin) {
    form.classList.add("hidden");
    return;
  }
  if (form) form.classList.remove("hidden");
  clearElement(container);

  const items = state.authorizedReviewAdmins || [];
  if (items.length === 0) {
    container.appendChild(
      createEl(
        "p",
        "muted",
        "No temporary Play Console review Google emails authorized yet."
      )
    );
    return;
  }

  items.forEach((rev) => {
    const row = createEl("div", "card");
    row.style.display = "flex";
    row.style.alignItems = "center";
    row.style.justifyContent = "space-between";
    row.style.gap = "12px";
    row.style.padding = "10px 14px";

    const info = createEl("div");
    info.appendChild(createEl("strong", "", rev.email || rev.id));
    info.appendChild(
      createEl(
        "div",
        "muted",
        `${rev.label || "Google Play Console Reviewer"} • Added ${formatTs(rev.createdAt)}`
      )
    );

    const revokeBtn = createEl("button", "btn btn-danger", "Revoke");
    revokeBtn.type = "button";
    revokeBtn.addEventListener("click", async () => {
      revokeBtn.disabled = true;
      try {
        await deleteDoc(doc(state.db, "authorized_review_admins", rev.id || rev.email));
        showToast(`Revoked Live Cloud Admin Sync for ${rev.email || rev.id}.`);
      } catch (err) {
        showToast(`Failed to revoke: ${err.message}`);
        revokeBtn.disabled = false;
      }
    });

    row.appendChild(info);
    row.appendChild(revokeBtn);
    container.appendChild(row);
  });
}
