const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const SUPER_ADMIN_UID = "uid_super_admin";
const SUPER_ADMIN_EMAIL = "baborhossain225@gmail.com";
const ADMIN2_UID = "uid_admin_2";
const ADMIN2_EMAIL = "admin2@example.com";
const ALICE_UID = "uid_alice";
const ALICE_EMAIL = "alice.reader@gmail.com";
const ALICE_CANONICAL_EMAIL = "alicereader@gmail.com";
const ALICE_EMAIL_HASH = "e2f1074f13ebaa1518d71054a9573b3f0e0ee3d959626c0c806a3071d8a8e366"; // computed dynamically below
const BOB_UID = "uid_bob";
const BOB_EMAIL = "bob.writer@example.com";

const crypto = require("node:crypto");
function sha256Hex(str) {
  return crypto.createHash("sha256").update(str, "utf8").digest("hex").toLowerCase();
}

const ALICE_HASH = sha256Hex(ALICE_CANONICAL_EMAIL);
const BOB_HASH = sha256Hex(BOB_EMAIL);
const THIRTY_DAYS_MS = 30 * 24 * 60 * 60 * 1000;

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedUser(uid, data) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(uid).set(data);
  });
}

// =========================================================================
// T-C01: Like / Comment Atomic Batch & Unauthorized Submission Denial
// =========================================================================
test("T-C01-1..4: Authenticated user can like & comment atomically on writings without touching submissions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("writings").doc("w_1").set({
      id: "w_1",
      title: "কবিতা ১",
      content: "সুন্দর বাংলা কবিতা",
      authorId: BOB_UID,
      status: "approved",
      likes: 0,
      commentCount: 0,
      views: 0,
    });
    await db.collection("submissions").doc("w_1").set({
      id: "w_1",
      userId: BOB_UID,
      status: "approved",
      likes: 0,
      commentCount: 0,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();

  // T-C01-1 & T-C01-2: Like batch touching ONLY writings/{id} + likes/{uid} succeeds
  const likeBatch = aliceDb.batch();
  likeBatch.set(aliceDb.collection("writings").doc("w_1").collection("likes").doc(ALICE_UID), {
    uid: ALICE_UID,
    createdAt: Date.now(),
  });
  likeBatch.update(aliceDb.collection("writings").doc("w_1"), { likes: 1 });
  await assertSucceeds(likeBatch.commit());

  // T-C01-3: Comment batch touching ONLY writings/{id} + comments/{cid} succeeds
  const commentBatch = aliceDb.batch();
  commentBatch.set(aliceDb.collection("writings").doc("w_1").collection("comments").doc("c_1"), {
    commentId: "c_1",
    writingId: "w_1",
    userId: ALICE_UID,
    commentText: "অসাধারণ লেখা!",
    createdAt: Date.now(),
  });
  commentBatch.update(aliceDb.collection("writings").doc("w_1"), { commentCount: 1 });
  await assertSucceeds(commentBatch.commit());

  // T-C01-4: Non-admin writing update tampering with title/status fails, and submission write fails
  await assertFails(
    aliceDb.collection("writings").doc("w_1").update({ title: "Hacked", status: "rejected" })
  );
  await assertFails(
    aliceDb.collection("submissions").doc("w_1").update({ likes: 99 })
  );
});

// =========================================================================
// T-C02: Role-Scoped Collection Queries Match firestore.rules
// =========================================================================
test("T-C02-1..2: Role-scoped queries succeed and unfiltered admin queries fail for non-admins", async () => {
  await seedUser(ADMIN2_UID, { id: ADMIN2_UID, email: ADMIN2_EMAIL, role: "admin", isAdmin: true, isSuperAdmin: false });
  await seedUser(ALICE_UID, { id: ALICE_UID, email: ALICE_EMAIL, role: "user", isAdmin: false, isSuperAdmin: false });

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("ebooks").doc("eb_pub").set({ title: "Published", published: true });
    await db.collection("ebooks").doc("eb_draft").set({ title: "Draft", published: false });
    await db.collection("banners").doc("b_act").set({ title: "Active", isActive: true });
    await db.collection("banners").doc("b_off").set({ title: "Hidden", isActive: false });
    await db.collection("submissions").doc("sub_alice").set({ userId: ALICE_UID, status: "pending" });
    await db.collection("payments").doc("pay_alice").set({ userId: ALICE_UID, amount: 100, status: "pending" });
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN2_UID, { email: ADMIN2_EMAIL, email_verified: true }).firestore();

  // Guest/non-admin scoped queries succeed
  await assertSucceeds(guestDb.collection("ebooks").where("published", "==", true).get());
  await assertSucceeds(guestDb.collection("banners").where("isActive", "==", true).get());
  await assertSucceeds(aliceDb.collection("submissions").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("payments").where("userId", "==", ALICE_UID).get());

  // Unfiltered admin-only queries fail for non-admin
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("submissions").get());
  await assertFails(aliceDb.collection("payments").get());
  await assertFails(guestDb.collection("ebooks").get());
  await assertFails(guestDb.collection("banners").get());

  // Admin unfiltered queries succeed
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("submissions").get());
  await assertSucceeds(adminDb.collection("payments").get());
});

// =========================================================================
// T-C03: Invoice Maker Uppercase/Lowercase Parity & Financial Locks
// =========================================================================
test("T-C03-1..6: Invoice ownership, UPPERCASE status parity, Official Seal & financial locks", async () => {
  await seedUser(ADMIN2_UID, { id: ADMIN2_UID, email: ADMIN2_EMAIL, role: "admin", isAdmin: true });
  await seedUser(ALICE_UID, { id: ALICE_UID, email: ALICE_EMAIL, role: "writer", isAdmin: false });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN2_UID, { email: ADMIN2_EMAIL, email_verified: true }).firestore();

  const validMemberDraft = {
    invoiceId: "inv_1",
    creatorUid: ALICE_UID,
    invoiceNumber: "INV-2026-001",
    subtotalPaisa: 10000,
    grandTotalPaisa: 10000,
    paidAmountPaisa: 0,
    status: "DRAFT",
    isOfficialOrganizationInvoice: false,
    organizationInvoiceApproved: false,
    invoiceClassification: "MEMBER_GENERATED",
    approvedByAdminUid: "",
    approvedByAdminEmail: "",
    approvedAt: 0,
    lineItemsJson: "[]",
  };

  // Non-admin cannot forge Official Seal
  await assertFails(
    aliceDb.collection("invoice_records").doc("inv_forged").set({
      ...validMemberDraft,
      invoiceId: "inv_forged",
      isOfficialOrganizationInvoice: true,
    })
  );

  // Creator creates DRAFT and queries own creatorUid
  await assertSucceeds(aliceDb.collection("invoice_records").doc("inv_1").set(validMemberDraft));
  await assertSucceeds(aliceDb.collection("invoice_records").where("creatorUid", "==", ALICE_UID).get());

  // Cross-member read/query denied
  await assertFails(bobDb.collection("invoice_records").doc("inv_1").get());
  await assertFails(bobDb.collection("invoice_records").where("invoiceNumber", "==", "INV-2026-001").get());

  // Transition DRAFT -> ISSUED by creator
  await assertSucceeds(aliceDb.collection("invoice_records").doc("inv_1").update({ status: "ISSUED" }));

  // Immutable financial fields locked after ISSUED (even for Admin)
  await assertFails(aliceDb.collection("invoice_records").doc("inv_1").update({ grandTotalPaisa: 25000 }));
  await assertFails(adminDb.collection("invoice_records").doc("inv_1").update({ grandTotalPaisa: 25000 }));

  // Delete blocked once ISSUED
  await assertFails(aliceDb.collection("invoice_records").doc("inv_1").delete());

  // Cancel requires non-empty cancelReason
  await assertFails(aliceDb.collection("invoice_records").doc("inv_1").update({ status: "CANCELLED", cancelReason: "" }));
  await assertSucceeds(
    aliceDb.collection("invoice_records").doc("inv_1").update({ status: "CANCELLED", cancelReason: "ভুল এন্ট্রি" })
  );
});

// =========================================================================
// T-C04: Notices Admin-Only Write & User Role Self-Escalation Protection
// =========================================================================
test("T-C04-1..4: Notices write restricted to admin & users/{uid} self-escalation blocked", async () => {
  await seedUser(ADMIN2_UID, { id: ADMIN2_UID, email: ADMIN2_EMAIL, role: "admin", isAdmin: true });
  await seedUser(ALICE_UID, { id: ALICE_UID, email: ALICE_EMAIL, role: "user", isAdmin: false, isSuperAdmin: false });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN2_UID, { email: ADMIN2_EMAIL, email_verified: true }).firestore();

  // Admin CRUD on notices succeeds
  await assertSucceeds(adminDb.collection("notices").doc("n_1").set({ title: "বিজ্ঞপ্তি", content: "নতুন ঘোষণা" }));
  await assertSucceeds(guestDb.collection("notices").doc("n_1").get());

  // Non-admin notice write denied
  await assertFails(guestDb.collection("notices").doc("n_2").set({ title: "Spam" }));
  await assertFails(aliceDb.collection("notices").doc("n_2").set({ title: "Hacked" }));
  await assertFails(aliceDb.collection("notices").doc("n_1").delete());

  // Self-escalation blocked on create & update
  await assertFails(
    testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore()
      .collection("users").doc(BOB_UID).set({ id: BOB_UID, email: BOB_EMAIL, role: "admin", isAdmin: true })
  );
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ isAdmin: true }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ isSuperAdmin: true }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "admin" }));
});

// =========================================================================
// T-C06: Free Trial Atomic Approval (State A, B, C, D)
// =========================================================================
test("T-C06-1..6: Free Trial State A/B atomic approval, State C duplicate & State D paid non-downgrade", async () => {
  await seedUser(ADMIN2_UID, { id: ADMIN2_UID, email: ADMIN2_EMAIL, role: "admin", isAdmin: true });
  await seedUser(ALICE_UID, {
    id: ALICE_UID,
    email: ALICE_EMAIL,
    role: "user",
    isAdmin: false,
    hasPaidRegistration: false,
    membershipStatus: "",
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN2_UID, { email: ADMIN2_EMAIL, email_verified: true }).firestore();
  const startAt = Date.now() - 1000;
  const endAt = startAt + THIRTY_DAYS_MS;

  // User submits State A pending free trial writing + trial_claims + trial_email_claims atomically
  const submitBatch = aliceDb.batch();
  submitBatch.set(aliceDb.collection("trial_claims").doc(ALICE_UID), {
    uid: ALICE_UID,
    planId: "free_1_month",
    canonicalEmail: ALICE_CANONICAL_EMAIL,
    canonicalEmailHash: ALICE_HASH,
    claimSource: "self_free_submission",
    status: "PENDING_APPROVAL",
    trialStartAt: startAt,
    trialEndAt: endAt,
  });
  submitBatch.set(aliceDb.collection("trial_email_claims").doc(ALICE_HASH), {
    uid: ALICE_UID,
    planId: "free_1_month",
    canonicalEmail: ALICE_CANONICAL_EMAIL,
    canonicalEmailHash: ALICE_HASH,
  });
  submitBatch.set(aliceDb.collection("submitted_literatures").doc(`free_trial_sub_${ALICE_UID}`), {
    userId: ALICE_UID,
    authorName: "Alice",
    title: "আমার প্রথম কবিতা",
    category: "কবিতা",
    content: "এটি একটি সুন্দর দীর্ঘ বাংলা কবিতা যা বিশ অক্ষরের বেশি।",
    status: "PENDING",
    membershipActivated: false,
    approvedBy: null,
    approvedAt: null,
    planPrice: 0,
    planId: "free_1_month",
    paymentRequired: false,
    paymentStatus: "NOT_REQUIRED",
  });
  await assertSucceeds(submitBatch.commit());

  // State A Admin Approval: updates submitted_literatures + users (never updates immutable trial_claims)
  const approveStart = Date.now() - 1000;
  const approveEnd = approveStart + THIRTY_DAYS_MS;
  const approveBatch = adminDb.batch();
  approveBatch.set(
    adminDb.collection("submitted_literatures").doc(`free_trial_sub_${ALICE_UID}`),
    {
      status: "STATUS_APPROVED",
      paymentStatus: "VERIFIED",
      membershipActivated: true,
      approvedBy: ADMIN2_UID,
      approvedAt: approveStart,
    },
    { merge: true }
  );
  approveBatch.set(
    adminDb.collection("users").doc(ALICE_UID),
    {
      isVerifiedMember: true,
      subscriptionValidUntil: approveEnd,
      hasPaidRegistration: false,
      activePlanId: "free_1_month",
      membershipStartAt: approveStart,
      membershipExpiresAt: approveEnd,
      membershipStatus: "active_free",
      role: "writer",
    },
    { merge: true }
  );
  await assertSucceeds(approveBatch.commit());

  // State C: Duplicate approval or updating trial_claims fails
  await assertFails(adminDb.collection("trial_claims").doc(ALICE_UID).update({ status: "CLAIMED" }));
  await assertFails(
    adminDb.collection("submitted_literatures").doc(`free_trial_sub_${ALICE_UID}`).update({
      status: "STATUS_APPROVED",
      membershipActivated: true,
    })
  );

  // State B: Legacy user without trial_claims -> Admin 3/4-doc atomic batch creates locks & activates trial
  await seedUser(BOB_UID, {
    id: BOB_UID,
    email: BOB_EMAIL,
    role: "user",
    isAdmin: false,
    hasPaidRegistration: false,
    membershipStatus: "",
  });
  const bobStart = Date.now() - 1000;
  const bobEnd = bobStart + THIRTY_DAYS_MS;
  const stateBBatch = adminDb.batch();
  stateBBatch.set(adminDb.collection("trial_claims").doc(BOB_UID), {
    uid: BOB_UID,
    planId: "free_1_month",
    canonicalEmail: BOB_EMAIL,
    canonicalEmailHash: BOB_HASH,
    claimSource: "admin_free_approval",
    status: "CLAIMED",
    trialStartAt: bobStart,
    trialEndAt: bobEnd,
  });
  stateBBatch.set(adminDb.collection("trial_email_claims").doc(BOB_HASH), {
    uid: BOB_UID,
    planId: "free_1_month",
    canonicalEmail: BOB_EMAIL,
    canonicalEmailHash: BOB_HASH,
  });
  stateBBatch.set(
    adminDb.collection("users").doc(BOB_UID),
    {
      isVerifiedMember: true,
      subscriptionValidUntil: bobEnd,
      hasPaidRegistration: false,
      activePlanId: "free_1_month",
      membershipStartAt: bobStart,
      membershipExpiresAt: bobEnd,
      membershipStatus: "active_free",
      role: "writer",
    },
    { merge: true }
  );
  await assertSucceeds(stateBBatch.commit());

  // State D: Cannot downgrade an active paid/lifetime member to active_free
  await seedUser("uid_paid", {
    id: "uid_paid",
    email: "paid@example.com",
    role: "writer",
    hasPaidRegistration: true,
    membershipStatus: "lifetime",
    activePlanId: "plan_lifetime",
  });
  const paidHash = sha256Hex("paid@example.com");
  const downgradeBatch = adminDb.batch();
  downgradeBatch.set(adminDb.collection("trial_claims").doc("uid_paid"), {
    uid: "uid_paid",
    planId: "free_1_month",
    canonicalEmail: "paid@example.com",
    canonicalEmailHash: paidHash,
    claimSource: "admin_free_approval",
    status: "CLAIMED",
    trialStartAt: bobStart,
    trialEndAt: bobEnd,
  });
  downgradeBatch.set(adminDb.collection("trial_email_claims").doc(paidHash), {
    uid: "uid_paid",
    planId: "free_1_month",
    canonicalEmail: "paid@example.com",
    canonicalEmailHash: paidHash,
  });
  downgradeBatch.set(
    adminDb.collection("users").doc("uid_paid"),
    {
      membershipStatus: "active_free",
      activePlanId: "free_1_month",
      membershipStartAt: bobStart,
      membershipExpiresAt: bobEnd,
    },
    { merge: true }
  );
  await assertFails(downgradeBatch.commit());
});

// =========================================================================
// T-C07: SuperAdmin Demotion vs Protected Lifetime & Role Denial
// =========================================================================
test("T-C07-1..5: SuperAdmin can demote admin_lifetime only; primary SuperAdmin & paid lifetime protected", async () => {
  await seedUser(SUPER_ADMIN_UID, {
    id: SUPER_ADMIN_UID,
    email: SUPER_ADMIN_EMAIL,
    role: "admin",
    isAdmin: true,
    isSuperAdmin: true,
    activePlanId: "admin_lifetime",
    membershipStatus: "lifetime",
    hasPaidRegistration: true,
  });
  await seedUser(ADMIN2_UID, {
    id: ADMIN2_UID,
    email: ADMIN2_EMAIL,
    role: "admin",
    isAdmin: true,
    isSuperAdmin: false,
    activePlanId: "admin_lifetime",
    membershipStatus: "lifetime",
    hasPaidRegistration: true,
  });
  await seedUser("uid_paid_admin", {
    id: "uid_paid_admin",
    email: "paid.admin@example.com",
    role: "admin",
    isAdmin: true,
    isSuperAdmin: false,
    activePlanId: "plan_lifetime",
    membershipStatus: "lifetime",
    hasPaidRegistration: true,
  });
  await seedUser(ALICE_UID, { id: ALICE_UID, email: ALICE_EMAIL, role: "user", isAdmin: false });

  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, { email: SUPER_ADMIN_EMAIL, email_verified: true }).firestore();
  const admin2Db = testEnv.authenticatedContext(ADMIN2_UID, { email: ADMIN2_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();

  // Regular admin or normal user CANNOT demote admin_lifetime or SuperAdmin, nor promote to admin
  await assertFails(
    aliceDb.collection("users").doc(ADMIN2_UID).update({ role: "user", isAdmin: false, isSuperAdmin: false })
  );
  await assertFails(
    admin2Db.collection("users").doc(SUPER_ADMIN_UID).update({ role: "user", isAdmin: false, isSuperAdmin: false })
  );
  await assertFails(
    admin2Db.collection("users").doc("uid_paid_admin").update({ role: "user", isAdmin: false })
  );
  await assertFails(
    admin2Db.collection("users").doc(ALICE_UID).update({ role: "admin", isAdmin: true })
  );
  await assertFails(
    superDb.collection("users").doc(SUPER_ADMIN_UID).update({ role: "user", isAdmin: false, isSuperAdmin: false })
  );

  // Personally purchased lifetime (plan_lifetime) cannot have lifetime stripped even by SuperAdmin
  await assertFails(
    superDb.collection("users").doc("uid_paid_admin").update({
      role: "user",
      isAdmin: false,
      isSuperAdmin: false,
      hasPaidRegistration: false,
      membershipStatus: "",
      activePlanId: "",
    })
  );

  // SuperAdmin CAN demote non-SuperAdmin admin whose lifetime is admin_lifetime
  await assertSucceeds(
    superDb.collection("users").doc(ADMIN2_UID).update({
      role: "user",
      isAdmin: false,
      isSuperAdmin: false,
      hasPaidRegistration: false,
      isVerifiedMember: false,
      membershipStatus: "",
      activePlanId: "",
      activePlanName: "",
      subscriptionValidUntil: 0,
    })
  );
});
