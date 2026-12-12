const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_001";
const BOB_UID = "bob_user_002";
const ADMIN_UID = "admin_sagar_001";
const ADMIN_EMAIL = "sagartmagar05@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    email: `${uid}@example.com`,
    displayName: "Sagar Magar",
    photoUrl: "https://example.com/avatar.png",
    preferredLanguage: "ENGLISH",
    voiceGender: "FEMALE",
    personality: "DARK_ASSISTANT",
    ttsEnabled: true,
    plan: "FREE",
    planExpiresAtMillis: 0,
    dailyRequestsUsed: 0,
    lastUsageDate: "2026-12-10",
    totalRequests: 0,
    banned: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validPaymentRequestPayload(reqId, uid, planRequested, amount, now) {
  return {
    requestId: reqId,
    userId: uid,
    userEmail: `${uid}@example.com`,
    userName: "Alice User",
    planRequested,
    amount,
    screenshotBase64: "A".repeat(200),
    note: "Paid via QR eSewa",
    status: "PENDING",
    reviewedBy: "",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users are blocked from all Dark GPT collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("app_config").doc("features").get());
  await assertFails(unauth.collection("system_logs").get());
  await assertFails(unauth.collection("payment_requests").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
});

test("User profile prevents self-upgrade to PLUS/PRO and enforces 1-month auto-expiry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)));

  // Allowed user preference & usage counter update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "HINDI",
      personality: "SENIOR_DEV",
      dailyRequestsUsed: 3,
      totalRequests: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self-upgrading plan to PLUS or PRO must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "PLUS",
      planExpiresAtMillis: Date.now() + 86400000 * 30,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "PRO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin grants active PLUS plan expiring in the future; owner CANNOT expire early
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      plan: "PLUS",
      planExpiresAtMillis: Date.now() + 600000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "FREE",
      planExpiresAtMillis: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // When planExpiresAtMillis is in the past, owner auto-deactivation to FREE succeeds
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      plan: "PRO",
      planExpiresAtMillis: Date.now() - 10000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "FREE",
      planExpiresAtMillis: 0,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Non-admin cannot list /users and cross-user access fails
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Owner can delete own account profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Admin RBAC: strictly sagartmagar05@gmail.com; other emails and unverified tokens fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const oldAdminDb = testEnv
    .authenticatedContext("old_uid", { email: "sagarmthapa09@gmail.com", email_verified: true })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const created = new Date(Date.now() - 5000);
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)));

  const configPayload = {
    imageGenEnabled: true,
    videoGenEnabled: true,
    codeHelperEnabled: true,
    gameCreatorEnabled: true,
    docToolsEnabled: true,
    freeDailyLimit: 25,
    plusDailyLimit: 150,
    proDailyLimit: 500,
    updatedAt: created,
  };
  await assertFails(aliceDb.collection("app_config").doc("features").set(configPayload));
  await assertFails(oldAdminDb.collection("app_config").doc("features").set(configPayload));
  await assertFails(spoofedAdminDb.collection("app_config").doc("features").set(configPayload));

  // Verified admin writes feature config and regular user can read it
  await assertSucceeds(adminDb.collection("app_config").doc("features").set(configPayload));
  await assertSucceeds(aliceDb.collection("app_config").doc("features").get());

  // Verified admin can list users and upgrade Alice to PRO with 30-day expiry
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      plan: "PRO",
      planExpiresAtMillis: Date.now() + 86400000 * 30,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // User can log own diagnostic error, only Admin can read logs
  await assertSucceeds(
    aliceDb.collection("system_logs").doc("err_1").set({
      userId: ALICE_UID,
      feature: "IMAGE_GEN",
      severity: "ERROR",
      message: "Timeout after 60s",
      createdAt: created,
    })
  );
  await assertFails(aliceDb.collection("system_logs").get());
  await assertSucceeds(adminDb.collection("system_logs").get());
});

test("QR Payment screenshot requests enforce prices (199/499), ownership, and Admin-only approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Wrong price for PLUS (must be 199) or PRO (must be 499) fails
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_bad_price").set(
      validPaymentRequestPayload("pay_bad_price", ALICE_UID, "PLUS", 50, now)
    )
  );
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_preapproved").set({
      ...validPaymentRequestPayload("pay_preapproved", ALICE_UID, "PRO", 499, now),
      status: "APPROVED",
    })
  );

  // Valid PLUS (199) submission succeeds
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_alice_plus").set(
      validPaymentRequestPayload("pay_alice_plus", ALICE_UID, "PLUS", 199, now)
    )
  );

  // Owner can query own payment requests; other user cannot read them
  await assertSucceeds(
    aliceDb.collection("payment_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("payment_requests").doc("pay_alice_plus").get()
  );
  await assertFails(
    aliceDb.collection("payment_requests").get()
  );

  // Owner cannot self-approve payment request
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_alice_plus").update({
      status: "APPROVED",
      reviewedBy: "alice",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all requests and approve Alice's request
  await assertSucceeds(adminDb.collection("payment_requests").get());
  await assertSucceeds(
    adminDb.collection("payment_requests").doc("pay_alice_plus").update({
      status: "APPROVED",
      reviewedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Chats, code/game/doc creations, and edits honor strict schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("c1").set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "USER",
      text: "Summarize this PDF in Hindi",
      mode: "DOCS",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("c1").update({
      text: "Summarize this PDF in Japanese",
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "PDF Summary",
      lastMessagePreview: "Summarize this PDF",
      pinned: false,
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").update({
      title: "Hindi PDF Notes",
      pinned: true,
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("c1").delete()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creations").doc("game_1").set({
      userId: ALICE_UID,
      mediaType: "GAME",
      prompt: "Neon space shooter in HTML5",
      title: "Neon Blaster HTML",
      aspectRatio: "16:9",
      localFileName: "game_1.html",
      sceneCount: 1,
      scriptSummary: "Canvas arcade shooter",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});
