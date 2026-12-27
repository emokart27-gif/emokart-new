import {
  doc,
  setDoc,
  updateDoc,
  deleteDoc,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

import { state, showToast, newDocId, clearElement, createEl, formatTs } from "./app.js";

const DEFAULT_PRODUCT_CATEGORIES = [
  { code: "FOOD", name: "Food & Dining" },
  { code: "BAKERY", name: "Bakery & Desserts" },
  { code: "GROCERY", name: "Grocery & Staples" },
  { code: "VEGETABLES", name: "Fresh Vegetables & Fruits" },
];

let pendingProductImageData = null; // undefined/null means empty, string means data URI/URL
let productImageCleared = false;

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

const ALLOWED_BANNER_SCROLL_MODES = [
  "AUTO_SLIDE",
  "CONTINUOUS_MARQUEE",
  "FADE_TRANSITION",
  "VERTICAL_SLIDE",
  "MANUAL_ONLY",
];

export function populateBannerSettingsForm() {
  const b = state.bannerSettings || {};
  const mode = ALLOWED_BANNER_SCROLL_MODES.includes(b.scrollMode) ? b.scrollMode : "AUTO_SLIDE";
  setVal("bannerScrollMode", mode);
  setVal("bannerIntervalSeconds", b.intervalSeconds ?? 4);
  setChk("bannerAutoPlay", b.autoPlayEnabled !== false && mode !== "MANUAL_ONLY");
}

const ALLOWED_FAST2SMS_MODES = ["SMART_OTP", "WHATSAPP_TEMPLATE", "META_CLOUD"];

export function populateWhatsAppAuthForm() {
  const w = state.whatsAppAuthConfig || {};
  const mode = ALLOWED_FAST2SMS_MODES.includes(w.apiMode) ? w.apiMode : "SMART_OTP";
  setChk("waEnabled", w.enabled !== false);
  setChk("waRequireReg", w.requireOnRegistration === true);
  setVal("waApiMode", mode);
  setVal("waOtpTemplateId", w.otpTemplateId || "7c5892e262");
  setVal("waSmartVariablesValues", w.smartOtpVariablesValues || "");
  setVal("waMessageId", w.whatsappMessageId || "");
  setVal("waPhoneNumberId", w.whatsappPhoneNumberId || "");
  setVal("waMetaTemplateName", w.metaTemplateName || "");
  setVal("waMetaLanguageCode", w.metaLanguageCode || "en_US");
  setVal("waMetaApiVersion", w.metaApiVersion || "v24.0");
  setVal("waOtpLength", w.otpLength ?? 6);
  setVal("waExpiryMinutes", w.otpExpiryMinutes ?? 15);
  setVal("waCooldownSeconds", w.resendCooldownSeconds ?? 30);
  setVal("waBackendProxyUrl", w.backendProxyBaseUrl || "");
}

function getMergedProductCategories() {
  const map = new Map();
  DEFAULT_PRODUCT_CATEGORIES.forEach((c) => map.set(c.code, c.name));
  (state.categories || []).forEach((c) => {
    const code = String(c.code || "").trim().toUpperCase();
    if (code.length >= 2) {
      map.set(code, String(c.name || code).trim());
    }
  });
  return Array.from(map.entries()).map(([code, name]) => ({ code, name }));
}

function resolveVendorPinCodes(vendor) {
  const pins = new Set();
  const primary = String(vendor?.pinCode || "").trim();
  if (/^[0-9]{6}$/.test(primary)) pins.add(primary);
  if (Array.isArray(vendor?.servicePinCodes)) {
    vendor.servicePinCodes.forEach((raw) => {
      const clean = String(raw || "").trim();
      if (/^[0-9]{6}$/.test(clean)) pins.add(clean);
    });
  }
  if (pins.size > 0) return Array.from(pins).slice(0, 100);
  return [primary || "000000"];
}

function isSafeImageSrc(src) {
  if (typeof src !== "string") return false;
  const trimmed = src.trim();
  return trimmed.startsWith("data:image/") || trimmed.startsWith("https://");
}

function updateProductImagePreview(src) {
  const preview = document.getElementById("prodImagePreview");
  const clearBtn = document.getElementById("prodClearImageBtn");
  if (!preview || !clearBtn) return;
  if (isSafeImageSrc(src)) {
    preview.src = src.trim();
    preview.classList.remove("hidden");
    clearBtn.classList.remove("hidden");
  } else {
    preview.removeAttribute("src");
    preview.classList.add("hidden");
    clearBtn.classList.add("hidden");
  }
}

function compressProductImageFile(file) {
  return new Promise((resolve, reject) => {
    if (!file || !file.type || !file.type.startsWith("image/")) {
      reject(new Error("Please select a valid image file."));
      return;
    }
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Could not read selected image."));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("Unsupported image format."));
      img.onload = () => {
        const maxDim = 640;
        let { width, height } = img;
        if (width > maxDim || height > maxDim) {
          const scale = Math.min(maxDim / width, maxDim / height);
          width = Math.max(1, Math.round(width * scale));
          height = Math.max(1, Math.round(height * scale));
        }
        const canvas = document.createElement("canvas");
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext("2d");
        if (!ctx) {
          reject(new Error("Canvas image compression unavailable."));
          return;
        }
        ctx.drawImage(img, 0, 0, width, height);
        let quality = 0.75;
        let dataUrl = canvas.toDataURL("image/jpeg", quality);
        while (dataUrl.length > 260000 && quality > 0.35) {
          quality -= 0.1;
          dataUrl = canvas.toDataURL("image/jpeg", quality);
        }
        if (dataUrl.length > 280000) {
          reject(new Error("Image is too large even after compression. Please pick a smaller image."));
          return;
        }
        resolve(dataUrl);
      };
      img.src = String(reader.result || "");
    };
    reader.readAsDataURL(file);
  });
}

export function populateProductSubCategoryOptions(preferredValue = null) {
  const catSelect = document.getElementById("prodCategory");
  const subSelect = document.getElementById("prodSubCategory");
  if (!subSelect) return;

  const selectedCat = String(catSelect?.value || "").trim().toUpperCase();
  const prev = preferredValue !== null ? preferredValue : subSelect.value;
  clearElement(subSelect);

  const noneOpt = createEl("option", "", "None / General");
  noneOpt.value = "";
  subSelect.appendChild(noneOpt);

  const matchingSubs = (state.subCategories || []).filter((s) => {
    const code = String(s.categoryCode || "").trim().toUpperCase();
    return !selectedCat || code === selectedCat;
  });

  let matchedPrev = prev === "";
  matchingSubs.forEach((s) => {
    const name = String(s.name || "").trim();
    if (!name) return;
    const opt = createEl("option", "", name);
    opt.value = name;
    if (name === prev) {
      opt.selected = true;
      matchedPrev = true;
    }
    subSelect.appendChild(opt);
  });

  if (prev && !matchedPrev) {
    const customOpt = createEl("option", "", prev);
    customOpt.value = prev;
    customOpt.selected = true;
    subSelect.appendChild(customOpt);
  }
}

export function populateProductFormOptions() {
  const vendorSelect = document.getElementById("prodVendorId");
  if (vendorSelect) {
    const prevVendor = vendorSelect.value;
    clearElement(vendorSelect);
    if (!state.vendors || state.vendors.length === 0) {
      const opt = createEl("option", "", "No stores found yet — approve or create a store first");
      opt.value = "";
      vendorSelect.appendChild(opt);
    } else {
      state.vendors.forEach((v) => {
        const statusTag = v.blocked ? " [Suspended]" : !v.approved ? " [Pending]" : "";
        const label = `${v.shopName || v.id} (${v.pinCode || "No PIN"} • ${v.category || "GENERAL"})${statusTag}`;
        const opt = createEl("option", "", label);
        opt.value = v.id;
        if (v.id === prevVendor) opt.selected = true;
        vendorSelect.appendChild(opt);
      });
    }
  }

  const catSelect = document.getElementById("prodCategory");
  if (catSelect) {
    const prevCat = catSelect.value;
    clearElement(catSelect);
    const categories = getMergedProductCategories();
    categories.forEach((c) => {
      const opt = createEl("option", "", `${c.name} (${c.code})`);
      opt.value = c.code;
      if (c.code === prevCat) opt.selected = true;
      catSelect.appendChild(opt);
    });
    if (prevCat && !categories.some((c) => c.code === prevCat)) {
      const extra = createEl("option", "", prevCat);
      extra.value = prevCat;
      extra.selected = true;
      catSelect.appendChild(extra);
    }
  }

  populateProductSubCategoryOptions();
}

export function resetProductForm() {
  const form = document.getElementById("addProductForm");
  if (form) form.reset();
  setVal("prodEditId", "");
  setVal("prodUnit", "1 pack");
  setVal("prodFoodType", "VEG");
  setChk("prodAvailable", true);
  setChk("prodApproved", true);
  pendingProductImageData = null;
  productImageCleared = false;
  updateProductImagePreview(null);

  const heading = document.getElementById("prodFormHeading");
  const submitBtn = document.getElementById("prodSubmitBtn");
  const cancelBtn = document.getElementById("prodCancelEditBtn");
  if (heading) heading.textContent = "Add New Product";
  if (submitBtn) submitBtn.textContent = "Add Product";
  if (cancelBtn) cancelBtn.classList.add("hidden");

  populateProductFormOptions();
}

export function startEditProduct(product) {
  if (!product || !product.id) return;
  populateProductFormOptions();

  setVal("prodEditId", product.id);
  setVal("prodVendorId", product.vendorId || "");
  setVal("prodName", product.name || "");

  const catCode = String(product.category || "FOOD").trim().toUpperCase();
  const catSelect = document.getElementById("prodCategory");
  if (catSelect) {
    if (!Array.from(catSelect.options).some((o) => o.value === catCode)) {
      const opt = createEl("option", "", catCode);
      opt.value = catCode;
      catSelect.appendChild(opt);
    }
    catSelect.value = catCode;
  }
  populateProductSubCategoryOptions(product.subCategory || "");

  setVal("prodFoodType", product.foodType === "NON_VEG" ? "NON_VEG" : "VEG");
  setVal("prodPrice", product.price ?? "");
  setVal("prodMrpPrice", product.mrpPrice ?? "");
  setVal("prodDiscountPct", product.discountPercent ?? "");
  setVal("prodUnit", product.unit || "1 pack");
  setVal("prodStockQty", product.stockQty ?? "");
  setVal("prodOfferTag", product.offerTag || "");
  setVal("prodDescription", product.description || "");
  setChk("prodAvailable", product.available !== false);
  setChk("prodApproved", product.approved === true);

  const fileInput = document.getElementById("prodImageFile");
  if (fileInput) fileInput.value = "";
  pendingProductImageData = isSafeImageSrc(product.imageData) ? product.imageData : null;
  productImageCleared = false;
  updateProductImagePreview(pendingProductImageData);

  const heading = document.getElementById("prodFormHeading");
  const submitBtn = document.getElementById("prodSubmitBtn");
  const cancelBtn = document.getElementById("prodCancelEditBtn");
  if (heading) heading.textContent = `Edit Product: ${product.name || ""}`;
  if (submitBtn) submitBtn.textContent = "Save Product Changes";
  if (cancelBtn) cancelBtn.classList.remove("hidden");

  const form = document.getElementById("addProductForm");
  if (form && typeof form.scrollIntoView === "function") {
    form.scrollIntoView({ behavior: "smooth", block: "start" });
  }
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

  // Fast2SMS WhatsApp OTP Auth Config
  onForm("whatsappAuthForm", async () => {
    const rawMode = getStr("waApiMode") || "SMART_OTP";
    const apiMode = ALLOWED_FAST2SMS_MODES.includes(rawMode) ? rawMode : "SMART_OTP";
    const proxyUrl = getStr("waBackendProxyUrl").trim();
    if (proxyUrl && !proxyUrl.toLowerCase().startsWith("https://")) {
      throw new Error("Backend Proxy URL must start with https:// (or leave blank).");
    }
    const rawVer = getStr("waMetaApiVersion").trim() || "v24.0";
    const metaApiVersion = /^v\d{1,2}\.\d{1,2}$/.test(rawVer) ? rawVer : "v24.0";
    await setDoc(doc(state.db, "app_settings", "whatsapp_auth_config"), {
      enabled: getChk("waEnabled"),
      requireOnRegistration: getChk("waRequireReg"),
      apiMode,
      otpTemplateId: getStr("waOtpTemplateId").slice(0, 120),
      smartOtpVariablesValues: getStr("waSmartVariablesValues").slice(0, 200),
      whatsappMessageId: getStr("waMessageId").slice(0, 120),
      whatsappPhoneNumberId: getStr("waPhoneNumberId").slice(0, 120),
      metaTemplateName: getStr("waMetaTemplateName").slice(0, 120),
      metaLanguageCode: (getStr("waMetaLanguageCode") || "en_US").slice(0, 20),
      metaApiVersion,
      otpLength: Math.max(4, Math.min(8, Math.round(getNum("waOtpLength", 6)))),
      otpExpiryMinutes: Math.max(1, Math.min(15, Math.round(getNum("waExpiryMinutes", 15)))),
      resendCooldownSeconds: Math.max(15, Math.min(120, Math.round(getNum("waCooldownSeconds", 30)))),
      backendProxyBaseUrl: proxyUrl.slice(0, 300),
      updatedAt: serverTimestamp(),
    });
    showToast("Fast2SMS WhatsApp Auth settings saved!");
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

  // Add / Edit Product (live Firestore sync)
  const prodCategoryEl = document.getElementById("prodCategory");
  if (prodCategoryEl) {
    prodCategoryEl.addEventListener("change", () => populateProductSubCategoryOptions(""));
  }
  const prodVendorEl = document.getElementById("prodVendorId");
  if (prodVendorEl) {
    prodVendorEl.addEventListener("change", () => {
      if (getStr("prodEditId")) return;
      const vendor = (state.vendors || []).find((v) => v.id === prodVendorEl.value);
      const vCat = String(vendor?.category || "").trim().toUpperCase();
      if (vCat && prodCategoryEl && Array.from(prodCategoryEl.options).some((o) => o.value === vCat)) {
        prodCategoryEl.value = vCat;
        populateProductSubCategoryOptions("");
      }
    });
  }
  const prodImageFileEl = document.getElementById("prodImageFile");
  if (prodImageFileEl) {
    prodImageFileEl.addEventListener("change", async () => {
      const file = prodImageFileEl.files?.[0];
      if (!file) return;
      try {
        const compressed = await compressProductImageFile(file);
        pendingProductImageData = compressed;
        productImageCleared = false;
        updateProductImagePreview(compressed);
        showToast("Product photo ready!");
      } catch (err) {
        prodImageFileEl.value = "";
        showToast(err.message || "Could not process image.");
      }
    });
  }
  const prodClearImgBtn = document.getElementById("prodClearImageBtn");
  if (prodClearImgBtn) {
    prodClearImgBtn.addEventListener("click", () => {
      pendingProductImageData = null;
      productImageCleared = true;
      if (prodImageFileEl) prodImageFileEl.value = "";
      updateProductImagePreview(null);
    });
  }
  const prodCancelEditBtn = document.getElementById("prodCancelEditBtn");
  if (prodCancelEditBtn) {
    prodCancelEditBtn.addEventListener("click", () => resetProductForm());
  }

  onForm("addProductForm", async () => {
    const editId = getStr("prodEditId");
    const vendorId = getStr("prodVendorId");
    const vendor = (state.vendors || []).find((v) => v.id === vendorId);
    if (!vendor) {
      throw new Error("Please select a Store / Vendor first.");
    }

    const name = getStr("prodName");
    if (name.length < 2 || name.length > 120) {
      throw new Error("Product name must be between 2 and 120 characters.");
    }

    const category = getStr("prodCategory").toUpperCase().replace(/[^A-Z0-9_]/g, "");
    if (category.length < 2 || category.length > 40) {
      throw new Error("Please select a valid category.");
    }

    const price = getNum("prodPrice", 0);
    if (!Number.isFinite(price) || price <= 0 || price > 500000) {
      throw new Error("Selling price must be between ₹1 and ₹500,000.");
    }

    const rawMrp = getStr("prodMrpPrice");
    const parsedMrp = rawMrp ? Number(rawMrp) : null;
    const mrpPrice =
      parsedMrp !== null && Number.isFinite(parsedMrp) && parsedMrp >= price && parsedMrp <= 500000
        ? parsedMrp
        : null;

    const rawDisc = getStr("prodDiscountPct");
    let discountPercent = null;
    if (rawDisc !== "") {
      const parsedDisc = Math.round(Number(rawDisc));
      if (Number.isFinite(parsedDisc)) {
        discountPercent = Math.max(0, Math.min(95, parsedDisc));
      }
    } else if (mrpPrice !== null && mrpPrice > price) {
      discountPercent = Math.max(0, Math.min(95, Math.round(((mrpPrice - price) / mrpPrice) * 100)));
    }

    const rawStock = getStr("prodStockQty");
    const parsedStock = rawStock !== "" ? Math.round(Number(rawStock)) : null;
    const stockQty =
      parsedStock !== null && Number.isFinite(parsedStock)
        ? Math.max(0, Math.min(100000, parsedStock))
        : null;

    const unit = (getStr("prodUnit") || "1 pack").slice(0, 40);
    const subCategory = getStr("prodSubCategory") || null;
    const foodType = getStr("prodFoodType") === "NON_VEG" ? "NON_VEG" : "VEG";
    const description = getStr("prodDescription").slice(0, 500) || null;
    const offerTag = getStr("prodOfferTag").slice(0, 60) || null;
    const available = getChk("prodAvailable");
    const approved = getChk("prodApproved");
    const pinCodes = resolveVendorPinCodes(vendor);

    if (editId) {
      const existing = (state.products || []).find((p) => p.id === editId);
      const resolvedImage = productImageCleared
        ? null
        : pendingProductImageData || (isSafeImageSrc(existing?.imageData) ? existing.imageData : null);

      await updateDoc(doc(state.db, "products", editId), {
        vendorId: vendor.id,
        vendorName: String(vendor.shopName || "Store").trim(),
        name,
        category,
        subCategory,
        foodType,
        description,
        price,
        mrpPrice,
        discountPercent,
        offerTag,
        stockQty,
        unit,
        imageData: resolvedImage,
        approved,
        available,
        pendingMenuReview: !approved,
        pendingName: null,
        pendingPrice: null,
        pendingChangeSummary: !approved ? "Updated by Admin (Pending approval)" : null,
        pinCodes,
        updatedAt: serverTimestamp(),
      });
      resetProductForm();
      showToast(`Updated product "${name}"!`);
      return;
    }

    const prodId = newDocId("prd");
    const payload = {
      vendorId: vendor.id,
      vendorName: String(vendor.shopName || "Store").trim(),
      ownerAuthUid: String(vendor.ownerAuthUid || state.auth?.currentUser?.uid || "admin").trim(),
      name,
      category,
      foodType,
      price,
      unit,
      addons: [],
      pendingMenuReview: !approved,
      approved,
      available,
      rating: 0,
      ratingCount: 0,
      pinCodes,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (subCategory) payload.subCategory = subCategory;
    if (description) payload.description = description;
    if (mrpPrice !== null) payload.mrpPrice = mrpPrice;
    if (discountPercent !== null) payload.discountPercent = discountPercent;
    if (offerTag) payload.offerTag = offerTag;
    if (stockQty !== null) payload.stockQty = stockQty;
    if (isSafeImageSrc(pendingProductImageData)) payload.imageData = pendingProductImageData;
    if (!approved) payload.pendingChangeSummary = "New menu item awaiting Admin approval";

    await setDoc(doc(state.db, "products", prodId), payload);
    resetProductForm();
    showToast(`Added "${name}" to ${vendor.shopName || "Store"}!`);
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

  // Banner Scrolling & Running Style (live app_settings/banner_settings)
  const bannerScrollModeEl = document.getElementById("bannerScrollMode");
  const bannerAutoPlayEl = document.getElementById("bannerAutoPlay");
  if (bannerScrollModeEl && bannerAutoPlayEl) {
    bannerScrollModeEl.addEventListener("change", () => {
      if (bannerScrollModeEl.value === "MANUAL_ONLY") {
        bannerAutoPlayEl.checked = false;
      } else {
        bannerAutoPlayEl.checked = true;
      }
    });
  }

  onForm("bannerSettingsForm", async () => {
    const rawMode = getStr("bannerScrollMode") || "AUTO_SLIDE";
    const scrollMode = ALLOWED_BANNER_SCROLL_MODES.includes(rawMode) ? rawMode : "AUTO_SLIDE";
    const intervalSeconds = Math.max(2, Math.min(15, Math.round(getNum("bannerIntervalSeconds", 4))));
    const autoPlayEnabled = scrollMode !== "MANUAL_ONLY" && getChk("bannerAutoPlay");
    await setDoc(doc(state.db, "app_settings", "banner_settings"), {
      scrollMode,
      autoPlayEnabled,
      intervalSeconds,
      updatedAt: serverTimestamp(),
    });
    showToast(`Banner running style updated (${scrollMode.replaceAll("_", " ")})!`);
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
