const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const AUTH_EMULATOR_HOST = process.env.FIREBASE_AUTH_EMULATOR_HOST || "127.0.0.1:9099";
const FIRESTORE_EMULATOR_HOST = process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085";
const [fsHost, fsPortStr] = FIRESTORE_EMULATOR_HOST.split(":");
const fsPort = parseInt(fsPortStr, 10);

const AUTH_BASE = `http://${AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1`;
const AUTH_EMU_ADMIN = `http://${AUTH_EMULATOR_HOST}/emulator/v1/projects/${PROJECT_ID}`;
const FS_REST_BASE = `http://${FIRESTORE_EMULATOR_HOST}/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

let testEnv;

async function clearAuthEmulator() {
  const res = await fetch(`${AUTH_EMU_ADMIN}/accounts`, { method: "DELETE" });
  assert.equal(res.status, 200, "Failed to clear Auth Emulator accounts");
}

async function authSignUp(email, password, displayName) {
  const res = await fetch(`${AUTH_BASE}/accounts:signUp?key=fake-emulator-api-key`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, displayName, returnSecureToken: true }),
  });
  const data = await res.json();
  return { status: res.status, data };
}

async function authSignIn(email, password) {
  const res = await fetch(`${AUTH_BASE}/accounts:signInWithPassword?key=fake-emulator-api-key`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, returnSecureToken: true }),
  });
  const data = await res.json();
  return { status: res.status, data };
}

async function sendPasswordReset(email) {
  const res = await fetch(`${AUTH_BASE}/accounts:sendOobCode?key=fake-emulator-api-key`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ requestType: "PASSWORD_RESET", email }),
  });
  const data = await res.json();
  return { status: res.status, data };
}

async function listOobCodes() {
  const res = await fetch(`${AUTH_EMU_ADMIN}/oobCodes`);
  const data = await res.json();
  return { status: res.status, data };
}

async function confirmPasswordReset(oobCode, newPassword) {
  const res = await fetch(`${AUTH_BASE}/accounts:resetPassword?key=fake-emulator-api-key`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ oobCode, newPassword }),
  });
  const data = await res.json();
  return { status: res.status, data };
}

async function fsRestGet(docPath, idToken) {
  const headers = idToken ? { Authorization: `Bearer ${idToken}` } : {};
  const res = await fetch(`${FS_REST_BASE}/${docPath}`, { headers });
  const data = await res.json();
  return { status: res.status, data };
}

async function fsRestCreateOrUpdate(docPath, fields, idToken) {
  const headers = { "Content-Type": "application/json" };
  if (idToken) headers.Authorization = `Bearer ${idToken}`;
  const res = await fetch(`${FS_REST_BASE}/${docPath}`, {
    method: "PATCH",
    headers,
    body: JSON.stringify({ fields }),
  });
  const data = await res.json();
  return { status: res.status, data };
}

async function seedSixRoles() {
  const roleDefs = [
    { key: "superAdmin", email: "baborhossain225@gmail.com", pass: "TestPass!Super1", name: "Super Admin", role: "admin", isAdmin: true, isSuperAdmin: true, membershipStatus: "lifetime", activePlanId: "admin_lifetime", hasPaidRegistration: true },
    { key: "admin", email: "admin2@example.com", pass: "TestPass!Admin2", name: "Regular Admin", role: "admin", isAdmin: true, isSuperAdmin: false, membershipStatus: "lifetime", activePlanId: "admin_lifetime", hasPaidRegistration: true },
    { key: "paidMember", email: "paid.member@example.com", pass: "TestPass!Paid3", name: "Paid Member", role: "writer", isAdmin: false, isSuperAdmin: false, membershipStatus: "lifetime", activePlanId: "plan_lifetime", hasPaidRegistration: true, isVerifiedMember: true },
    { key: "trialWriter", email: "writer.trial@example.com", pass: "TestPass!Trial4", name: "Trial Writer", role: "writer", isAdmin: false, isSuperAdmin: false, membershipStatus: "active_free", activePlanId: "free_1_month", hasPaidRegistration: false, isVerifiedMember: true },
    { key: "userA", email: "user.a@example.com", pass: "TestPass!UserA5", name: "Reader User A", role: "user", isAdmin: false, isSuperAdmin: false, membershipStatus: "", activePlanId: "", hasPaidRegistration: false, isVerifiedMember: false },
    { key: "userB", email: "user.b@example.com", pass: "TestPass!UserB6", name: "Reader User B", role: "user", isAdmin: false, isSuperAdmin: false, membershipStatus: "", activePlanId: "", hasPaidRegistration: false, isVerifiedMember: false },
  ];

  const users = {};
  for (const def of roleDefs) {
    const signup = await authSignUp(def.email, def.pass, def.name);
    assert.equal(signup.status, 200, `Signup failed for ${def.email}: ${JSON.stringify(signup.data)}`);
    users[def.key] = {
      ...def,
      uid: signup.data.localId,
      idToken: signup.data.idToken,
    };
  }

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const u of Object.values(users)) {
      await db.collection("users").doc(u.uid).set({
        id: u.uid,
        email: u.email,
        name: u.name,
        role: u.role,
        isAdmin: u.isAdmin,
        isSuperAdmin: u.isSuperAdmin,
        membershipStatus: u.membershipStatus,
        activePlanId: u.activePlanId,
        hasPaidRegistration: u.hasPaidRegistration,
        isVerifiedMember: Boolean(u.isVerifiedMember),
      });
    }
  });

  return users;
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: fsHost,
      port: fsPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await clearAuthEmulator();
  await testEnv.clearFirestore();
});

test("P2C-AUTH-1..5: Auth Emulator 6 roles, Registration, Duplicate Email Guard, Email Login, Password Reset & Account Switch Token Isolation", async () => {
  const users = await seedSixRoles();
  assert.equal(Object.keys(users).length, 6);

  // 1. Registration (New User)
  const regRes = await authSignUp("new.writer@example.com", "WriterPass#99", "New Writer");
  assert.equal(regRes.status, 200);
  assert.ok(regRes.data.localId && regRes.data.idToken, "New registration must return uid and idToken");
  const newUid = regRes.data.localId;

  // Registered user can create their own users/{uid} doc via Firestore REST with Auth Emulator JWT
  const profileCreate = await fsRestCreateOrUpdate(
    `users/${newUid}`,
    {
      id: { stringValue: newUid },
      email: { stringValue: "new.writer@example.com" },
      name: { stringValue: "New Writer" },
      role: { stringValue: "user" },
      isAdmin: { booleanValue: false },
      isSuperAdmin: { booleanValue: false },
      hasPaidRegistration: { booleanValue: false },
    },
    regRes.data.idToken
  );
  assert.equal(profileCreate.status, 200, "Registered user must create own Firestore profile");

  // 2. Duplicate Email Guard
  const dupRes = await authSignUp(users.userA.email, "AnotherPass123!", "Duplicate A");
  assert.equal(dupRes.status, 400);
  assert.equal(dupRes.data.error.message, "EMAIL_EXISTS");

  // 3. Email Login (valid + wrong password)
  const badLogin = await authSignIn(users.userA.email, "WrongPass999");
  assert.equal(badLogin.status, 400);
  const okLoginA = await authSignIn(users.userA.email, users.userA.pass);
  assert.equal(okLoginA.status, 200);
  assert.equal(okLoginA.data.localId, users.userA.uid);

  const okLoginB = await authSignIn(users.userB.email, users.userB.pass);
  assert.equal(okLoginB.status, 200);
  assert.equal(okLoginB.data.localId, users.userB.uid);

  // 4. Password Reset via Emulator OOB flow
  const resetReq = await sendPasswordReset(users.userA.email);
  assert.equal(resetReq.status, 200);
  const oobs = await listOobCodes();
  assert.equal(oobs.status, 200);
  const oobEntry = (oobs.data.oobCodes || []).find(
    (entry) => entry.email === users.userA.email && entry.requestType === "PASSWORD_RESET"
  );
  assert.ok(oobEntry && oobEntry.oobCode, "Auth Emulator must generate PASSWORD_RESET oobCode");

  const newPassA = "UpdatedPass!UserA2026";
  const confirmReset = await confirmPasswordReset(oobEntry.oobCode, newPassA);
  assert.equal(confirmReset.status, 200);

  const oldPassLogin = await authSignIn(users.userA.email, users.userA.pass);
  assert.equal(oldPassLogin.status, 400, "Old password must fail after password reset");
  const newPassLogin = await authSignIn(users.userA.email, newPassA);
  assert.equal(newPassLogin.status, 200, "New password must succeed after password reset");
  const tokenA = newPassLogin.data.idToken;
  const tokenB = okLoginB.data.idToken;

  // 5. Account Switch (User A -> User B) SYNCED Invoice Isolation via real Auth Emulator JWT + Firestore REST
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("invoice_records").doc("inv_a_synced").set({
      invoiceId: "inv_a_synced",
      creatorUid: users.userA.uid,
      invoiceNumber: "INV-A-001",
      subtotalPaisa: 5000,
      grandTotalPaisa: 5000,
      paidAmountPaisa: 5000,
      status: "ISSUED",
      isOfficialOrganizationInvoice: false,
      organizationInvoiceApproved: false,
      invoiceClassification: "MEMBER_GENERATED",
      approvedByAdminUid: "",
      approvedByAdminEmail: "",
      approvedAt: 0,
      lineItemsJson: "[]",
    });
    await db.collection("invoice_records").doc("inv_b_synced").set({
      invoiceId: "inv_b_synced",
      creatorUid: users.userB.uid,
      invoiceNumber: "INV-B-001",
      subtotalPaisa: 7500,
      grandTotalPaisa: 7500,
      paidAmountPaisa: 7500,
      status: "ISSUED",
      isOfficialOrganizationInvoice: false,
      organizationInvoiceApproved: false,
      invoiceClassification: "MEMBER_GENERATED",
      approvedByAdminUid: "",
      approvedByAdminEmail: "",
      approvedAt: 0,
      lineItemsJson: "[]",
    });
  });

  // Session A: can read own profile + own invoice, blocked from User B's profile + invoice
  assert.equal((await fsRestGet(`users/${users.userA.uid}`, tokenA)).status, 200);
  assert.equal((await fsRestGet(`invoice_records/inv_a_synced`, tokenA)).status, 200);
  assert.equal((await fsRestGet(`users/${users.userB.uid}`, tokenA)).status, 403);
  assert.equal((await fsRestGet(`invoice_records/inv_b_synced`, tokenA)).status, 403);

  // Switch to Session B: can read own profile + own invoice, blocked from User A's profile + invoice
  assert.equal((await fsRestGet(`users/${users.userB.uid}`, tokenB)).status, 200);
  assert.equal((await fsRestGet(`invoice_records/inv_b_synced`, tokenB)).status, 200);
  assert.equal((await fsRestGet(`users/${users.userA.uid}`, tokenB)).status, 403);
  assert.equal((await fsRestGet(`invoice_records/inv_a_synced`, tokenB)).status, 403);

  // Admin can read both profiles + invoices
  assert.equal((await fsRestGet(`users/${users.userA.uid}`, users.admin.idToken)).status, 200);
  assert.equal((await fsRestGet(`invoice_records/inv_a_synced`, users.admin.idToken)).status, 200);
  assert.equal((await fsRestGet(`invoice_records/inv_b_synced`, users.admin.idToken)).status, 200);
});

test("P2C-FS-12-COLLECTIONS: Verify all 12 Firestore Collection & Document Queries and Role Rules", async () => {
  const users = await seedSixRoles();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("writings").doc("w_pub").set({
      id: "w_pub",
      title: "সকালের রোদ",
      content: "সুন্দর সকালের আলোর কবিতা এবং সাহিত্যের কথা।",
      authorId: users.paidMember.uid,
      status: "approved",
      likes: 0,
      commentCount: 0,
      views: 1,
    });
    await db.collection("writings").doc("w_pub").collection("comments").doc("c_seed").set({
      commentId: "c_seed",
      writingId: "w_pub",
      userId: users.userA.uid,
      commentText: "চমৎকার লেখা",
      createdAt: 1000,
    });
    await db.collection("notices").doc("n_pub").set({ title: "বিজ্ঞপ্তি", content: "নতুন সংখ্যা আসছে" });
    await db.collection("authors").doc("auth_1").set({ name: "রবীন্দ্র", isActive: true });
    await db.collection("featured_literature").doc("fl_1").set({ title: "নির্বাচিত গল্প", isActive: true });
    await db.collection("tutorials").doc("tut_pub").set({ title: "গাইড", published: true });
    await db.collection("tutorials").doc("tut_draft").set({ title: "খসড়া গাইড", published: false });
    await db.collection("announcements").doc("ann_1").set({ message: "স্বাগতম", isActive: true });
    await db.collection("settings").doc("membership_plans").set({ systemEnabled: true, plans: [] });
    await db.collection("settings").doc("categories_config").set({ categories: [] });
    await db.collection("settings").doc("phonepe_qr_config").set({ enabled: true, qrImageUrl: "" });
    await db.collection("membership_plans").doc("plan_1_month").set({ title: "১ মাস", price: 49, durationMonths: 1, enabled: true });
    await db.collection("submitted_literatures").doc("sub_a").set({ userId: users.userA.uid, title: "আমার পাণ্ডুলিপি", status: "PENDING" });
    await db.collection("submitted_literatures").doc("sub_b").set({ userId: users.userB.uid, title: "বি-এর পাণ্ডুলিপি", status: "PENDING" });
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  const userADb = testEnv.authenticatedContext(users.userA.uid, { email: users.userA.email, email_verified: true }).firestore();
  const userBDb = testEnv.authenticatedContext(users.userB.uid, { email: users.userB.email, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(users.admin.uid, { email: users.admin.email, email_verified: true }).firestore();

  // 1. users/{uid}
  await assertSucceeds(userADb.collection("users").doc(users.userA.uid).get());
  await assertFails(userADb.collection("users").doc(users.userB.uid).get());
  await assertFails(userADb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").get());

  // 2. writings
  await assertSucceeds(guestDb.collection("writings").get());
  await assertSucceeds(userADb.collection("writings").doc("w_pub").get());
  await assertFails(userADb.collection("writings").doc("w_pub").update({ status: "rejected" }));

  // 3. notices
  await assertSucceeds(guestDb.collection("notices").get());
  await assertFails(userADb.collection("notices").doc("n_bad").set({ title: "Spam" }));
  await assertSucceeds(adminDb.collection("notices").doc("n_adm").set({ title: "Admin Notice", content: "OK" }));

  // 4. authors
  await assertSucceeds(guestDb.collection("authors").get());
  await assertFails(userADb.collection("authors").doc("auth_bad").set({ name: "Fake" }));
  await assertSucceeds(adminDb.collection("authors").doc("auth_2").set({ name: "নতুন লেখক", isActive: true }));

  // 5. featured_literature
  await assertSucceeds(guestDb.collection("featured_literature").get());
  await assertFails(userADb.collection("featured_literature").doc("fl_bad").set({ title: "Fake" }));
  await assertSucceeds(adminDb.collection("featured_literature").doc("fl_2").set({ title: "গল্প ২", isActive: true }));

  // 6. tutorials (published == true scoped vs unfiltered admin)
  await assertSucceeds(guestDb.collection("tutorials").where("published", "==", true).get());
  await assertSucceeds(userADb.collection("tutorials").where("published", "==", true).get());
  await assertFails(guestDb.collection("tutorials").get());
  await assertFails(userADb.collection("tutorials").get());
  await assertSucceeds(adminDb.collection("tutorials").get());

  // 7. announcements
  await assertSucceeds(guestDb.collection("announcements").get());
  await assertFails(userADb.collection("announcements").doc("ann_bad").set({ message: "Fake" }));
  await assertSucceeds(adminDb.collection("announcements").doc("ann_2").set({ message: "ঘোষণা ২", isActive: true }));

  // 8. settings/membership_plans
  await assertSucceeds(guestDb.collection("settings").doc("membership_plans").get());
  await assertFails(userADb.collection("settings").doc("membership_plans").update({ systemEnabled: false }));
  await assertSucceeds(adminDb.collection("settings").doc("membership_plans").update({ systemEnabled: true }));

  // 9. membership_plans collection
  await assertSucceeds(guestDb.collection("membership_plans").get());
  await assertFails(userADb.collection("membership_plans").doc("plan_bad").set({ title: "Free" }));
  await assertSucceeds(adminDb.collection("membership_plans").doc("plan_3_months").set({ title: "৩ মাস", price: 129, durationMonths: 3, enabled: true }));

  // 10. submitted_literatures (scoped vs unfiltered vs cross-user)
  await assertSucceeds(userADb.collection("submitted_literatures").where("userId", "==", users.userA.uid).get());
  await assertFails(userADb.collection("submitted_literatures").get());
  await assertFails(userBDb.collection("submitted_literatures").doc("sub_a").get());
  await assertSucceeds(adminDb.collection("submitted_literatures").get());

  // 11. settings/categories_config
  await assertSucceeds(guestDb.collection("settings").doc("categories_config").get());
  await assertFails(userADb.collection("settings").doc("categories_config").set({ categories: ["hack"] }));
  await assertSucceeds(adminDb.collection("settings").doc("categories_config").set({ categories: [{ id: "kobita" }] }));

  // 12. settings/phonepe_qr_config & writings/{id}/comments query
  await assertSucceeds(guestDb.collection("settings").doc("phonepe_qr_config").get());
  await assertFails(userADb.collection("settings").doc("phonepe_qr_config").update({ qrImageUrl: "https://evil.example/qr.png" }));
  await assertSucceeds(adminDb.collection("settings").doc("phonepe_qr_config").update({ qrImageUrl: "https://example.com/valid-qr.png", dynamicQrEnabled: false }));
  await assertSucceeds(
    guestDb.collection("writings").doc("w_pub").collection("comments").orderBy("createdAt", "desc").get()
  );
});

test("P2C-ENGAGEMENT-1..4: Like, Unlike, Add Comment & Delete Comment (Owner & Admin vs Unauthorized)", async () => {
  const users = await seedSixRoles();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("writings").doc("w_eng").set({
      id: "w_eng",
      title: "সন্ধ্যা প্রদীপ",
      content: "আলো ছায়ার মায়াবী কবিতা।",
      authorId: users.paidMember.uid,
      status: "approved",
      likes: 0,
      commentCount: 0,
      views: 0,
    });
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  const userADb = testEnv.authenticatedContext(users.userA.uid, { email: users.userA.email, email_verified: true }).firestore();
  const userBDb = testEnv.authenticatedContext(users.userB.uid, { email: users.userB.email, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(users.admin.uid, { email: users.admin.email, email_verified: true }).firestore();

  // 1. Guest Like denied; User A spoofing User B's like doc denied; User A own Like succeeds
  await assertFails(
    guestDb.collection("writings").doc("w_eng").collection("likes").doc("guest").set({ uid: "guest" })
  );
  await assertFails(
    userADb.collection("writings").doc("w_eng").collection("likes").doc(users.userB.uid).set({ uid: users.userB.uid })
  );

  const likeBatch = userADb.batch();
  likeBatch.set(userADb.collection("writings").doc("w_eng").collection("likes").doc(users.userA.uid), {
    uid: users.userA.uid,
    createdAt: Date.now(),
  });
  likeBatch.update(userADb.collection("writings").doc("w_eng"), { likes: 1 });
  await assertSucceeds(likeBatch.commit());

  let writingSnap = await userADb.collection("writings").doc("w_eng").get();
  assert.equal(writingSnap.data().likes, 1);

  // 2. Unlike by User A succeeds & decrements likes
  const unlikeBatch = userADb.batch();
  unlikeBatch.delete(userADb.collection("writings").doc("w_eng").collection("likes").doc(users.userA.uid));
  unlikeBatch.update(userADb.collection("writings").doc("w_eng"), { likes: 0 });
  await assertSucceeds(unlikeBatch.commit());

  writingSnap = await userADb.collection("writings").doc("w_eng").get();
  assert.equal(writingSnap.data().likes, 0);
  const likeDocAfterUnlike = await userADb.collection("writings").doc("w_eng").collection("likes").doc(users.userA.uid).get();
  assert.equal(likeDocAfterUnlike.exists, false);

  // 3. Add Comment: Guest denied, spoofed userId denied, User A & User B own comment succeed
  await assertFails(
    guestDb.collection("writings").doc("w_eng").collection("comments").doc("c_guest").set({
      commentId: "c_guest",
      writingId: "w_eng",
      userId: "guest",
      commentText: "Guest comment",
      createdAt: Date.now(),
    })
  );
  await assertFails(
    userADb.collection("writings").doc("w_eng").collection("comments").doc("c_spoof").set({
      commentId: "c_spoof",
      writingId: "w_eng",
      userId: users.userB.uid,
      commentText: "Spoofed",
      createdAt: Date.now(),
    })
  );

  const addCommentABatch = userADb.batch();
  addCommentABatch.set(userADb.collection("writings").doc("w_eng").collection("comments").doc("cmt_a1"), {
    commentId: "cmt_a1",
    writingId: "w_eng",
    userId: users.userA.uid,
    commentText: "অপূর্ব কবিতা!",
    createdAt: Date.now(),
  });
  addCommentABatch.update(userADb.collection("writings").doc("w_eng"), { commentCount: 1 });
  await assertSucceeds(addCommentABatch.commit());

  const addCommentBBatch = userBDb.batch();
  addCommentBBatch.set(userBDb.collection("writings").doc("w_eng").collection("comments").doc("cmt_b1"), {
    commentId: "cmt_b1",
    writingId: "w_eng",
    userId: users.userB.uid,
    commentText: "ভালো লেগেছে",
    createdAt: Date.now() + 10,
  });
  addCommentBBatch.update(userBDb.collection("writings").doc("w_eng"), { commentCount: 2 });
  await assertSucceeds(addCommentBBatch.commit());

  // 4. Delete Comment: User B CANNOT delete User A's comment; User A deletes own comment; Admin deletes User B's comment
  await assertFails(
    userBDb.collection("writings").doc("w_eng").collection("comments").doc("cmt_a1").delete()
  );

  const delOwnBatch = userADb.batch();
  delOwnBatch.delete(userADb.collection("writings").doc("w_eng").collection("comments").doc("cmt_a1"));
  delOwnBatch.update(userADb.collection("writings").doc("w_eng"), { commentCount: 1 });
  await assertSucceeds(delOwnBatch.commit());

  const delAdminBatch = adminDb.batch();
  delAdminBatch.delete(adminDb.collection("writings").doc("w_eng").collection("comments").doc("cmt_b1"));
  delAdminBatch.update(adminDb.collection("writings").doc("w_eng"), { commentCount: 0 });
  await assertSucceeds(delAdminBatch.commit());

  writingSnap = await userADb.collection("writings").doc("w_eng").get();
  assert.equal(writingSnap.data().commentCount, 0);
});
