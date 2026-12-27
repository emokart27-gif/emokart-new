const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "cust_123";
const VENDOR_UID = "vend_456";
const PARTNER_UID = "part_789";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "emokart27@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Non-Google users can browse catalog & register/login safely, while Admin-only collections remain strictly locked", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauth.collection("vendors").where("approved", "==", true).get());
  await assertSucceeds(unauth.collection("products").where("approved", "==", true).get());
  await assertFails(unauth.collection("app_settings").doc("admin_credentials").get());
  await assertFails(unauth.collection("admins").doc("adm_1").get());
  await assertFails(unauth.collection("admin_audit_logs").get());
  await assertFails(unauth.collection("commission_audit_logs").get());
});

test("Email spoofing with unverified email fails admin check", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("app_settings").doc("legal").set({
      termsAndConditions: "Hacked",
      privacyPolicy: "Hacked",
      refundRules: "Hacked",
      updatedAt: pastDate(),
    })
  );
});

test("Verified Admin can manage app_settings, approve vendors & products, and set per-vendor commission", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  await assertSucceeds(
    adminDb.collection("app_settings").doc("legal").set({
      termsAndConditions: "EmoKart Terms",
      privacyPolicy: "EmoKart Privacy",
      refundRules: "EmoKart Refund",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_settings").doc("maps_config").set({
      googleMapsApiKey: "AIzaTestKey123",
      defaultCommissionPercent: 12.0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("vendors").doc("v_1").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v1",
      shopName: "Spice Garden",
      category: "FOOD",
      pinCode: "400001",
      servicePinCodes: ["400001", "400002"],
      locality: "Fort, Mumbai",
      latitude: 18.9388,
      longitude: 72.8354,
      rating: 4.5,
      ratingCount: 10,
      approved: true,
      active: true,
      blocked: false,
      commissionRate: 15.0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Self-registered Partner/Vendor cannot self-approve; regular user cannot read admin_credentials", async () => {
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const now = pastDate();

  // Regular user cannot read admin_credentials
  await assertFails(vendorDb.collection("app_settings").doc("admin_credentials").get());

  // Self-approving account fails
  await assertFails(
    vendorDb.collection("accounts").doc("acc_v1").set({
      authUid: VENDOR_UID,
      username: "spice_vendor",
      fullName: "Ramesh Kumar",
      phone: "9876543210",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt12345",
      role: "VENDOR",
      pinCode: "400001",
      approved: true, // forbidden on self-registration for VENDOR
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMO1234",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pending approval VENDOR registration succeeds
  await assertSucceeds(
    vendorDb.collection("accounts").doc("acc_v1").set({
      authUid: VENDOR_UID,
      username: "spice_vendor",
      fullName: "Ramesh Kumar",
      phone: "9876543210",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt12345",
      role: "VENDOR",
      pinCode: "400001",
      approved: false,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMO1234",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Vendor product stays unapproved until Admin approves; Customer filtered queries align", async () => {
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  await assertSucceeds(
    vendorDb.collection("products").doc("p_1").set({
      vendorId: "v_1",
      vendorName: "Spice Garden",
      ownerAuthUid: VENDOR_UID,
      name: "Paneer Biryani",
      category: "FOOD",
      description: "Hyderabadi style",
      price: 249.0,
      unit: "1 plate",
      approved: false,
      available: true,
      rating: 0.0,
      ratingCount: 0,
      pinCodes: ["400001"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered query by Customer fails
  await assertFails(custDb.collection("products").get());

  // Filtered query for approved == true succeeds and returns 0 unapproved items
  const snapBefore = await assertSucceeds(
    custDb.collection("products").where("approved", "==", true).get()
  );
  if (snapBefore.size !== 0) throw new Error("Expected 0 approved products");

  // Admin approves product
  await assertSucceeds(
    adminDb.collection("products").doc("p_1").update({
      approved: true,
      updatedAt: pastDate(1000),
    })
  );

  // Multi-type BAKERY + FOOD vendor with dietaryType succeeds; invalid dietaryType fails
  await assertSucceeds(
    adminDb.collection("vendors").doc("v_bakery").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v_bakery",
      shopName: "Bombay Crust Bakery",
      category: "BAKERY",
      categories: ["BAKERY", "FOOD"],
      dietaryType: "PURE_VEG",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Fort, Mumbai",
      latitude: 18.9355,
      longitude: 72.8339,
      rating: 4.8,
      ratingCount: 15,
      approved: true,
      active: true,
      blocked: false,
      commissionRate: 15.0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("vendors").doc("v_bad_diet").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v_bad",
      shopName: "Invalid Diet Kitchen",
      category: "FOOD",
      dietaryType: "JAIN_ONLY",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Fort, Mumbai",
      latitude: 18.9355,
      longitude: 72.8339,
      rating: 4.0,
      ratingCount: 1,
      approved: true,
      active: true,
      blocked: false,
      commissionRate: 15.0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    vendorDb.collection("products").doc("p_bakery_nonveg").set({
      vendorId: "v_bakery",
      vendorName: "Bombay Crust Bakery",
      ownerAuthUid: VENDOR_UID,
      name: "Spicy Chicken Puff",
      category: "BAKERY",
      subCategory: "Puffs & Savouries",
      foodType: "NON_VEG",
      description: "Flaky baked puff",
      price: 65.0,
      mrpPrice: 80.0,
      discountPercent: 19,
      stockQty: 25,
      unit: "1 pc",
      approved: false,
      available: true,
      rating: 0.0,
      ratingCount: 0,
      pinCodes: ["400001"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    vendorDb.collection("products").doc("p_invalid_foodtype").set({
      vendorId: "v_bakery",
      vendorName: "Bombay Crust Bakery",
      ownerAuthUid: VENDOR_UID,
      name: "Mystery Dish",
      category: "BAKERY",
      foodType: "UNKNOWN",
      price: 65.0,
      unit: "1 pc",
      approved: false,
      available: true,
      rating: 0.0,
      ratingCount: 0,
      pinCodes: ["400001"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can manage catalog categories, subcategories, and up to 10 banners; non-admin fails
  await assertSucceeds(
    adminDb.collection("catalog_categories").doc("cat_sweets").set({
      code: "SWEETS",
      name: "Indian Sweets",
      iconName: "Cake",
      active: true,
      sortOrder: 5,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("catalog_subcategories").doc("sub_mithai").set({
      categoryCode: "SWEETS",
      categoryName: "Indian Sweets",
      name: "Mithai & Ladoo",
      iconName: "Cake",
      active: true,
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_banners").doc("ban_1").set({
      title: "Festive 25% OFF",
      subtitle: "On Pure Veg Thalis & Cakes",
      badgeText: "MEGA DEAL",
      targetCategoryCode: "FOOD",
      active: true,
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Optional / empty banner title (e.g., image-only promotional banner) succeeds for Admin
  await assertSucceeds(
    adminDb.collection("app_banners").doc("ban_2").set({
      title: "",
      targetCategoryCode: "GROCERY",
      imageData: "data:image/png;base64,iVBORw0KGgo=",
      active: true,
      sortOrder: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_banners").doc("ban_3").set({
      imageData: "data:image/png;base64,iVBORw0KGgo=",
      active: true,
      sortOrder: 3,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_banners").doc("ban_too_long").set({
      title: "A".repeat(121),
      active: true,
      sortOrder: 4,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_banners").doc("ban_11").set({
      title: "Overflow Banner",
      active: true,
      sortOrder: 11,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    custDb.collection("app_banners").doc("ban_hack").set({
      title: "",
      active: true,
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  const snapAfter = await assertSucceeds(
    custDb.collection("products").where("approved", "==", true).get()
  );
  if (snapAfter.size !== 1) throw new Error("Expected 1 approved product");
});

test("Order lifecycle, 3-way chat, ratings update, and withdrawals enforce ownership & bounds", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const now = pastDate();

  // Customer places order with tip
  await assertSucceeds(
    custDb.collection("orders").doc("ord_1").set({
      customerAuthUid: CUSTOMER_UID,
      customerAccountId: "acc_c1",
      customerName: "Aarav",
      customerPhone: "9811112222",
      deliveryAddress: "14 Horniman Circle, Fort",
      pinCode: "400001",
      customerLat: 18.932,
      customerLng: 72.834,
      vendorId: "v_1",
      vendorOwnerAuthUid: VENDOR_UID,
      vendorName: "Spice Garden",
      vendorLat: 18.938,
      vendorLng: 72.835,
      partnerAuthUid: "",
      partnerAccountId: "",
      partnerName: "",
      partnerLat: 18.938,
      partnerLng: 72.835,
      items: [{ productId: "p_1", name: "Paneer Biryani", qty: 1, price: 249.0 }],
      subtotal: 249.0,
      deliveryFee: 25.0,
      tipAmount: 50.0,
      discountAmount: 0.0,
      totalAmount: 324.0,
      commissionPercent: 15.0,
      commissionAmount: 37.35,
      vendorNetAmount: 211.65,
      partnerPayoutAmount: 75.0,
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Vendor marks PREPARING
  await assertSucceeds(
    vendorDb.collection("orders").doc("ord_1").update({
      status: "PREPARING",
      updatedAt: pastDate(1000),
    })
  );

  // Partner accepts & sends 3-way chat message
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_1").update({
      partnerAuthUid: PARTNER_UID,
      partnerAccountId: "acc_p1",
      partnerName: "Vikram",
      partnerLat: 18.935,
      partnerLng: 72.8345,
      status: "OUT_FOR_DELIVERY",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_1").collection("messages").doc("msg_1").set({
      orderId: "ord_1",
      participantAuthUids: [CUSTOMER_UID, VENDOR_UID, PARTNER_UID],
      senderAuthUid: PARTNER_UID,
      senderName: "Vikram",
      senderRole: "PARTNER",
      text: "On my way to Fort!",
      createdAt: pastDate(400),
    })
  );

  // Filtered chat query succeeds
  await assertSucceeds(
    custDb.collection("orders").doc("ord_1").collection("messages")
      .where("participantAuthUids", "array-contains", CUSTOMER_UID)
      .get()
  );

  // Customer creates and updates 5-star rating
  await assertSucceeds(
    custDb.collection("ratings").doc("rat_1").set({
      orderId: "ord_1",
      vendorId: "v_1",
      productId: "p_1",
      customerAuthUid: CUSTOMER_UID,
      customerName: "Aarav",
      stars: 4,
      comment: "Tasty!",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    custDb.collection("ratings").doc("rat_1").update({
      stars: 5,
      comment: "Updated to 5 stars!",
      updatedAt: pastDate(200),
    })
  );

  // Partner requests withdrawal with idempotency key
  await assertSucceeds(
    partnerDb.collection("withdrawals").doc("w_1").set({
      requesterAuthUid: PARTNER_UID,
      accountId: "acc_p1",
      requesterName: "Vikram",
      role: "PARTNER",
      amount: 75.0,
      upiOrBank: "vikram@upi",
      status: "PENDING",
      idempotencyKey: "wdl_idem_123456",
      settlementCycle: "DAILY",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin Delivery Settings & Commission Engine rules, shop min-order, COD float protection, and payout disputes", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const now = pastDate();

  // Only Admin can write delivery_settings and commission_engine
  await assertFails(
    custDb.collection("app_settings").doc("delivery_settings").set({
      enableShopWiseMinOrder: true,
      globalMinOrderAmount: 199.0,
      freeDeliveryAmount: 499.0,
      baseDeliveryCharge: 25.0,
      perKmCharge: 8.0,
      deliveryRadiusKm: 10.0,
      platformFee: 5.0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_settings").doc("delivery_settings").set({
      enableShopWiseMinOrder: true,
      globalMinOrderAmount: 199.0,
      freeDeliveryAmount: 499.0,
      baseDeliveryCharge: 25.0,
      perKmCharge: 8.0,
      deliveryRadiusKm: 10.0,
      platformFee: 5.0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_settings").doc("commission_engine").set({
      foodCommissionPercent: 18.0,
      bakeryCommissionPercent: 16.0,
      groceryCommissionPercent: 10.0,
      vegetablesCommissionPercent: 8.0,
      tieredVolumeDiscountPercent: 2.0,
      excludePackagingFromCommission: true,
      promoPlatformSharePercent: 50.0,
      riderBasePickupFee: 20.0,
      riderPerKmRate: 8.0,
      riderWaitingPayPerMin: 1.5,
      defaultSurgeMultiplier: 1.2,
      batchOrderBonus: 15.0,
      streakTargetOrders: 15,
      streakBonusAmount: 200.0,
      hourlyGuaranteeAmount: 120.0,
      tipPassThroughPercent: 100.0,
      codLimitAmount: 5000.0,
      gstOnCommissionPercent: 18.0,
      tcsPercent: 1.0,
      vendorTdsPercent: 1.0,
      riderTdsPercent: 1.0,
      vendorSettlementCycle: "WEEKLY",
      partnerSettlementCycle: "DAILY",
      updatedAt: now,
    })
  );

  // Public get works for checkout fee preview
  await assertSucceeds(unauthDb.collection("app_settings").doc("delivery_settings").get());
  await assertSucceeds(unauthDb.collection("app_settings").doc("commission_engine").get());

  // Vendor can update minOrderAmount and packagingFee
  await assertSucceeds(
    adminDb.collection("vendors").doc("v_shop").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v1",
      shopName: "Royal Kitchen",
      category: "FOOD",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Fort",
      latitude: 18.938,
      longitude: 72.835,
      rating: 4.5,
      ratingCount: 10,
      approved: true,
      active: true,
      blocked: false,
      commissionRate: 18.0,
      minOrderAmount: 149.0,
      packagingFee: 15.0,
      merchantTier: "GOLD",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    vendorDb.collection("vendors").doc("v_shop").update({
      minOrderAmount: 249.0,
      packagingFee: 20.0,
      updatedAt: pastDate(1000),
    })
  );

  // Partner COD float can increase on COD delivery, but partner cannot clear/lower their own COD float
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_p_cod").set({
      authUid: PARTNER_UID,
      username: "rider_cod",
      fullName: "Vikram Rider",
      phone: "9822223333",
      passwordHash: "b".repeat(64),
      passwordSalt: "salt67890",
      role: "PARTNER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      codFloatBalance: 500.0,
      referralCode: "EMORID1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    partnerDb.collection("accounts").doc("acc_p_cod").update({
      codFloatBalance: 0.0,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_p_cod").update({
      codFloatBalance: 0.0,
      updatedAt: pastDate(300),
    })
  );

  // Partner/Vendor can submit linked payout dispute ticket
  await assertSucceeds(
    partnerDb.collection("support_tickets").doc("tkt_disp_1").set({
      userAuthUid: PARTNER_UID,
      userName: "Vikram Rider",
      userRole: "PARTNER",
      subject: "Payout Dispute: Order #ord_1",
      message: "Distance pay missing 2 km surge adjustment",
      status: "OPEN",
      orderId: "ord_1",
      ledgerEntryId: "tx_123",
      disputeType: "MISSING_DISTANCE_PAY",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified debibratam@gmail.com Admin can list all 10 console collections, write /admins marker, and configure upi_config", async () => {
  const DEBI_UID = "xgP7OAICtSMWf5GA6mCEata00Hy2";
  const debiAdminDb = testEnv.authenticatedContext(DEBI_UID, {
    email: "debibratam@gmail.com",
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const now = pastDate();

  // Can create own admin marker
  await assertSucceeds(
    debiAdminDb.collection("admins").doc(DEBI_UID).set({
      userId: DEBI_UID,
      email: "debibratam@gmail.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Can list all 10 Admin Console collections without PERMISSION_DENIED
  const adminCollections = [
    "vendors",
    "accounts",
    "withdrawals",
    "orders",
    "transactions",
    "support_tickets",
    "products",
    "referrals",
    "catalog_categories",
    "catalog_subcategories",
  ];
  for (const col of adminCollections) {
    await assertSucceeds(debiAdminDb.collection(col).get());
  }

  // Can configure app_settings/upi_config; customer can read but cannot write
  await assertSucceeds(
    debiAdminDb.collection("app_settings").doc("upi_config").set({
      upiEnabled: true,
      merchantUpiId: "emokart@ybl",
      merchantPayeeName: "EmoKart Foods",
      merchantCode: "5812",
      transactionNotePrefix: "EmoKart Order",
      updatedAt: now,
    })
  );
  await assertSucceeds(custDb.collection("app_settings").doc("upi_config").get());
  await assertFails(
    custDb.collection("app_settings").doc("upi_config").set({
      upiEnabled: true,
      merchantUpiId: "hacker@upi",
      merchantPayeeName: "Hack",
      merchantCode: "0000",
      transactionNotePrefix: "Hack",
      updatedAt: now,
    })
  );
});

test("Partner presence sync & KYC field protection (partner cannot self-verify KYC or alter commission)", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext("other_rider_999").firestore();
  const now = pastDate();

  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_p_kyc").set({
      authUid: PARTNER_UID,
      username: "rider_pro",
      fullName: "Arjun Verma",
      phone: "9811223344",
      passwordHash: "c".repeat(64),
      passwordSalt: "saltabcde",
      role: "PARTNER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      online: false,
      acceptedLegal: true,
      walletBalance: 0,
      partnerCommissionRate: 10.0,
      codFloatBalance: 0,
      kycIdVerified: false,
      kycLicenseVerified: false,
      kycBankVerified: false,
      referralCode: "EMORID2",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partner can write own partner_presence matching approved/blocked state
  await assertSucceeds(
    partnerDb.collection("partner_presence").doc("acc_p_kyc").set({
      accountId: "acc_p_kyc",
      authUid: PARTNER_UID,
      fullName: "Arjun Verma",
      phone: "9811223344",
      vehicleType: "EV Scooter",
      vehicleNumber: "MH01AB1234",
      pinCode: "400001",
      preferredZonePin: "400001",
      latitude: 18.9388,
      longitude: 72.8354,
      online: true,
      approved: true,
      blocked: false,
      codFloatBalance: 0.0,
      rating: 4.9,
      updatedAt: now,
    })
  );

  // Third party cannot spoof partner_presence
  await assertFails(
    otherDb.collection("partner_presence").doc("acc_p_kyc").set({
      accountId: "acc_p_kyc",
      authUid: "other_rider_999",
      fullName: "Spoofer",
      phone: "9811223344",
      vehicleType: "Bike",
      vehicleNumber: "XX00XX0000",
      pinCode: "400001",
      preferredZonePin: "400001",
      latitude: 18.9388,
      longitude: 72.8354,
      online: true,
      approved: true,
      blocked: false,
      codFloatBalance: 0.0,
      rating: 5.0,
      updatedAt: now,
    })
  );

  // Partner can update own shift/preferences/photo
  await assertSucceeds(
    partnerDb.collection("accounts").doc("acc_p_kyc").update({
      preferredZonePin: "400002",
      shiftPreference: "Dinner Peak",
      preferredNavApp: "Waze",
      notificationsEnabled: true,
      emergencyContact: "112",
      updatedAt: pastDate(500),
    })
  );

  // Partner CANNOT self-verify KYC or alter commission
  await assertFails(
    partnerDb.collection("accounts").doc("acc_p_kyc").update({
      kycIdVerified: true,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    partnerDb.collection("accounts").doc("acc_p_kyc").update({
      partnerCommissionRate: 0.0,
      updatedAt: pastDate(300),
    })
  );

  // Admin CAN verify KYC & adjust partner commission
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_p_kyc").update({
      kycIdVerified: true,
      kycLicenseVerified: true,
      kycBankVerified: true,
      partnerCommissionRate: 5.0,
      updatedAt: pastDate(200),
    })
  );
});

test("Dispatch offer, partner reject/accept, step-by-step transition, and OTP-gated delivery verification", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const intruderDb = testEnv.authenticatedContext("intruder_777").firestore();
  const now = pastDate();

  // Customer places UPI order with 4-digit deliveryOtp
  await assertSucceeds(
    custDb.collection("orders").doc("ord_otp_1").set({
      customerAuthUid: CUSTOMER_UID,
      customerAccountId: "acc_c1",
      customerName: "Riya",
      customerPhone: "9811112222",
      deliveryAddress: "22 Marine Drive, Fort",
      pinCode: "400001",
      customerLat: 18.932,
      customerLng: 72.834,
      vendorId: "v_1",
      vendorOwnerAuthUid: VENDOR_UID,
      vendorName: "Spice Garden",
      vendorLat: 18.938,
      vendorLng: 72.835,
      partnerAuthUid: "",
      partnerAccountId: "",
      partnerName: "",
      partnerLat: 18.938,
      partnerLng: 72.835,
      items: [{ productId: "p_1", name: "Masala Dosa", qty: 2, price: 120.0 }],
      subtotal: 240.0,
      deliveryFee: 25.0,
      tipAmount: 20.0,
      discountAmount: 0.0,
      totalAmount: 285.0,
      commissionPercent: 15.0,
      commissionAmount: 36.0,
      vendorNetAmount: 204.0,
      partnerPayoutAmount: 45.0,
      paymentMethod: "UPI",
      upiTransactionRef: "UTR409123456",
      paymentStatus: "PAID",
      deliveryOtp: "4821",
      otpVerified: false,
      offeredPartnerAuthUid: "",
      offeredPartnerAccountId: "",
      offerExpiresAtMillis: 0,
      declinedPartnerUids: [],
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Vendor prepares and offers to PARTNER_UID
  await assertSucceeds(
    vendorDb.collection("orders").doc("ord_otp_1").update({
      status: "PREPARING",
      offeredPartnerAuthUid: PARTNER_UID,
      offeredPartnerAccountId: "acc_p_kyc",
      offerExpiresAtMillis: Date.now() + 30000,
      updatedAt: pastDate(1000),
    })
  );

  // Partner declines once with reason
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_otp_1").update({
      offeredPartnerAuthUid: "",
      offeredPartnerAccountId: "",
      offerExpiresAtMillis: 0,
      declinedPartnerUids: [PARTNER_UID],
      lastDeclineReason: "Too far",
      updatedAt: pastDate(800),
    })
  );

  // Partner accepts -> DRIVER_ASSIGNED -> REACHED_SHOP -> PICKED_UP -> OUT_FOR_DELIVERY
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_otp_1").update({
      partnerAuthUid: PARTNER_UID,
      partnerAccountId: "acc_p_kyc",
      partnerName: "Arjun Verma",
      partnerLat: 18.936,
      partnerLng: 72.835,
      offeredPartnerAuthUid: "",
      offeredPartnerAccountId: "",
      offerExpiresAtMillis: 0,
      status: "DRIVER_ASSIGNED",
      updatedAt: pastDate(600),
    })
  );
  for (const step of ["REACHED_SHOP", "PICKED_UP", "OUT_FOR_DELIVERY"]) {
    await assertSucceeds(
      partnerDb.collection("orders").doc("ord_otp_1").update({
        status: step,
        updatedAt: pastDate(400),
      })
    );
  }

  // Intruder cannot tamper with claimed order
  await assertFails(
    intruderDb.collection("orders").doc("ord_otp_1").update({
      status: "DELIVERED",
      otpVerified: true,
      updatedAt: pastDate(300),
    })
  );

  // Marking DELIVERED without otpVerified == true MUST FAIL when deliveryOtp is set
  await assertFails(
    partnerDb.collection("orders").doc("ord_otp_1").update({
      status: "DELIVERED",
      updatedAt: pastDate(200),
    })
  );

  // Marking DELIVERED with otpVerified == true SUCCEEDS
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_otp_1").update({
      status: "DELIVERED",
      otpVerified: true,
      updatedAt: pastDate(100),
    })
  );
});

test("Admin configures partner_payout_config and order partnerPayoutSnapshot cannot be tampered with by partner", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const now = pastDate();

  const payoutCfg = {
    baseDeliveryAmount: 25.0,
    baseDistanceThresholdKm: 2.0,
    perKmRate: 9.0,
    incentivesEnabled: true,
    dailyTargetOrders: 10,
    dailyTargetBonus: 150.0,
    peakHourBonusEnabled: true,
    peakHourBonusAmount: 20.0,
    batchOrderBonus: 15.0,
    partnerCommissionEnabled: true,
    partnerCommissionType: "FLAT",
    partnerCommissionValue: 5.0,
    surgeEnabled: true,
    surgeMultiplier: 1.2,
    rainSurgeFlatBonus: 10.0,
    waitingPayEnabled: true,
    waitingGraceMinutes: 5,
    waitingChargePerMin: 2.0,
    tipsPassThroughEnabled: true,
    tipPassThroughPercent: 100.0,
    updatedAt: now,
  };

  // Non-admin cannot write partner_payout_config
  await assertFails(custDb.collection("app_settings").doc("partner_payout_config").set(payoutCfg));
  await assertSucceeds(adminDb.collection("app_settings").doc("partner_payout_config").set(payoutCfg));
  await assertSucceeds(partnerDb.collection("app_settings").doc("partner_payout_config").get());

  // Customer places order with immutable partnerPayoutSnapshot
  await assertSucceeds(
    custDb.collection("orders").doc("ord_snap_1").set({
      customerAuthUid: CUSTOMER_UID,
      customerAccountId: "acc_c1",
      customerName: "Aarav",
      customerPhone: "9811112222",
      deliveryAddress: "14 Horniman Circle, Fort",
      pinCode: "400001",
      customerLat: 18.932,
      customerLng: 72.834,
      vendorId: "v_1",
      vendorOwnerAuthUid: VENDOR_UID,
      vendorName: "Spice Garden",
      vendorLat: 18.938,
      vendorLng: 72.835,
      partnerAuthUid: "",
      partnerAccountId: "",
      partnerName: "",
      partnerLat: 18.938,
      partnerLng: 72.835,
      items: [{ productId: "p_1", name: "Masala Dosa", qty: 1, price: 140.0 }],
      subtotal: 140.0,
      deliveryFee: 25.0,
      tipAmount: 20.0,
      discountAmount: 0.0,
      totalAmount: 185.0,
      commissionPercent: 15.0,
      commissionAmount: 21.0,
      vendorNetAmount: 119.0,
      partnerBasePay: 25.0,
      partnerDistancePay: 18.0,
      partnerBillableKm: 2.0,
      partnerIncentiveAmount: 20.0,
      partnerSurgeBonusAmount: 18.6,
      partnerExtrasAmount: 38.6,
      partnerCommissionType: "FLAT",
      partnerCommissionAmount: 5.0,
      partnerGrossPay: 101.6,
      partnerWaitingMinutes: 0,
      partnerPayoutAmount: 96.6,
      partnerPayoutSnapshot: { baseDeliveryAmount: 25.0, perKmRate: 9.0 },
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partner cannot alter frozen partnerPayoutSnapshot
  await assertFails(
    partnerDb.collection("orders").doc("ord_snap_1").update({
      partnerAuthUid: PARTNER_UID,
      partnerPayoutSnapshot: { baseDeliveryAmount: 999.0 },
      updatedAt: pastDate(500),
    })
  );

  // Partner CAN update itemized completion payout fields
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_snap_1").update({
      partnerAuthUid: PARTNER_UID,
      partnerAccountId: "acc_p1",
      partnerName: "Vikram",
      waitingPay: 6.0,
      partnerWaitingMinutes: 8,
      partnerExtrasAmount: 44.6,
      partnerGrossPay: 107.6,
      partnerPayoutAmount: 102.6,
      status: "DELIVERED",
      otpVerified: true,
      updatedAt: pastDate(200),
    })
  );
});

test("Vendor commission config, immutable commission_audit_logs, extended categories, and payout statuses", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "emokart27@gmail.com",
    email_verified: true,
  }).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const now = pastDate();

  const globalCfg = {
    commissionModel: "HYBRID",
    defaultCommissionPercent: 12.5,
    defaultFlatFeePerOrder: 10.0,
    calculationBase: "SUBTOTAL",
    payoutCycle: "WEEKLY",
    minPayoutThreshold: 200.0,
    applyMode: "ALL_EXISTING",
    updatedAt: now,
  };

  await assertFails(vendorDb.collection("app_settings").doc("vendor_commission_config").set(globalCfg));
  await assertSucceeds(adminDb.collection("app_settings").doc("vendor_commission_config").set(globalCfg));
  await assertSucceeds(vendorDb.collection("app_settings").doc("vendor_commission_config").get());
  await assertSucceeds(custDb.collection("app_settings").doc("vendor_commission_config").get());

  await assertSucceeds(
    adminDb.collection("vendors").doc("v_comm_1").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v1",
      shopName: "Royal Spice Kitchen",
      category: "FOOD",
      categories: ["FOOD"],
      dietaryType: "BOTH",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Fort, Mumbai",
      latitude: 18.938,
      longitude: 72.835,
      rating: 4.6,
      ratingCount: 12,
      approved: true,
      active: true,
      blocked: false,
      commissionRate: 10.0,
      useGlobalCommission: false,
      commissionModel: "HYBRID",
      flatCommissionFee: 15.0,
      calculationBase: "GROSS_ORDER_VALUE",
      payoutCycle: "DAILY",
      minPayoutThreshold: 150.0,
      commissionEffectiveFromMillis: 1700000000000,
      commissionEffectiveToMillis: 1900000000000,
      payoutUpiOrBank: "royalspice@upi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Vendor cannot tamper with useGlobalCommission or flatCommissionFee
  await assertFails(
    vendorDb.collection("vendors").doc("v_comm_1").update({
      useGlobalCommission: true,
      flatCommissionFee: 0.0,
      updatedAt: pastDate(100),
    })
  );

  // Vendor CAN update payoutUpiOrBank
  await assertSucceeds(
    vendorDb.collection("vendors").doc("v_comm_1").update({
      payoutUpiOrBank: "royalspice.new@upi",
      updatedAt: pastDate(100),
    })
  );

  // Immutable commission_audit_logs
  await assertFails(
    vendorDb.collection("commission_audit_logs").doc("calog_1").set({
      actorAuthUid: VENDOR_UID,
      actorName: "Vendor",
      scope: "GLOBAL",
      previousSummary: "12%",
      newSummary: "0%",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("commission_audit_logs").doc("calog_1").set({
      actorAuthUid: ADMIN_UID,
      actorName: "Admin",
      scope: "VENDOR_OVERRIDE",
      vendorId: "v_comm_1",
      vendorName: "Royal Spice Kitchen",
      previousSummary: "12.5% + ₹10",
      newSummary: "10% + ₹15",
      effectiveFromMillis: 1700000000000,
      note: "Partner promo tier",
      createdAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("commission_audit_logs").get());
  await assertFails(vendorDb.collection("commission_audit_logs").get());
  await assertFails(
    adminDb.collection("commission_audit_logs").doc("calog_1").update({ note: "Tampered" })
  );
  await assertFails(
    adminDb.collection("commission_audit_logs").doc("calog_1").delete()
  );

  // Extended catalog_categories and catalog_subcategories
  await assertSucceeds(
    adminDb.collection("catalog_categories").doc("cat_beverages").set({
      code: "BEVERAGES",
      name: "Beverages",
      slug: "beverages",
      description: "Juices, shakes & cold drinks",
      iconName: "LocalCafe",
      imageUrl: "https://example.com/beverages.png",
      active: true,
      sortOrder: 6,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("catalog_subcategories").doc("sub_shakes").set({
      categoryId: "cat_beverages",
      categoryCode: "BEVERAGES",
      categoryName: "Beverages",
      name: "Thick Shakes",
      slug: "thick-shakes",
      description: "Cold blended milkshakes",
      iconName: "LocalCafe",
      imageUrl: "https://example.com/shakes.png",
      active: true,
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Withdrawals with PROCESSING, PAID + payoutReference/batchId
  await assertSucceeds(
    vendorDb.collection("withdrawals").doc("wd_comm_1").set({
      requesterAuthUid: VENDOR_UID,
      accountId: "acc_v1",
      requesterName: "Royal Spice Kitchen",
      role: "VENDOR",
      amount: 500.0,
      upiOrBank: "royalspice@upi",
      status: "PENDING",
      settlementCycle: "WEEKLY",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_comm_1").update({
      status: "PROCESSING",
      batchId: "batch_2026_01",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_comm_1").update({
      status: "PAID",
      payoutReference: "UTR987654321",
      adminNote: "Settled via IMPS",
      updatedAt: pastDate(200),
    })
  );
});

test("Strict Vendor vs Admin RBAC: storefront override lock, compliance verification, menu approval, order queue states, and immutable admin_audit_logs", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const now = pastDate();

  // 1. Vendor CANNOT self-approve or pre-verify FSSAI on registration
  await assertFails(
    vendorDb.collection("vendors").doc("v_rbac_bad").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v_rbac",
      shopName: "Sneaky Bistro",
      category: "FOOD",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Bandra",
      latitude: 19.0596,
      longitude: 72.8295,
      rating: 0.0,
      ratingCount: 0,
      approved: false,
      active: true,
      blocked: false,
      commissionRate: 15.0,
      fssaiVerified: true, // forbidden for vendor
      vendorStatus: "PENDING_APPROVAL",
      adminStatusOverride: "NONE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid pending vendor creation succeeds
  await assertSucceeds(
    vendorDb.collection("vendors").doc("v_rbac").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_v_rbac",
      shopName: "Tandoor Craft",
      category: "FOOD",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Bandra West",
      latitude: 19.0596,
      longitude: 72.8295,
      rating: 4.7,
      ratingCount: 25,
      approved: false,
      active: true,
      blocked: false,
      commissionRate: 15.0,
      fssaiLicenseNumber: "11524001000421",
      fssaiVerified: false,
      vendorStatus: "PENDING_APPROVAL",
      adminStatusOverride: "NONE",
      requireMenuApproval: true,
      ordersPaused: false,
      deliveryRadiusKm: 8.0,
      defaultPrepTimeMinutes: 20,
      operatingHours: "10:00 AM - 11:00 PM",
      cuisineTags: ["North Indian", "Tandoor"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Vendor CANNOT self-approve, self-verify FSSAI, or alter vendorStatus/adminStatusOverride/requireMenuApproval
  await assertFails(
    vendorDb.collection("vendors").doc("v_rbac").update({
      approved: true,
      vendorStatus: "ACTIVE",
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    vendorDb.collection("vendors").doc("v_rbac").update({
      fssaiVerified: true,
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    vendorDb.collection("vendors").doc("v_rbac").update({
      requireMenuApproval: false,
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    vendorDb.collection("vendors").doc("v_rbac").update({
      adminStatusOverride: "FORCE_OPEN",
      updatedAt: pastDate(4000),
    })
  );

  // 3. Admin approves vendor and verifies FSSAI compliance
  await assertSucceeds(
    adminDb.collection("vendors").doc("v_rbac").update({
      approved: true,
      blocked: false,
      vendorStatus: "ACTIVE",
      fssaiVerified: true,
      complianceNotes: "FSSAI license verified on portal",
      updatedAt: pastDate(3500),
    })
  );

  // 4. Vendor CAN update storefront identity, operating settings, pause orders, and toggle active when unlocked
  await assertSucceeds(
    vendorDb.collection("vendors").doc("v_rbac").update({
      logoData: "data:image/jpeg;base64,abc123",
      cuisineTags: ["North Indian", "Mughlai", "Kebabs"],
      operatingHours: "11:00 AM - 11:30 PM",
      deliveryRadiusKm: 10.0,
      defaultPrepTimeMinutes: 25,
      ordersPaused: true,
      pauseReason: "Kitchen rush - 20 mins",
      active: false,
      updatedAt: pastDate(3000),
    })
  );

  // 5. Legacy adminStatusOverride field does NOT lock Vendor out of toggling `active`,
  // while Vendor still CANNOT modify admin governance fields (`adminStatusOverride`, `approved`, `blocked`)
  await assertSucceeds(
    adminDb.collection("vendors").doc("v_rbac").update({
      adminStatusOverride: "FORCE_CLOSED",
      active: false,
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    vendorDb.collection("vendors").doc("v_rbac").update({
      active: true,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    vendorDb.collection("vendors").doc("v_rbac").update({
      adminStatusOverride: "NONE",
      updatedAt: pastDate(1950),
    })
  );
  // Vendor can still update storefront fields (e.g., operatingHours)
  await assertSucceeds(
    vendorDb.collection("vendors").doc("v_rbac").update({
      operatingHours: "11:00 AM - 10:00 PM",
      updatedAt: pastDate(1900),
    })
  );

  // 6. Product menu review RBAC: Vendor can stage pending menu review & add-ons, CANNOT self-approve
  await assertSucceeds(
    vendorDb.collection("products").doc("p_rbac_1").set({
      vendorId: "v_rbac",
      vendorName: "Tandoor Craft",
      ownerAuthUid: VENDOR_UID,
      name: "Butter Chicken",
      category: "FOOD",
      subCategory: "Main Course",
      foodType: "NON_VEG",
      price: 340.0,
      mrpPrice: 380.0,
      stockQty: 20,
      unit: "1 bowl",
      addons: [{ name: "Extra Butter Naan", price: 60.0, available: true }],
      pendingMenuReview: false,
      approved: false,
      available: true,
      rating: 0.0,
      ratingCount: 0,
      pinCodes: ["400001"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    vendorDb.collection("products").doc("p_rbac_1").update({
      approved: true,
      updatedAt: pastDate(1800),
    })
  );
  await assertSucceeds(
    adminDb.collection("products").doc("p_rbac_1").update({
      approved: true,
      updatedAt: pastDate(1700),
    })
  );
  // Vendor stages a price change for Admin approval
  await assertSucceeds(
    vendorDb.collection("products").doc("p_rbac_1").update({
      pendingMenuReview: true,
      pendingPrice: 375.0,
      pendingName: "Signature Butter Chicken",
      pendingChangeSummary: "Price ₹340 -> ₹375",
      updatedAt: pastDate(1600),
    })
  );
  // Admin approves staged menu change
  await assertSucceeds(
    adminDb.collection("products").doc("p_rbac_1").update({
      name: "Signature Butter Chicken",
      price: 375.0,
      pendingMenuReview: false,
      pendingPrice: null,
      pendingName: "",
      pendingChangeSummary: "",
      updatedAt: pastDate(1500),
    })
  );

  // 7. Order state RBAC: Vendor can transition PLACED -> ACCEPTED -> PREPARING -> READY_FOR_PICKUP
  await assertSucceeds(
    custDb.collection("orders").doc("ord_rbac_1").set({
      customerAuthUid: CUSTOMER_UID,
      customerAccountId: "acc_c1",
      customerName: "Meera",
      customerPhone: "9811112222",
      deliveryAddress: "12 Pali Hill, Bandra",
      pinCode: "400001",
      customerLat: 19.06,
      customerLng: 72.83,
      vendorId: "v_rbac",
      vendorOwnerAuthUid: VENDOR_UID,
      vendorName: "Tandoor Craft",
      vendorLat: 19.0596,
      vendorLng: 72.8295,
      partnerAuthUid: "",
      partnerAccountId: "",
      partnerName: "",
      partnerLat: 19.0596,
      partnerLng: 72.8295,
      items: [{ productId: "p_rbac_1", name: "Signature Butter Chicken", qty: 1, price: 375.0 }],
      subtotal: 375.0,
      deliveryFee: 25.0,
      tipAmount: 10.0,
      discountAmount: 0.0,
      totalAmount: 410.0,
      commissionPercent: 15.0,
      commissionAmount: 56.25,
      vendorNetAmount: 318.75,
      partnerPayoutAmount: 35.0,
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    vendorDb.collection("orders").doc("ord_rbac_1").update({
      status: "ACCEPTED",
      acceptedAtMillis: Date.now() - 600000,
      updatedAt: pastDate(1400),
    })
  );
  await assertSucceeds(
    vendorDb.collection("orders").doc("ord_rbac_1").update({
      status: "PREPARING",
      updatedAt: pastDate(1300),
    })
  );
  await assertSucceeds(
    vendorDb.collection("orders").doc("ord_rbac_1").update({
      status: "READY_FOR_PICKUP",
      readyAtMillis: Date.now() - 60000,
      prepTimeMinutes: 12,
      updatedAt: pastDate(1200),
    })
  );
  // Vendor CANNOT mark DELIVERED or REFUNDED
  await assertFails(
    vendorDb.collection("orders").doc("ord_rbac_1").update({
      status: "DELIVERED",
      updatedAt: pastDate(1100),
    })
  );
  await assertFails(
    vendorDb.collection("orders").doc("ord_rbac_1").update({
      status: "REFUNDED",
      refundReason: "Self refund attempt",
      updatedAt: pastDate(1100),
    })
  );
  // Admin CAN mark REFUNDED
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_rbac_1").update({
      status: "REFUNDED",
      paymentStatus: "REFUNDED",
      vendorRefundAmount: 375.0,
      refundReason: "Customer reported spilled packaging",
      updatedAt: pastDate(1000),
    })
  );

  // 8. Immutable Admin Audit Logs: Admin-only read/create, no update/delete by anyone, no access for Vendor
  await assertFails(
    vendorDb.collection("admin_audit_logs").doc("alog_1").set({
      actorAuthUid: VENDOR_UID,
      actorName: "Vendor",
      actionType: "VENDOR_APPROVE",
      summary: "Fake audit log",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_audit_logs").doc("alog_1").set({
      actorAuthUid: ADMIN_UID,
      actorName: "Platform Admin",
      actionType: "STORE_OVERRIDE",
      targetVendorId: "v_rbac",
      targetVendorName: "Tandoor Craft",
      targetEntityId: "v_rbac",
      summary: "Set store override to FORCE_CLOSED",
      details: "Compliance inspection hold",
      createdAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("admin_audit_logs").get());
  await assertFails(vendorDb.collection("admin_audit_logs").get());
  await assertFails(
    adminDb.collection("admin_audit_logs").doc("alog_1").update({ summary: "Edited log" })
  );
  await assertFails(
    adminDb.collection("admin_audit_logs").doc("alog_1").delete()
  );
});

test("Admin can customize app_settings/customer_filters; customers and unauth can read, non-admin writes and invalid bounds fail", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  const validFiltersCfg = {
    filtersBarEnabled: true,
    showSortSection: true,
    showDietarySection: true,
    showPriceRangeSection: true,
    showRatingSection: true,
    showOffersOnlyToggle: true,
    showFastDeliveryToggle: true,
    maxPriceSliderCap: 1500.0,
    customOptions: [
      {
        id: "under_200",
        label: "Under ₹200",
        filterType: "MAX_PRICE",
        stringValue: "",
        numericValue: 200.0,
        enabled: true,
        pinned: true,
        sortOrder: 0,
      },
      {
        id: "biryani_tag",
        label: "Biryani",
        filterType: "CUISINE_TAG",
        stringValue: "Biryani",
        numericValue: 0.0,
        enabled: true,
        pinned: true,
        sortOrder: 1,
      },
    ],
    updatedAt: now,
  };

  // Customer and Vendor CANNOT write customer_filters
  await assertFails(custDb.collection("app_settings").doc("customer_filters").set(validFiltersCfg));
  await assertFails(vendorDb.collection("app_settings").doc("customer_filters").set(validFiltersCfg));

  // Admin write with out-of-bounds price cap fails
  await assertFails(
    adminDb.collection("app_settings").doc("customer_filters").set({
      ...validFiltersCfg,
      maxPriceSliderCap: 25.0,
    })
  );

  // Valid Admin write succeeds
  await assertSucceeds(
    adminDb.collection("app_settings").doc("customer_filters").set(validFiltersCfg)
  );

  // Public (unauthenticated) and authenticated customers can read live customer_filters
  await assertSucceeds(unauthDb.collection("app_settings").doc("customer_filters").get());
  await assertSucceeds(custDb.collection("app_settings").doc("customer_filters").get());
});

test("Non-Google user registration/password-reset/orders work safely, Admin stays Google-only, and post-order role-channel free chat is strictly enforced", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // 1. Non-Google user registers with mandatory Indian WhatsApp number (Customer)
  await assertSucceeds(
    unauthDb.collection("accounts").doc("acc_nog_cust").set({
      authUid: "usr_nog_cust",
      username: "rohit_wa",
      fullName: "Rohit Sharma",
      phone: "9876543210",
      whatsappNumber: "9876543210",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt_nog_01",
      role: "CUSTOMER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMOROHIT1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-Google user can reset password (passwordHash + passwordSalt) without privilege escalation
  await assertSucceeds(
    unauthDb.collection("accounts").doc("acc_nog_cust").update({
      passwordHash: "b".repeat(64),
      passwordSalt: "salt_nog_02",
      updatedAt: pastDate(1000),
    })
  );

  // Non-Google user CANNOT escalate to approved VENDOR or tamper with walletBalance
  await assertFails(
    unauthDb.collection("accounts").doc("acc_nog_cust").update({
      walletBalance: 5000,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    unauthDb.collection("accounts").doc("acc_nog_vend_bad").set({
      authUid: "usr_nog_vend_bad",
      username: "bad_vend",
      fullName: "Bad Vendor",
      phone: "9876543211",
      whatsappNumber: "9876543211",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt_nog_03",
      role: "VENDOR",
      pinCode: "400001",
      approved: true, // forbidden for non-admin
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMOBAD01",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Chat BEFORE order exists MUST FAIL ("after order placed only")
  await assertFails(
    unauthDb.collection("orders").doc("ord_not_placed_yet").collection("messages").doc("msg_pre").set({
      orderId: "ord_not_placed_yet",
      channel: "CUSTOMER_VENDOR",
      participantAuthUids: ["usr_nog_cust", VENDOR_UID],
      senderAuthUid: "usr_nog_cust",
      senderName: "Rohit Sharma",
      senderRole: "CUSTOMER",
      text: "Hello before order",
      createdAt: now,
    })
  );

  // 3. Non-Google Customer places an order
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_chat_1").set({
      customerAuthUid: "usr_nog_cust",
      customerAccountId: "acc_nog_cust",
      customerName: "Rohit Sharma",
      customerPhone: "9876543210",
      deliveryAddress: "14 Horniman Circle, Fort",
      pinCode: "400001",
      customerLat: 18.932,
      customerLng: 72.834,
      vendorId: "v_1",
      vendorOwnerAuthUid: "usr_nog_vend",
      vendorName: "Spice Garden",
      vendorLat: 18.938,
      vendorLng: 72.835,
      partnerAuthUid: "usr_nog_part",
      partnerAccountId: "acc_nog_part",
      partnerName: "Vikram Rider",
      partnerLat: 18.935,
      partnerLng: 72.834,
      items: [{ productId: "p_1", name: "Paneer Tikka", qty: 1, price: 220.0 }],
      subtotal: 220.0,
      deliveryFee: 25.0,
      tipAmount: 10.0,
      discountAmount: 0.0,
      totalAmount: 255.0,
      commissionPercent: 12.0,
      commissionAmount: 26.4,
      vendorNetAmount: 193.6,
      partnerPayoutAmount: 35.0,
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. After order placed: Customer can chat with Vendor, Rider Partner, and Admin
  for (const ch of ["CUSTOMER_VENDOR", "CUSTOMER_PARTNER", "CUSTOMER_ADMIN"]) {
    await assertSucceeds(
      unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc(`msg_c_${ch}`).set({
        orderId: "ord_chat_1",
        channel: ch,
        participantAuthUids: ["usr_nog_cust", "usr_nog_vend", "usr_nog_part"],
        senderAuthUid: "usr_nog_cust",
        senderName: "Rohit Sharma",
        senderRole: "CUSTOMER",
        text: `Hi on ${ch}`,
        createdAt: pastDate(500),
      })
    );
  }

  // Vendor can chat with Customer & Admin, but NOT Rider Partner channel
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_v_cust").set({
      orderId: "ord_chat_1",
      channel: "CUSTOMER_VENDOR",
      participantAuthUids: ["usr_nog_cust", "usr_nog_vend"],
      senderAuthUid: "usr_nog_vend",
      senderName: "Spice Garden",
      senderRole: "VENDOR",
      text: "Preparing fresh!",
      createdAt: pastDate(450),
    })
  );
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_v_adm").set({
      orderId: "ord_chat_1",
      channel: "VENDOR_ADMIN",
      participantAuthUids: ["usr_nog_vend"],
      senderAuthUid: "usr_nog_vend",
      senderName: "Spice Garden",
      senderRole: "VENDOR",
      text: "Need admin support for order",
      createdAt: pastDate(440),
    })
  );
  await assertFails(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_v_bad").set({
      orderId: "ord_chat_1",
      channel: "PARTNER_ADMIN",
      participantAuthUids: ["usr_nog_vend", "usr_nog_part"],
      senderAuthUid: "usr_nog_vend",
      senderName: "Spice Garden",
      senderRole: "VENDOR",
      text: "Should be blocked",
      createdAt: pastDate(430),
    })
  );

  // Rider Partner can chat with Customer & Admin, but NOT Vendor channel
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_p_cust").set({
      orderId: "ord_chat_1",
      channel: "CUSTOMER_PARTNER",
      participantAuthUids: ["usr_nog_cust", "usr_nog_part"],
      senderAuthUid: "usr_nog_part",
      senderName: "Vikram Rider",
      senderRole: "PARTNER",
      text: "Arriving in 5 mins!",
      createdAt: pastDate(420),
    })
  );
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_p_adm").set({
      orderId: "ord_chat_1",
      channel: "PARTNER_ADMIN",
      participantAuthUids: ["usr_nog_part"],
      senderAuthUid: "usr_nog_part",
      senderName: "Vikram Rider",
      senderRole: "PARTNER",
      text: "Address clarification needed",
      createdAt: pastDate(410),
    })
  );
  await assertFails(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_p_bad").set({
      orderId: "ord_chat_1",
      channel: "CUSTOMER_VENDOR",
      participantAuthUids: ["usr_nog_cust", "usr_nog_part"],
      senderAuthUid: "usr_nog_part",
      senderName: "Vikram Rider",
      senderRole: "PARTNER",
      text: "Should be blocked",
      createdAt: pastDate(400),
    })
  );

  // Non-Admin CANNOT spoof ADMIN role in chat
  await assertFails(
    unauthDb.collection("orders").doc("ord_chat_1").collection("messages").doc("msg_spoof_adm").set({
      orderId: "ord_chat_1",
      channel: "CUSTOMER_ADMIN",
      participantAuthUids: ["usr_nog_cust"],
      senderAuthUid: "fake_admin",
      senderName: "Fake Admin",
      senderRole: "ADMIN",
      text: "I am admin",
      createdAt: pastDate(350),
    })
  );

  // Verified Google Admin CAN chat with Customer, Vendor, and Rider Partner
  for (const ch of ["CUSTOMER_ADMIN", "VENDOR_ADMIN", "PARTNER_ADMIN"]) {
    await assertSucceeds(
      adminDb.collection("orders").doc("ord_chat_1").collection("messages").doc(`msg_a_${ch}`).set({
        orderId: "ord_chat_1",
        channel: ch,
        participantAuthUids: ["usr_nog_cust", "usr_nog_vend", "usr_nog_part", ADMIN_UID],
        senderAuthUid: ADMIN_UID,
        senderName: "EmoKart Admin",
        senderRole: "ADMIN",
        text: `Admin reply on ${ch}`,
        createdAt: pastDate(300),
      })
    );
  }
});

test("Admin location coupons CRUD, customer redemption increment, vendor product offerTag, and preferredLanguage", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const now = pastDate();

  // Admin can create a location-targeted coupon
  await assertSucceeds(
    adminDb.collection("coupons").doc("cpn_mumbai20").set({
      code: "MUMBAI20",
      title: "Mumbai Launch Offer",
      description: "Get 20% off up to Rs 120 in Mumbai",
      badgeText: "20% OFF",
      discountType: "PERCENTAGE",
      discountValue: 20,
      maxDiscountAmount: 120,
      minOrderAmount: 199,
      targetLocationType: "PIN_CODES",
      targetPinCodes: ["400001", "400002"],
      targetLocationNames: ["Mumbai"],
      usageLimit: 100,
      usedCount: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin CANNOT create, tamper discountValue, or delete coupons
  await assertFails(
    unauthDb.collection("coupons").doc("cpn_fake").set({
      code: "HACK99",
      title: "Fake",
      discountType: "PERCENTAGE",
      discountValue: 99,
      maxDiscountAmount: 5000,
      minOrderAmount: 0,
      targetLocationType: "ALL",
      targetPinCodes: [],
      targetLocationNames: [],
      usageLimit: 0,
      usedCount: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("coupons").doc("cpn_mumbai20").update({
      discountValue: 90,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(unauthDb.collection("coupons").doc("cpn_mumbai20").delete());

  // Customer CAN read active coupon and increment usedCount by +1 on checkout
  await assertSucceeds(unauthDb.collection("coupons").doc("cpn_mumbai20").get());
  await assertSucceeds(
    unauthDb.collection("coupons").doc("cpn_mumbai20").update({
      usedCount: 1,
      updatedAt: pastDate(800),
    })
  );
  // Jumping usedCount by +5 fails
  await assertFails(
    unauthDb.collection("coupons").doc("cpn_mumbai20").update({
      usedCount: 6,
      updatedAt: pastDate(750),
    })
  );

  // Admin can update & delete coupon
  await assertSucceeds(
    adminDb.collection("coupons").doc("cpn_mumbai20").update({
      title: "Mumbai Weekend Special",
      active: false,
      updatedAt: pastDate(700),
    })
  );
  // Inactive coupon cannot be read by non-admin
  await assertFails(unauthDb.collection("coupons").doc("cpn_mumbai20").get());
  await assertSucceeds(adminDb.collection("coupons").doc("cpn_mumbai20").delete());

  // User registers with preferredLanguage and updates language later
  await assertSucceeds(
    unauthDb.collection("accounts").doc("acc_lang_1").set({
      authUid: "usr_acc_lang_1",
      username: "odia_user",
      fullName: "Subham Das",
      phone: "9876543210",
      whatsappNumber: "9876543210",
      passwordHash: "hash1",
      passwordSalt: "salt1",
      role: "CUSTOMER",
      pinCode: "751001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMO-LANG1",
      preferredLanguage: "or",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    unauthDb.collection("accounts").doc("acc_lang_1").update({
      preferredLanguage: "hi",
      updatedAt: pastDate(600),
    })
  );

  // Vendor can create & update product with offerTag + discountPercent
  await assertSucceeds(
    vendorDb.collection("products").doc("prod_offer_1").set({
      vendorId: "v_offer_1",
      vendorName: "Royal Kitchen",
      ownerAuthUid: VENDOR_UID,
      name: "Paneer Tikka Roll",
      category: "FOOD",
      foodType: "VEG",
      price: 160,
      mrpPrice: 200,
      discountPercent: 20,
      offerTag: "Chef's Deal 20% OFF",
      unit: "1 roll",
      approved: false,
      available: true,
      rating: 0,
      ratingCount: 0,
      pinCodes: ["400001"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    vendorDb.collection("products").doc("prod_offer_1").update({
      offerTag: "Buy 1 Get 1",
      discountPercent: 25,
      updatedAt: pastDate(500),
    })
  );

  // Customer order with coupon snapshot fields succeeds
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_cpn_1").set({
      customerAuthUid: "usr_acc_lang_1",
      customerAccountId: "acc_lang_1",
      customerName: "Subham Das",
      customerPhone: "9876543210",
      deliveryAddress: "Janpath, Bhubaneswar",
      pinCode: "751001",
      customerLat: 20.2961,
      customerLng: 85.8245,
      vendorId: "v_offer_1",
      vendorOwnerAuthUid: VENDOR_UID,
      vendorName: "Royal Kitchen",
      vendorLat: 20.2961,
      vendorLng: 85.8245,
      partnerAuthUid: "",
      partnerAccountId: "",
      partnerName: "",
      partnerLat: 20.2961,
      partnerLng: 85.8245,
      items: [{ productId: "prod_offer_1", name: "Paneer Tikka Roll", qty: 2, price: 160.0 }],
      subtotal: 320.0,
      deliveryFee: 25.0,
      tipAmount: 0.0,
      discountAmount: 64.0,
      appliedCouponCode: "MUMBAI20",
      appliedCouponId: "cpn_mumbai20",
      couponDiscountAmount: 64.0,
      walletDiscountAmount: 0.0,
      totalAmount: 281.0,
      commissionPercent: 12.0,
      commissionAmount: 38.4,
      vendorNetAmount: 281.6,
      partnerPayoutAmount: 35.0,
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Permanent Developer Test Login (8093432712) can get nonexistent doc and provision Customer/Vendor/Partner accounts while Admin remains locked", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  // Getting nonexistent developer test account doc MUST NOT fail with PERMISSION_DENIED
  const missingSnap = await assertSucceeds(
    unauthDb.collection("accounts").doc("acc_dev_test_8093432712").get()
  );
  if (missingSnap.exists) throw new Error("Expected nonexistent account doc");

  // Creating permanent Developer Test Customer, Vendor, and Partner accounts succeeds
  const devProfiles = [
    ["acc_dev_test_8093432712", "usr_dev_test_8093432712", "CUSTOMER"],
    ["acc_dev_test_8093432712_vendor", "usr_dev_test_8093432712_vendor", "VENDOR"],
    ["acc_dev_test_8093432712_partner", "usr_dev_test_8093432712_partner", "PARTNER"],
  ];
  for (const [docId, authUid, role] of devProfiles) {
    await assertSucceeds(
      unauthDb.collection("accounts").doc(docId).set({
        authUid,
        username: "8093432712",
        fullName: `Developer Test ${role}`,
        phone: "8093432712",
        whatsappNumber: "8093432712",
        passwordHash: "d".repeat(64),
        passwordSalt: "emokart_dev_bypass_2026",
        role,
        pinCode: "400001",
        approved: true,
        blocked: false,
        acceptedLegal: true,
        walletBalance: 0,
        referralCode: "EMODEVTEST",
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  // Provisioning approved Developer Test Store succeeds
  await assertSucceeds(
    unauthDb.collection("vendors").doc("ven_dev_test_8093432712").set({
      ownerAuthUid: "usr_dev_test_8093432712_vendor",
      accountId: "acc_dev_test_8093432712_vendor",
      shopName: "Developer Test Store",
      category: "FOOD",
      categories: ["FOOD"],
      dietaryType: "BOTH",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Fort, Mumbai",
      latitude: 18.9388,
      longitude: 72.8354,
      rating: 4.8,
      ratingCount: 1,
      approved: true,
      active: true,
      blocked: false,
      commissionRate: 12.0,
      vendorStatus: "ACTIVE",
      adminStatusOverride: "NONE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin collections remain strictly locked for unauthenticated/developer test user
  await assertFails(unauthDb.collection("admins").doc("usr_dev_test_8093432712").get());
  await assertFails(unauthDb.collection("app_settings").doc("admin_credentials").get());
});

test("Multi-gateway payment config, Admin-only encrypted vault, immutable payment_logs, and PAYMENT_PENDING retry/gateway-switch security", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  // 1. Public gateway config: Admin writes, Customer/Unauth can read, Customer CANNOT write
  const publicCfg = {
    razorpayEnabled: true,
    razorpayMode: "SANDBOX",
    razorpayKeyId: "rzp_test_sample1234",
    razorpayMethods: ["UPI", "CARD", "NETBANKING", "WALLET"],
    paytmEnabled: true,
    paytmMode: "SANDBOX",
    paytmMerchantId: "PAYTM_MID_TEST",
    paytmWebsite: "WEBSTAGING",
    paytmIndustryType: "Retail",
    paytmMethods: ["UPI", "CARD", "WALLET"],
    primaryGateway: "RAZORPAY",
    allowCustomerChoice: true,
    paymentBackendBaseUrl: "https://payments.emokart.example.com",
    updatedAt: now,
  };
  await assertFails(custDb.collection("app_settings").doc("payment_gateways_public").set(publicCfg));
  await assertSucceeds(adminDb.collection("app_settings").doc("payment_gateways_public").set(publicCfg));
  await assertSucceeds(custDb.collection("app_settings").doc("payment_gateways_public").get());
  await assertSucceeds(unauthDb.collection("app_settings").doc("payment_gateways_public").get());

  // 2. Admin-only encrypted secrets vault: strictly locked to Admin
  const secretVault = {
    razorpayKeySecretEnc: "v1:salt:iv:ciphertext_rzp",
    razorpayKeySecretMask: "••••••1234",
    razorpayWebhookSecretEnc: "v1:salt:iv:ciphertext_wh",
    razorpayWebhookSecretMask: "••••••9999",
    paytmMerchantKeyEnc: "v1:salt:iv:ciphertext_ptm",
    paytmMerchantKeyMask: "••••••5678",
    paytmWebhookSecretEnc: "",
    paytmWebhookSecretMask: "",
    encryptionVersion: "AES-256-GCM-v1",
    updatedAt: now,
  };
  await assertFails(custDb.collection("admin_gateway_secrets").doc("payment_gateways").set(secretVault));
  await assertFails(unauthDb.collection("admin_gateway_secrets").doc("payment_gateways").get());
  await assertSucceeds(adminDb.collection("admin_gateway_secrets").doc("payment_gateways").set(secretVault));
  await assertSucceeds(adminDb.collection("admin_gateway_secrets").doc("payment_gateways").get());
  await assertFails(custDb.collection("admin_gateway_secrets").doc("payment_gateways").get());
  await assertFails(vendorDb.collection("admin_gateway_secrets").doc("payment_gateways").get());

  // 3. Customer creates PAYMENT_PENDING order; vendor cannot accept unpaid order; customer can switch gateway & confirm
  await assertSucceeds(
    custDb.collection("orders").doc("ord_gw_1").set({
      customerAuthUid: CUSTOMER_UID,
      customerAccountId: "acc_c1",
      customerName: "Aarav",
      customerPhone: "9811112222",
      deliveryAddress: "14 Horniman Circle, Fort",
      pinCode: "400001",
      customerLat: 18.932,
      customerLng: 72.834,
      vendorId: "v_1",
      vendorOwnerAuthUid: VENDOR_UID,
      vendorName: "Spice Garden",
      vendorLat: 18.938,
      vendorLng: 72.835,
      partnerAuthUid: "",
      partnerAccountId: "",
      partnerName: "",
      partnerLat: 18.938,
      partnerLng: 72.835,
      items: [{ productId: "p_1", name: "Paneer Biryani", qty: 1, price: 249.0 }],
      subtotal: 249.0,
      deliveryFee: 25.0,
      tipAmount: 0.0,
      discountAmount: 0.0,
      totalAmount: 274.0,
      commissionPercent: 15.0,
      commissionAmount: 37.35,
      vendorNetAmount: 211.65,
      partnerPayoutAmount: 35.0,
      paymentMethod: "RAZORPAY",
      paymentGateway: "RAZORPAY",
      paymentSubMethod: "UPI",
      gatewayMode: "SANDBOX",
      gatewayOrderId: "order_rzp_123",
      paymentStatus: "PENDING_PAYMENT",
      status: "PAYMENT_PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Vendor cannot accept an unpaid PAYMENT_PENDING order
  await assertFails(
    vendorDb.collection("orders").doc("ord_gw_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(400),
    })
  );

  // Customer switches to PAYTM on retry without tampering with totalAmount
  await assertSucceeds(
    custDb.collection("orders").doc("ord_gw_1").update({
      paymentMethod: "PAYTM",
      paymentGateway: "PAYTM",
      paymentSubMethod: "CARD",
      gatewayOrderId: "EMK_ORD_GW_1",
      paymentStatus: "FAILED",
      paymentFailureReason: "Razorpay checkout cancelled",
      updatedAt: pastDate(300),
    })
  );

  // Customer cannot tamper with totalAmount during retry
  await assertFails(
    custDb.collection("orders").doc("ord_gw_1").update({
      totalAmount: 1.0,
      updatedAt: pastDate(250),
    })
  );

  // 4. Payment transaction logs: customer can create/update own payment status, cannot tamper with amount or delete, Admin can refund
  await assertSucceeds(
    custDb.collection("payment_logs").doc("plog_1").set({
      orderId: "ord_gw_1",
      customerAuthUid: CUSTOMER_UID,
      customerName: "Aarav",
      vendorId: "v_1",
      vendorName: "Spice Garden",
      gateway: "PAYTM",
      mode: "SANDBOX",
      paymentMethod: "CARD",
      status: "PENDING",
      amount: 274.0,
      currency: "INR",
      gatewayOrderId: "EMK_ORD_GW_1",
      gatewayPaymentId: "",
      signatureVerified: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    custDb.collection("payment_logs").doc("plog_1").update({
      amount: 1.0,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(custDb.collection("payment_logs").doc("plog_1").delete());
  await assertSucceeds(
    adminDb.collection("payment_logs").doc("plog_1").update({
      status: "REFUNDED",
      refundId: "rfnd_test_001",
      refundAmount: 274.0,
      refundReason: "Customer requested cancellation",
      updatedAt: pastDate(100),
    })
  );
});

test("Order-and-cancel abuse protection: immutable cancellationLogs, tamper-proof monotonic escalation, server-clock order & COD blocking, and Admin controls", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherCustDb = testEnv.authenticatedContext("other_cust_888").firestore();
  const now = pastDate();

  const makeOrderPayload = (overrides = {}) => ({
    customerAuthUid: CUSTOMER_UID,
    customerAccountId: "acc_abuse_1",
    customerName: "Rohan Mehta",
    customerPhone: "9811112222",
    deliveryAddress: "14 Horniman Circle, Fort",
    pinCode: "400001",
    customerLat: 18.932,
    customerLng: 72.834,
    vendorId: "v_1",
    vendorOwnerAuthUid: VENDOR_UID,
    vendorName: "Spice Garden",
    vendorLat: 18.938,
    vendorLng: 72.835,
    partnerAuthUid: "",
    partnerAccountId: "",
    partnerName: "",
    partnerLat: 18.938,
    partnerLng: 72.835,
    items: [{ productId: "p_1", name: "Paneer Biryani", qty: 1, price: 249.0 }],
    subtotal: 249.0,
    deliveryFee: 25.0,
    tipAmount: 0.0,
    discountAmount: 0.0,
    totalAmount: 274.0,
    commissionPercent: 15.0,
    commissionAmount: 37.35,
    vendorNetAmount: 211.65,
    partnerPayoutAmount: 35.0,
    paymentMethod: "COD",
    status: "PLACED",
    createdAt: pastDate(1500),
    updatedAt: pastDate(1500),
    ...overrides,
  });

  // 1. Customer registers clean account (tampered initial anti-abuse fields rejected)
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_bad").set({
      authUid: CUSTOMER_UID,
      username: "rohan_bad",
      fullName: "Rohan Mehta",
      phone: "9811112222",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt12345",
      role: "CUSTOMER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMOABU0",
      cancellationCount24h: 2,
      codDisabled: false,
      isFlagged: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    custDb.collection("accounts").doc("acc_abuse_1").set({
      authUid: CUSTOMER_UID,
      username: "rohan_m",
      fullName: "Rohan Mehta",
      phone: "9811112222",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt12345",
      role: "CUSTOMER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMOABU1",
      cancellationCount24h: 0,
      codDisabled: false,
      isFlagged: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Customer places an order, cancels it, and records an immutable cancellationLog
  await assertSucceeds(
    custDb.collection("orders").doc("ord_abuse_1").set(makeOrderPayload())
  );
  await assertSucceeds(
    custDb.collection("orders").doc("ord_abuse_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_abuse_1").collection("cancellationLogs").doc("clg_1").set({
      accountId: "acc_abuse_1",
      userAuthUid: CUSTOMER_UID,
      orderId: "ord_abuse_1",
      vendorName: "Spice Garden",
      orderTotal: 274.0,
      orderStatusAtCancel: "pending",
      reason: "Changed my mind",
      orderCreatedAt: pastDate(1500),
      timestamp: pastDate(900),
    })
  );

  // Cancellation logs are strictly immutable (no update/delete even by owner or admin)
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").collection("cancellationLogs").doc("clg_1").update({
      reason: "Erased evidence",
    })
  );
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").collection("cancellationLogs").doc("clg_1").delete()
  );
  await assertFails(
    otherCustDb.collection("accounts").doc("acc_abuse_1").collection("cancellationLogs").doc("clg_1").get()
  );

  // 3. Monotonic anti-abuse escalation succeeds (setting 24h blockedUntil + isFlagged + codDisabled)
  const block24hFromNow = new Date(Date.now() + 24 * 60 * 60 * 1000);
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_abuse_1").update({
      cancellationCount24h: 3,
      lastCancellationAt: pastDate(800),
      blockedUntil: block24hFromNow,
      codDisabled: true,
      isFlagged: true,
      updatedAt: pastDate(800),
    })
  );

  // 4. Customer CANNOT tamper with blockedUntil, codDisabled, isFlagged, or cancellationCount24h
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").update({
      blockedUntil: null,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").update({
      codDisabled: false,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").update({
      isFlagged: false,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").update({
      cancellationCount24h: 0,
      lastCancellationAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  // Shortening blockedUntil to 1 minute from now fails
  await assertFails(
    custDb.collection("accounts").doc("acc_abuse_1").update({
      cancellationCount24h: 3,
      lastCancellationAt: pastDate(450),
      blockedUntil: new Date(Date.now() + 60 * 1000),
      codDisabled: true,
      isFlagged: true,
      updatedAt: pastDate(450),
    })
  );

  // 5. Server-clock order enforcement: while blockedUntil is in the future, ALL orders fail (even UPI)
  await assertFails(
    custDb.collection("orders").doc("ord_blocked_cod").set(makeOrderPayload({ paymentMethod: "COD" }))
  );
  await assertFails(
    custDb.collection("orders").doc("ord_blocked_upi").set(makeOrderPayload({ paymentMethod: "UPI" }))
  );

  // 6. Admin resets warnings / unblocks cooldown while keeping codDisabled = true
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_abuse_1").update({
      cancellationCount24h: 0,
      blockedUntil: null,
      isFlagged: false,
      blocked: false,
      updatedAt: pastDate(300),
    })
  );

  // With cooldown cleared but codDisabled == true, COD still FAILS while UPI SUCCEEDS
  await assertFails(
    custDb.collection("orders").doc("ord_cod_denied").set(makeOrderPayload({ paymentMethod: "COD" }))
  );
  await assertSucceeds(
    custDb.collection("orders").doc("ord_upi_allowed").set(makeOrderPayload({ paymentMethod: "UPI" }))
  );

  // 7. Admin re-enables COD -> COD order now SUCCEEDS
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_abuse_1").update({
      codDisabled: false,
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    custDb.collection("orders").doc("ord_cod_restored").set(makeOrderPayload({ paymentMethod: "COD" }))
  );

  // 8. Admin reads cancellationLogs and permanently suspends user -> orders blocked again
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_abuse_1").collection("cancellationLogs").get()
  );
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_abuse_1").update({
      blocked: true,
      isFlagged: true,
      codDisabled: true,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    custDb.collection("orders").doc("ord_suspended_fail").set(makeOrderPayload({ paymentMethod: "UPI" }))
  );
});

test("Stage-based cancellation policy, tamper-proof pendingCancellationFee settlement, and suspicious partner alerts", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  // 1. Only Admin can write app_settings/cancellation_policy; public can read it
  await assertFails(
    custDb.collection("app_settings").doc("cancellation_policy").set({
      enabled: true,
      freeBeforeVendorAccept: true,
      afterAcceptPercent: 10.0,
      afterPreparingPercent: 50.0,
      afterReadyOrPickedUpPercent: 100.0,
      flatMinimumFee: 20.0,
      maxPenaltyCap: 250.0,
      notifyVendorOnSuspiciousCancel: true,
      notifyRiderOnSuspiciousCancel: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_settings").doc("cancellation_policy").set({
      enabled: true,
      freeBeforeVendorAccept: true,
      afterAcceptPercent: 10.0,
      afterPreparingPercent: 50.0,
      afterReadyOrPickedUpPercent: 100.0,
      flatMinimumFee: 20.0,
      maxPenaltyCap: 250.0,
      notifyVendorOnSuspiciousCancel: true,
      notifyRiderOnSuspiciousCancel: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(unauthDb.collection("app_settings").doc("cancellation_policy").get());

  // 2. Seed clean customer account & order
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_fee_1").set({
      authUid: CUSTOMER_UID,
      username: "stage_fee_cust",
      fullName: "Stage Fee Customer",
      phone: "9812345001",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt_fee_1",
      role: "CUSTOMER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0.0,
      referralCode: "EMOFEE1",
      cancellationCount24h: 0,
      codDisabled: false,
      isFlagged: false,
      pendingCancellationFee: 0.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  const makeFeeOrder = (overrides = {}) => ({
    customerAuthUid: CUSTOMER_UID,
    customerAccountId: "acc_fee_1",
    customerName: "Stage Fee Customer",
    customerPhone: "9812345001",
    deliveryAddress: "22 Marine Drive",
    pinCode: "400001",
    customerLat: 18.94,
    customerLng: 72.82,
    vendorId: "v_fee",
    vendorOwnerAuthUid: VENDOR_UID,
    vendorName: "Spice Garden",
    vendorLat: 18.93,
    vendorLng: 72.83,
    partnerAuthUid: "",
    partnerAccountId: "",
    partnerName: "",
    partnerLat: 18.93,
    partnerLng: 72.83,
    items: [{ productId: "p_1", name: "Biryani", qty: 1, price: 300.0 }],
    subtotal: 300.0,
    deliveryFee: 25.0,
    tipAmount: 0.0,
    discountAmount: 0.0,
    totalAmount: 325.0,
    commissionPercent: 15.0,
    commissionAmount: 45.0,
    vendorNetAmount: 255.0,
    partnerPayoutAmount: 25.0,
    paymentMethod: "UPI",
    cancellationFeeAmount: 0.0,
    previousCancellationFeeDue: 0.0,
    status: "PLACED",
    createdAt: pastDate(1500),
    updatedAt: pastDate(1500),
    ...overrides,
  });

  await assertSucceeds(custDb.collection("orders").doc("ord_fee_1").set(makeFeeOrder()));

  // Vendor marks PREPARING, then customer cancels with ₹150 stage cancellation fee
  await assertSucceeds(
    vendorDb.collection("orders").doc("ord_fee_1").update({
      status: "PREPARING",
      updatedAt: pastDate(1200),
    })
  );
  await assertSucceeds(
    custDb.collection("orders").doc("ord_fee_1").update({
      status: "CANCELLED",
      cancellationFeeAmount: 150.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_fee_1").collection("cancellationLogs").doc("clg_fee_1").set({
      accountId: "acc_fee_1",
      userAuthUid: CUSTOMER_UID,
      orderId: "ord_fee_1",
      vendorName: "Spice Garden",
      orderTotal: 325.0,
      orderStatusAtCancel: "preparing",
      reason: "Changed my mind",
      cancellationFeeAmount: 150.0,
      suspiciousAlertSent: true,
      orderCreatedAt: pastDate(1500),
      timestamp: pastDate(900),
    })
  );

  // Escalate pendingCancellationFee monotonically to ₹150
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_fee_1").update({
      cancellationCount24h: 1,
      lastCancellationAt: pastDate(800),
      codDisabled: false,
      isFlagged: false,
      pendingCancellationFee: 150.0,
      updatedAt: pastDate(800),
    })
  );

  // Send SUSPICIOUS_CANCEL_ALERT to Vendor -> allowed; Vendor reads it
  await assertSucceeds(
    custDb.collection("notifications").doc("notif_susp_v1").set({
      recipientAuthUid: VENDOR_UID,
      orderId: "ord_fee_1",
      title: "Suspicious Cancel Alert • Stop Prep",
      body: "Customer cancelled during PREPARING stage. Penalty ₹150 applied.",
      type: "SUSPICIOUS_CANCEL_ALERT",
      read: false,
      createdAt: pastDate(750),
    })
  );
  await assertSucceeds(vendorDb.collection("notifications").doc("notif_susp_v1").get());

  // 3. Tamper-proof checks: customer CANNOT clear or lower pendingCancellationFee directly
  await assertFails(
    custDb.collection("accounts").doc("acc_fee_1").update({
      pendingCancellationFee: 0.0,
      updatedAt: pastDate(600),
    })
  );
  await assertFails(
    custDb.collection("accounts").doc("acc_fee_1").update({
      pendingCancellationFee: 0.0,
      lastFeeSettledOrderId: "ord_nonexistent",
      updatedAt: pastDate(600),
    })
  );

  // 4. New order WITHOUT paying previousCancellationFeeDue >= 150 MUST FAIL
  await assertFails(
    custDb.collection("orders").doc("ord_skip_fee").set(makeFeeOrder({ previousCancellationFeeDue: 0.0 }))
  );
  await assertFails(
    custDb.collection("orders").doc("ord_underpay_fee").set(makeFeeOrder({ previousCancellationFeeDue: 100.0 }))
  );

  // 5. New order INCLUDING previousCancellationFeeDue == 150 SUCCEEDS and unlocks valid settlement
  await assertSucceeds(
    custDb.collection("orders").doc("ord_settle_1").set(
      makeFeeOrder({ previousCancellationFeeDue: 150.0, totalAmount: 475.0, createdAt: pastDate(300), updatedAt: pastDate(300) })
    )
  );
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_fee_1").update({
      pendingCancellationFee: 0.0,
      lastFeeSettledOrderId: "ord_settle_1",
      updatedAt: pastDate(250),
    })
  );

  // 6. Anti-replay: if another fee is accrued, reusing ord_settle_1 to clear it MUST FAIL
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_fee_1").update({
      cancellationCount24h: 2,
      lastCancellationAt: pastDate(200),
      codDisabled: false,
      isFlagged: false,
      pendingCancellationFee: 50.0,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    custDb.collection("accounts").doc("acc_fee_1").update({
      pendingCancellationFee: 0.0,
      lastFeeSettledOrderId: "ord_settle_1",
      updatedAt: pastDate(150),
    })
  );

  // 7. Admin can waive pendingCancellationFee at any time
  await assertSucceeds(
    adminDb.collection("accounts").doc("acc_fee_1").update({
      pendingCancellationFee: 0.0,
      updatedAt: pastDate(100),
    })
  );
});

test("Startup public app_settings gets and filtered catalog lists succeed unauthenticated", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const publicSettings = [
    "commission_engine",
    "payment_gateways_public",
    "refer_earn",
    "maps_config",
    "customer_filters",
    "legal",
    "delivery_settings",
    "cancellation_policy",
    "upi_config",
    "partner_payout_config",
    "vendor_commission_config",
  ];
  for (const settingId of publicSettings) {
    await assertSucceeds(unauth.collection("app_settings").doc(settingId).get());
  }
  await assertSucceeds(unauth.collection("products").where("approved", "==", true).get());
  await assertSucceeds(unauth.collection("catalog_categories").where("active", "==", true).get());
  await assertSucceeds(unauth.collection("catalog_subcategories").where("active", "==", true).get());
  await assertSucceeds(unauth.collection("vendors").where("approved", "==", true).get());
  await assertSucceeds(unauth.collection("app_banners").where("active", "==", true).get());
  await assertSucceeds(unauth.collection("coupons").where("active", "==", true).get());
  // Missing public catalog doc get should return exists == false cleanly (not PERMISSION_DENIED)
  await assertSucceeds(unauth.collection("products").doc("nonexistent_prod").get());
  await assertSucceeds(unauth.collection("catalog_categories").doc("nonexistent_cat").get());
  await assertSucceeds(unauth.collection("app_banners").doc("nonexistent_banner").get());
});

test("Notification dismiss/read state and per-user notification_states cursor enforce strict ownership", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const now = pastDate(2000);

  // Create notification with new optional collapseKey/targetRole/orderStatus/expiresAtMillis/dismissed fields
  await assertSucceeds(
    otherDb.collection("notifications").doc("notif_live_1").set({
      recipientAuthUid: CUSTOMER_UID,
      orderId: "ord_901",
      title: "Order Preparing",
      body: "Kitchen started preparing your order.",
      type: "PREPARING",
      read: false,
      dismissed: false,
      collapseKey: "order_ord_901_PREPARING",
      targetRole: "CUSTOMER",
      orderStatus: "PREPARING",
      expiresAtMillis: Date.now() + 900000,
      createdAt: now,
    })
  );

  // Recipient can mark notification read and dismissed
  await assertSucceeds(
    custDb.collection("notifications").doc("notif_live_1").update({
      read: true,
      dismissed: true,
    })
  );

  // Cross-user cannot tamper with another user's notification read/dismissed state
  await assertFails(
    otherDb.collection("notifications").doc("notif_live_1").update({
      read: false,
      dismissed: false,
    })
  );

  // Per-user notification_states cursor: owner can write & read
  await assertSucceeds(
    custDb.collection("notification_states").doc(CUSTOMER_UID).set({
      lastSeenNotificationId: "notif_live_1",
      lastReadAtMillis: Date.now(),
      lastSessionTimestampMillis: Date.now(),
      seenNotificationIds: ["notif_live_1"],
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    custDb.collection("notification_states").doc(CUSTOMER_UID).get()
  );

  // Cross-user cannot read or overwrite another customer's notification_states
  await assertFails(
    otherDb.collection("notification_states").doc(CUSTOMER_UID).get()
  );
  await assertFails(
    otherDb.collection("notification_states").doc(CUSTOMER_UID).set({
      lastSeenNotificationId: "hacked",
      lastReadAtMillis: 0,
      lastSessionTimestampMillis: 0,
      seenNotificationIds: [],
      updatedAt: pastDate(500),
    })
  );
});

test("Two-way sync_events RBAC and Play-compliant app_settings/app_release validation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext("cust_other_999").firestore();
  const now = pastDate();

  const validRelease = {
    minSupportedVersionCode: 2,
    latestVersionCode: 4,
    recommendedUpdateMode: "FLEXIBLE",
    maintenanceMode: false,
    maintenanceTitle: "Scheduled Maintenance",
    maintenanceMessage: "Back soon.",
    updateTitle: "Update Available",
    updateMessage: "Install the latest build on Google Play.",
    releaseNotes: "Performance improvements",
    playStorePackageName: "com.aistudio.emokart.xkqtzm",
    playRecoveryPromptEnabled: true,
    catalogRevision: 1,
    updatedAt: now,
  };

  // Non-admin cannot write app_settings/app_release
  await assertFails(
    custDb.collection("app_settings").doc("app_release").set(validRelease)
  );

  // Admin cannot publish an external APK URL or invalid package ID (Play DCL/sideload guard)
  await assertFails(
    adminDb.collection("app_settings").doc("app_release").set({
      ...validRelease,
      playStorePackageName: "https://evil.example.com/app.apk",
    })
  );

  // Admin cannot set latestVersionCode < minSupportedVersionCode
  await assertFails(
    adminDb.collection("app_settings").doc("app_release").set({
      ...validRelease,
      minSupportedVersionCode: 5,
      latestVersionCode: 3,
    })
  );

  // Verified Admin can publish valid Play release metadata
  await assertSucceeds(
    adminDb.collection("app_settings").doc("app_release").set(validRelease)
  );

  // All clients (including unauthenticated pre-login splash) can read app_settings/app_release
  await assertSucceeds(
    unauthDb.collection("app_settings").doc("app_release").get()
  );

  // Verified Admin can broadcast GLOBAL sync_events
  await assertSucceeds(
    adminDb.collection("sync_events").doc("idem_apprelease_001").set({
      idempotencyKey: "idem_apprelease_001",
      scope: "GLOBAL",
      eventType: "RELEASE_UPDATED",
      entityType: "APP_RELEASE",
      entityId: "app_release",
      actorRole: "ADMIN",
      actorAuthUid: ADMIN_UID,
      summary: "Published Play release v2-v4",
      createdAt: now,
    })
  );

  // Customer cannot broadcast GLOBAL sync_events
  await assertFails(
    custDb.collection("sync_events").doc("idem_fake_global").set({
      idempotencyKey: "idem_fake_global",
      scope: "GLOBAL",
      eventType: "RELEASE_UPDATED",
      entityType: "APP_RELEASE",
      entityId: "app_release",
      actorRole: "CUSTOMER",
      actorAuthUid: CUSTOMER_UID,
      summary: "Spoofed broadcast",
      createdAt: now,
    })
  );

  // Customer can emit USER_TO_ADMIN sync_events scoped to their own UID
  await assertSucceeds(
    custDb.collection("sync_events").doc("idem_support_001").set({
      idempotencyKey: "idem_support_001",
      scope: "USER_TO_ADMIN",
      eventType: "USER_MUTATION",
      entityType: "SUPPORT_TICKET",
      entityId: "tkt_101",
      actorRole: "CUSTOMER",
      actorAuthUid: CUSTOMER_UID,
      summary: "Support ticket synced to admin",
      createdAt: now,
    })
  );

  // Customer cannot spoof another user's actorAuthUid
  await assertFails(
    otherDb.collection("sync_events").doc("idem_spoof_uid").set({
      idempotencyKey: "idem_spoof_uid",
      scope: "USER_TO_ADMIN",
      eventType: "USER_MUTATION",
      entityType: "SUPPORT_TICKET",
      entityId: "tkt_102",
      actorRole: "CUSTOMER",
      actorAuthUid: CUSTOMER_UID,
      summary: "Spoofed UID",
      createdAt: now,
    })
  );

  // sync_events are immutable once created (no updates even by creator)
  await assertFails(
    custDb.collection("sync_events").doc("idem_support_001").update({
      summary: "Tampered summary",
    })
  );

  // Only Admin can read USER_TO_ADMIN events; customers can read GLOBAL events
  await assertSucceeds(
    custDb.collection("sync_events").doc("idem_apprelease_001").get()
  );
  await assertFails(
    otherDb.collection("sync_events").doc("idem_support_001").get()
  );
  await assertSucceeds(
    adminDb.collection("sync_events").doc("idem_support_001").get()
  );
});

test("Google Play Console Review Admin dynamic authorization, live cloud sync, secret isolation, and instant revocation", async () => {
  const REVIEWER_UID = "play_reviewer_uid_001";
  const REVIEWER_EMAIL = "play.reviewer@google-test.example.com";
  const now = pastDate();

  const primaryAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "emokart27@gmail.com",
    email_verified: true,
  }).firestore();
  const reviewerDb = testEnv.authenticatedContext(REVIEWER_UID, {
    email: REVIEWER_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "cust@example.com",
    email_verified: true,
  }).firestore();

  // Before authorization, reviewer cannot perform Admin writes or reads
  await assertFails(
    reviewerDb.collection("admin_audit_logs").limit(1).get()
  );

  // Customer cannot self-authorize into /authorized_review_admins
  await assertFails(
    custDb.collection("authorized_review_admins").doc("cust@example.com").set({
      email: "cust@example.com",
      label: "Unauthorized",
      addedByEmail: "cust@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Primary Admin authorizes the Google Play Console reviewer account
  await assertSucceeds(
    primaryAdminDb.collection("authorized_review_admins").doc(REVIEWER_EMAIL).set({
      email: REVIEWER_EMAIL,
      label: "Google Play Console Review Team",
      addedByEmail: "emokart27@gmail.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Authorized Play Reviewer can read own marker and verify live Admin RBAC
  await assertSucceeds(
    reviewerDb.collection("authorized_review_admins").doc(REVIEWER_EMAIL).get()
  );
  await assertSucceeds(
    reviewerDb.collection("admin_audit_logs").limit(1).get()
  );

  // Authorized Play Reviewer has full LIVE Cloud Firestore Admin Sync on app_release & sync_events
  await assertSucceeds(
    reviewerDb.collection("app_settings").doc("app_release").set({
      minSupportedVersionCode: 1,
      latestVersionCode: 5,
      recommendedUpdateMode: "FLEXIBLE",
      maintenanceMode: false,
      maintenanceTitle: "Scheduled Maintenance",
      maintenanceMessage: "Brief maintenance in progress.",
      updateTitle: "Play Review Update",
      updateMessage: "Verified Play Console update sync.",
      releaseNotes: "Play review live cloud sync verification.",
      playStorePackageName: "com.aistudio.emokart.xkqtzm",
      playRecoveryPromptEnabled: true,
      catalogRevision: 9,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    reviewerDb.collection("sync_events").doc("idem_play_review_sync_001").set({
      idempotencyKey: "idem_play_review_sync_001",
      scope: "GLOBAL",
      eventType: "RELEASE_UPDATED",
      entityType: "APP_RELEASE",
      entityId: "app_release",
      actorRole: "ADMIN",
      actorAuthUid: REVIEWER_UID,
      summary: "Play Console reviewer verified live cloud sync",
      createdAt: now,
    })
  );

  // LEAST-PRIVILEGE & PLAY POLICY ISOLATION:
  // Reviewer CANNOT read/write private payment gateway secrets, Primary Admin credentials,
  // permanent /admins/{uid} markers, or /authorized_review_admins list/writes
  await assertFails(
    reviewerDb.collection("admin_gateway_secrets").doc("payment_gateways").get()
  );
  await assertFails(
    reviewerDb.collection("app_settings").doc("admin_credentials").get()
  );
  await assertFails(
    reviewerDb.collection("app_settings").get()
  );
  await assertFails(
    reviewerDb.collection("admins").doc(REVIEWER_UID).set({
      userId: REVIEWER_UID,
      email: REVIEWER_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    reviewerDb.collection("authorized_review_admins").get()
  );
  await assertFails(
    reviewerDb.collection("authorized_review_admins").doc("other@example.com").set({
      email: "other@example.com",
      label: "Escalated",
      addedByEmail: REVIEWER_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // INSTANT REVOCATION: Once Primary Admin deletes the doc, reviewer immediately loses Admin access
  await assertSucceeds(
    primaryAdminDb.collection("authorized_review_admins").doc(REVIEWER_EMAIL).delete()
  );
  await assertFails(
    reviewerDb.collection("admin_audit_logs").limit(1).get()
  );
  await assertFails(
    reviewerDb.collection("sync_events").doc("idem_play_review_after_revoke").set({
      idempotencyKey: "idem_play_review_after_revoke",
      scope: "GLOBAL",
      eventType: "RELEASE_UPDATED",
      entityType: "APP_RELEASE",
      entityId: "app_release",
      actorRole: "ADMIN",
      actorAuthUid: REVIEWER_UID,
      summary: "Should fail after revocation",
      createdAt: now,
    })
  );
});

test("Google-signed-in Admin switching to Customer/Vendor/Partner account can place COD orders, chat, rate, and submit tickets while non-admin spoofing is denied", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("random_google_user_999", {
    email: "random@example.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  const custUid = "usr_acc_cust_cod_38";
  const custAccId = "acc_cust_cod_38";
  const vendorUid = "usr_acc_ven_cod_38";

  // Seed customer account without optional anti-abuse fields
  await assertSucceeds(
    unauthDb.collection("accounts").doc(custAccId).set({
      authUid: custUid,
      username: "gujarat_cust",
      fullName: "Mahesh Patel",
      phone: "9876543210",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt12345",
      role: "CUSTOMER",
      pinCode: "380001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMOGUJ38",
      createdAt: now,
      updatedAt: now,
    })
  );

  const fullCodOrder = {
    customerAuthUid: custUid,
    customerAccountId: custAccId,
    customerName: "Mahesh Patel",
    customerPhone: "9876543210",
    deliveryAddress: "12 Market Road, Ahmedabad",
    pinCode: "380001",
    customerLat: 23.0225,
    customerLng: 72.5714,
    vendorId: "ven_guj_1",
    vendorOwnerAuthUid: vendorUid,
    vendorName: "Fresh Mart",
    vendorLat: 23.028,
    vendorLng: 72.572,
    partnerAuthUid: "",
    partnerAccountId: "",
    partnerName: "",
    partnerLat: 23.028,
    partnerLng: 72.572,
    items: [{ productId: "p_1", name: "Thali", qty: 1, price: 200.0 }],
    subtotal: 200.0,
    deliveryFee: 20.0,
    tipAmount: 20.0,
    discountAmount: 0.0,
    couponDiscountAmount: 0.0,
    walletDiscountAmount: 0.0,
    totalAmount: 255.0,
    commissionPercent: 15.0,
    commissionAmount: 30.0,
    vendorNetAmount: 170.0,
    vendorCommissionModel: "PERCENTAGE",
    vendorFlatCommissionFee: 0.0,
    vendorCalculationBase: "SUBTOTAL",
    vendorUsedCustomOverride: false,
    vendorRefundAmount: 0.0,
    partnerCommissionPercent: 0.0,
    partnerCommissionAmount: 0.0,
    partnerPayoutAmount: 35.0,
    paymentMethod: "COD",
    distanceKm: 0.7,
    platformFee: 5.0,
    packagingFee: 0.0,
    orderGstPercent: 5.0,
    orderGstAmount: 10.0,
    cancellationFeeAmount: 0.0,
    previousCancellationFeeDue: 0.0,
    surgeMultiplier: 1.0,
    waitingPay: 0.0,
    gstAmount: 10.0,
    tcsAmount: 0.0,
    vendorTdsAmount: 0.0,
    riderTdsAmount: 0.0,
    promoPlatformShare: 0.0,
    promoVendorShare: 0.0,
    platformNetRevenue: 25.0,
    partnerBasePay: 20.0,
    partnerDistancePay: 0.0,
    partnerBillableKm: 0.7,
    partnerIncentiveAmount: 0.0,
    partnerSurgeBonusAmount: 0.0,
    partnerExtrasAmount: 0.0,
    partnerCommissionType: "PERCENTAGE",
    partnerGrossPay: 35.0,
    partnerWaitingMinutes: 0,
    partnerPayoutSnapshot: { baseDeliveryAmount: 20.0, perKmRate: 9.0 },
    codCollected: false,
    deliveryOtp: "4821",
    otpVerified: false,
    offeredPartnerAuthUid: "",
    offeredPartnerAccountId: "",
    offerExpiresAtMillis: 0,
    declinedPartnerUids: [],
    paymentStatus: "PENDING_COD",
    status: "PLACED",
    createdAt: now,
    updatedAt: now,
  };

  // Non-admin Google user CANNOT spoof another customer's usr_acc_... order
  await assertFails(
    spoofDb.collection("orders").doc("ord_spoof_cod_38").set(fullCodOrder)
  );

  // Regular non-Google customer CAN place full COD order
  await assertSucceeds(
    unauthDb.collection("orders").doc("ord_unauth_cod_38").set(fullCodOrder)
  );

  // Admin whose Google session is active on device switching into Customer account CAN place full COD order
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_admin_switch_cod_38").set(fullCodOrder)
  );

  // Admin switching into Customer/Vendor account CAN also send chat, rate, open support ticket, and request withdrawal
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_admin_switch_cod_38").collection("messages").doc("msg_1").set({
      orderId: "ord_admin_switch_cod_38",
      channel: "CUSTOMER_VENDOR",
      participantAuthUids: [custUid, vendorUid],
      senderAuthUid: custUid,
      senderName: "Mahesh Patel",
      senderRole: "CUSTOMER",
      text: "Please pack extra chutney",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("ratings").doc("rat_admin_switch_38").set({
      orderId: "ord_admin_switch_cod_38",
      vendorId: "ven_guj_1",
      productId: "p_1",
      customerAuthUid: custUid,
      customerName: "Mahesh Patel",
      stars: 5,
      comment: "Great food",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_admin_switch_38").set({
      userAuthUid: custUid,
      userName: "Mahesh Patel",
      userRole: "CUSTOMER",
      subject: "Delivery question",
      message: "Need update on delivery",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_admin_switch_38").set({
      requesterAuthUid: vendorUid,
      accountId: "acc_ven_38",
      requesterName: "Fresh Mart",
      role: "VENDOR",
      amount: 170.0,
      upiOrBank: "freshmart@upi",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Vendor can update automatic store schedule, weekly open/close days, and order prep time within valid bounds", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const otherVendorDb = testEnv.authenticatedContext("other_vendor_999").firestore();
  const now = pastDate();

  await assertSucceeds(
    adminDb.collection("vendors").doc("ven_sched_test").set({
      ownerAuthUid: VENDOR_UID,
      accountId: "acc_ven_sched",
      shopName: "Aaharee Spice Kitchen",
      category: "FOOD",
      categories: ["FOOD"],
      dietaryType: "BOTH",
      pinCode: "400001",
      servicePinCodes: ["400001"],
      locality: "Fort, Mumbai",
      latitude: 19.076,
      longitude: 72.8777,
      rating: 4.7,
      ratingCount: 12,
      approved: true,
      active: true,
      blocked: false,
      vendorStatus: "ACTIVE",
      adminStatusOverride: "NONE",
      operatingHours: "09:00 AM - 11:00 PM",
      autoScheduleEnabled: false,
      openingTimeMinutes: 540,
      closingTimeMinutes: 1380,
      openDaysOfWeek: ["MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"],
      deliveryRadiusKm: 8.0,
      defaultPrepTimeMinutes: 20,
      commissionRate: 12.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    vendorDb.collection("vendors").doc("ven_sched_test").update({
      autoScheduleEnabled: true,
      openingTimeMinutes: 600,
      closingTimeMinutes: 1320,
      openDaysOfWeek: ["MON", "TUE", "WED", "THU", "FRI", "SAT"],
      operatingHours: "10:00 AM - 10:00 PM • Closed Sun",
      defaultPrepTimeMinutes: 30,
      updatedAt: now,
    })
  );

  await assertFails(
    vendorDb.collection("vendors").doc("ven_sched_test").update({
      openingTimeMinutes: 1500,
      updatedAt: now,
    })
  );

  await assertFails(
    vendorDb.collection("vendors").doc("ven_sched_test").update({
      defaultPrepTimeMinutes: 2,
      updatedAt: now,
    })
  );

  await assertFails(
    otherVendorDb.collection("vendors").doc("ven_sched_test").update({
      autoScheduleEnabled: false,
      defaultPrepTimeMinutes: 45,
      updatedAt: now,
    })
  );
});

test("Live chat allowed ONLY for active orders; denied before order, PAYMENT_PENDING, CANCELLED, DELIVERED, and REFUNDED", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const now = pastDate();

  const makeOrder = (status) => ({
    customerAuthUid: CUSTOMER_UID,
    customerAccountId: "acc_c_chat_rule",
    customerName: "Aarav",
    customerPhone: "9820112233",
    deliveryAddress: "14 Horniman Circle",
    pinCode: "400001",
    customerLat: 18.932,
    customerLng: 72.834,
    vendorId: "v_chat_rule",
    vendorOwnerAuthUid: VENDOR_UID,
    vendorName: "Spice Garden",
    vendorLat: 18.938,
    vendorLng: 72.835,
    partnerAuthUid: PARTNER_UID,
    partnerAccountId: "acc_p_chat_rule",
    partnerName: "Vikram",
    partnerLat: 18.935,
    partnerLng: 72.834,
    items: [{ productId: "p_1", name: "Biryani", qty: 1, price: 250.0 }],
    subtotal: 250.0,
    deliveryFee: 25.0,
    tipAmount: 0.0,
    discountAmount: 0.0,
    totalAmount: 275.0,
    commissionPercent: 12.0,
    commissionAmount: 30.0,
    vendorNetAmount: 220.0,
    partnerPayoutAmount: 25.0,
    status,
    createdAt: now,
    updatedAt: now,
  });

  const makeMsg = (orderId, senderUid, role, channel) => ({
    orderId,
    channel,
    participantAuthUids: [CUSTOMER_UID, VENDOR_UID, PARTNER_UID, ADMIN_UID],
    senderAuthUid: senderUid,
    senderName: role,
    senderRole: role,
    text: "Order chat ping",
    createdAt: pastDate(500),
  });

  // 1. Before order exists -> DENIED
  await assertFails(
    custDb.collection("orders").doc("ord_nonexistent_chat").collection("messages").doc("m1")
      .set(makeMsg("ord_nonexistent_chat", CUSTOMER_UID, "CUSTOMER", "CUSTOMER_VENDOR"))
  );

  // 2. PAYMENT_PENDING (unconfirmed payment / not yet active) -> DENIED
  await assertSucceeds(adminDb.collection("orders").doc("ord_pay_pending").set(makeOrder("PAYMENT_PENDING")));
  await assertFails(
    custDb.collection("orders").doc("ord_pay_pending").collection("messages").doc("m1")
      .set(makeMsg("ord_pay_pending", CUSTOMER_UID, "CUSTOMER", "CUSTOMER_VENDOR"))
  );

  // 3. Active order (PLACED -> OUT_FOR_DELIVERY) -> ALLOWED
  await assertSucceeds(adminDb.collection("orders").doc("ord_active_chat").set(makeOrder("PLACED")));
  await assertSucceeds(
    custDb.collection("orders").doc("ord_active_chat").collection("messages").doc("m_placed")
      .set(makeMsg("ord_active_chat", CUSTOMER_UID, "CUSTOMER", "CUSTOMER_VENDOR"))
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_active_chat").update({ status: "OUT_FOR_DELIVERY", updatedAt: pastDate(400) })
  );
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_active_chat").collection("messages").doc("m_ofd")
      .set(makeMsg("ord_active_chat", PARTNER_UID, "PARTNER", "CUSTOMER_PARTNER"))
  );

  // 4. Transition active order to DELIVERED (completed) -> DENIED for Customer, Vendor, Partner, and Admin
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_active_chat").update({ status: "DELIVERED", updatedAt: pastDate(300) })
  );
  await assertFails(
    custDb.collection("orders").doc("ord_active_chat").collection("messages").doc("m_deliv_c")
      .set(makeMsg("ord_active_chat", CUSTOMER_UID, "CUSTOMER", "CUSTOMER_VENDOR"))
  );
  await assertFails(
    vendorDb.collection("orders").doc("ord_active_chat").collection("messages").doc("m_deliv_v")
      .set(makeMsg("ord_active_chat", VENDOR_UID, "VENDOR", "CUSTOMER_VENDOR"))
  );
  await assertFails(
    partnerDb.collection("orders").doc("ord_active_chat").collection("messages").doc("m_deliv_p")
      .set(makeMsg("ord_active_chat", PARTNER_UID, "PARTNER", "CUSTOMER_PARTNER"))
  );
  await assertFails(
    adminDb.collection("orders").doc("ord_active_chat").collection("messages").doc("m_deliv_a")
      .set(makeMsg("ord_active_chat", ADMIN_UID, "ADMIN", "CUSTOMER_ADMIN"))
  );

  // 5. CANCELLED order -> DENIED for Customer and Admin
  await assertSucceeds(adminDb.collection("orders").doc("ord_cancelled_chat").set(makeOrder("PLACED")));
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_cancelled_chat").update({ status: "CANCELLED", updatedAt: pastDate(250) })
  );
  await assertFails(
    custDb.collection("orders").doc("ord_cancelled_chat").collection("messages").doc("m_cancel_c")
      .set(makeMsg("ord_cancelled_chat", CUSTOMER_UID, "CUSTOMER", "CUSTOMER_VENDOR"))
  );
  await assertFails(
    adminDb.collection("orders").doc("ord_cancelled_chat").collection("messages").doc("m_cancel_a")
      .set(makeMsg("ord_cancelled_chat", ADMIN_UID, "ADMIN", "CUSTOMER_ADMIN"))
  );

  // 6. REFUNDED order -> DENIED
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_cancelled_chat").update({ status: "REFUNDED", updatedAt: pastDate(200) })
  );
  await assertFails(
    custDb.collection("orders").doc("ord_cancelled_chat").collection("messages").doc("m_refund_c")
      .set(makeMsg("ord_cancelled_chat", CUSTOMER_UID, "CUSTOMER", "CUSTOMER_ADMIN"))
  );
});

test("Admin can configure app_settings/banner_settings while customers can read but not mutate", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  for (const mode of ["AUTO_SLIDE", "CONTINUOUS_MARQUEE", "FADE_TRANSITION", "VERTICAL_SLIDE", "MANUAL_ONLY"]) {
    await assertSucceeds(
      adminDb.collection("app_settings").doc("banner_settings").set({
        scrollMode: mode,
        autoPlayEnabled: mode !== "MANUAL_ONLY",
        intervalSeconds: 4,
        updatedAt: now,
      })
    );
  }

  // Customers and guests can read live banner scrolling settings
  await assertSucceeds(custDb.collection("app_settings").doc("banner_settings").get());
  await assertSucceeds(unauthDb.collection("app_settings").doc("banner_settings").get());

  // Invalid scrollMode or out-of-range intervalSeconds rejected even for Admin
  await assertFails(
    adminDb.collection("app_settings").doc("banner_settings").set({
      scrollMode: "INVALID_MODE",
      autoPlayEnabled: true,
      intervalSeconds: 4,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_settings").doc("banner_settings").set({
      scrollMode: "AUTO_SLIDE",
      autoPlayEnabled: true,
      intervalSeconds: 1,
      updatedAt: now,
    })
  );

  // Non-admin customers cannot modify banner_settings
  await assertFails(
    custDb.collection("app_settings").doc("banner_settings").set({
      scrollMode: "MANUAL_ONLY",
      autoPlayEnabled: false,
      intervalSeconds: 5,
      updatedAt: now,
    })
  );
});

test("Admin can configure app_settings/whatsapp_auth_config (Fast2SMS) while non-admins can read only and accounts support whatsappVerified", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  const validConfig = (mode) => ({
    enabled: true,
    requireOnRegistration: false,
    apiMode: mode,
    otpTemplateId: "7c5892e262",
    smartOtpVariablesValues: "Aaharee|Login",
    whatsappMessageId: "msg_8812",
    whatsappPhoneNumberId: "1055599223344",
    metaTemplateName: "aaharee_login_otp",
    metaLanguageCode: "en_US",
    metaApiVersion: "v24.0",
    otpLength: 6,
    otpExpiryMinutes: 15,
    resendCooldownSeconds: 30,
    backendProxyBaseUrl: "",
    updatedAt: now,
  });

  for (const mode of ["SMART_OTP", "WHATSAPP_TEMPLATE", "META_CLOUD"]) {
    await assertSucceeds(
      adminDb.collection("app_settings").doc("whatsapp_auth_config").set(validConfig(mode))
    );
  }

  // Valid HTTPS backend proxy URL succeeds
  await assertSucceeds(
    adminDb.collection("app_settings").doc("whatsapp_auth_config").set({
      ...validConfig("SMART_OTP"),
      backendProxyBaseUrl: "https://api.aaharee.example.com",
    })
  );

  // Customers & guests can read non-secret Fast2SMS auth settings
  await assertSucceeds(custDb.collection("app_settings").doc("whatsapp_auth_config").get());
  await assertSucceeds(unauthDb.collection("app_settings").doc("whatsapp_auth_config").get());

  // Non-HTTPS proxy URL, invalid apiMode, or injected secret field rejected even for Admin
  await assertFails(
    adminDb.collection("app_settings").doc("whatsapp_auth_config").set({
      ...validConfig("SMART_OTP"),
      backendProxyBaseUrl: "http://insecure.example.com",
    })
  );
  await assertFails(
    adminDb.collection("app_settings").doc("whatsapp_auth_config").set({
      ...validConfig("INVALID_MODE"),
    })
  );
  await assertFails(
    adminDb.collection("app_settings").doc("whatsapp_auth_config").set({
      ...validConfig("SMART_OTP"),
      apiKey: "secret_should_never_be_stored_in_public_settings",
    })
  );

  // Customers cannot mutate whatsapp_auth_config
  await assertFails(
    custDb.collection("app_settings").doc("whatsapp_auth_config").set(validConfig("SMART_OTP"))
  );

  // Primary Admin can store AES-256-GCM encrypted Fast2SMS API key in admin_gateway_secrets/whatsapp_auth
  await assertSucceeds(
    adminDb.collection("admin_gateway_secrets").doc("whatsapp_auth").set({
      fast2smsApiKeyEnc: "v1:c2FsdA==:aXYxMjM0NTY3ODkw:Y2lwaGVydGV4dA==",
      fast2smsApiKeyMask: "••••••9xyz",
      encryptionVersion: "AES256-GCM-PBKDF2-v1",
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("admin_gateway_secrets").doc("whatsapp_auth").get());

  // Plaintext API key in admin_gateway_secrets/whatsapp_auth is rejected even for Admin
  await assertFails(
    adminDb.collection("admin_gateway_secrets").doc("whatsapp_auth").set({
      fast2smsApiKeyEnc: "plaintext_fast2sms_key_not_encrypted",
      fast2smsApiKeyMask: "••••••pted",
      encryptionVersion: "AES256-GCM-PBKDF2-v1",
      updatedAt: now,
    })
  );

  // Non-admins and unauthenticated users cannot read or write admin_gateway_secrets/whatsapp_auth
  await assertFails(custDb.collection("admin_gateway_secrets").doc("whatsapp_auth").get());
  await assertFails(unauthDb.collection("admin_gateway_secrets").doc("whatsapp_auth").get());
  await assertFails(
    custDb.collection("admin_gateway_secrets").doc("whatsapp_auth").set({
      fast2smsApiKeyEnc: "v1:c2FsdA==:aXYxMjM0NTY3ODkw:Y2lwaGVydGV4dA==",
      fast2smsApiKeyMask: "••••••9xyz",
      encryptionVersion: "AES256-GCM-PBKDF2-v1",
      updatedAt: now,
    })
  );

  // Accounts can store and update whatsappVerified boolean
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_wa_test").set({
      authUid: CUSTOMER_UID,
      username: "wa_verified_user",
      fullName: "Meera Nair",
      phone: "9876501234",
      whatsappNumber: "9876501234",
      whatsappVerified: true,
      passwordHash: "a".repeat(64),
      passwordSalt: "salt12345678",
      role: "CUSTOMER",
      pinCode: "400001",
      approved: true,
      blocked: false,
      acceptedLegal: true,
      walletBalance: 0,
      referralCode: "EMOWA01",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    custDb.collection("accounts").doc("acc_wa_test").update({
      whatsappVerified: true,
      updatedAt: pastDate(1000),
    })
  );
});








