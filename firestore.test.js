const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_bharat";
const ADMIN_EMAIL = "bharatchourasiya920@gmail.com";
const ALICE_UID = "player_alice";
const BOB_UID = "player_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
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

test("Unauthenticated users are denied access to tournaments and users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tournaments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Admin can create tournament and publish private room credentials", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = nowMinus(5000);

  await assertSucceeds(
    adminDb.collection("tournaments").doc("t1").set({
      title: "Bermuda Squad Cup",
      mode: "BR",
      format: "SQUAD",
      mapName: "Bermuda",
      entryType: "PAID",
      entryFee: 50,
      prizePool: 1000,
      perKillPrize: 20,
      maxSlots: 12,
      filledSlots: 0,
      scheduleText: "Today, 8:00 PM IST",
      status: "UPCOMING",
      rulesText: "No emulators or hacks.",
      roomReleased: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("tournaments").doc("t1").collection("private").doc("room").set({
      roomId: "99482710",
      roomPassword: "FF2026",
      note: "Join 10 minutes early",
      updatedAt: nowMinus(1000),
    })
  );
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const ts = nowMinus(2000);
  await assertFails(
    spoofDb.collection("tournaments").doc("t_spoof").set({
      title: "Fake Cup",
      mode: "BR",
      format: "SOLO",
      mapName: "Bermuda",
      entryType: "FREE",
      entryFee: 0,
      prizePool: 100,
      perKillPrize: 10,
      maxSlots: 10,
      filledSlots: 0,
      scheduleText: "Now",
      status: "UPCOMING",
      roomReleased: false,
      createdBy: "spoof_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Player registration, PII isolation, and private room gate", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(10000);
    await db.collection("tournaments").doc("t1").set({
      title: "CS 4v4 Clash",
      mode: "CS",
      format: "SQUAD",
      mapName: "Factory",
      entryType: "FREE",
      entryFee: 0,
      prizePool: 500,
      perKillPrize: 25,
      maxSlots: 8,
      filledSlots: 0,
      scheduleText: "Tonight 9 PM",
      status: "UPCOMING",
      roomReleased: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("tournaments").doc("t1").collection("private").doc("room").set({
      roomId: "123456",
      roomPassword: "PASS",
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = nowMinus(2000);

  // Player signup with free 500 welcome coins is strictly denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      ign: "AliceFF",
      ffUid: "123456789",
      role: "player",
      accountStatus: "active",
      walletBalance: 500,
      matchesPlayed: 0,
      wins: 0,
      totalKills: 0,
      totalEarned: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Player signup MUST start at 0 coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      ign: "AliceFF",
      ffUid: "123456789",
      role: "player",
      accountStatus: "active",
      walletBalance: 0,
      matchesPlayed: 0,
      wins: 0,
      totalKills: 0,
      totalEarned: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Player cannot mint a WELCOME or DAILY_BONUS transaction
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_welcome_fake").set({
      userId: ALICE_UID,
      type: "WELCOME",
      direction: "CREDIT",
      amount: 500,
      title: "Fake Welcome Bonus",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_daily_fake").set({
      userId: ALICE_UID,
      type: "DAILY_BONUS",
      direction: "CREDIT",
      amount: 100,
      title: "Fake Daily Bonus",
      createdAt: ts,
    })
  );

  // Bob cannot read Alice's profile or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Non-joined Alice cannot read room credentials
  await assertFails(aliceDb.collection("tournaments").doc("t1").collection("private").doc("room").get());

  // Alice atomically joins tournament
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("tournaments").doc("t1").collection("registrations").doc(ALICE_UID), {
    userId: ALICE_UID,
    tournamentId: "t1",
    ign: "AliceFF",
    ffUid: "123456789",
    slotNumber: 1,
    kills: 0,
    rank: 0,
    prizeAwarded: 0,
    status: "JOINED",
    createdAt: nowMinus(1000),
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("registrations").doc("t1"), {
    userId: ALICE_UID,
    tournamentId: "t1",
    tournamentTitle: "CS 4v4 Clash",
    mode: "CS",
    format: "SQUAD",
    mapName: "Factory",
    entryFee: 0,
    prizePool: 500,
    scheduleText: "Tonight 9 PM",
    slotNumber: 1,
    matchStatus: "UPCOMING",
    kills: 0,
    rank: 0,
    prizeAwarded: 0,
    createdAt: nowMinus(1000),
    updatedAt: nowMinus(1000),
  });
  batch.update(aliceDb.collection("tournaments").doc("t1"), {
    filledSlots: 1,
    updatedAt: nowMinus(1000),
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    matchesPlayed: 1,
    updatedAt: nowMinus(1000),
  });
  await assertSucceeds(batch.commit());

  // Now joined Alice CAN read room credentials, Bob still CANNOT
  await assertSucceeds(aliceDb.collection("tournaments").doc("t1").collection("private").doc("room").get());
  await assertFails(bobDb.collection("tournaments").doc("t1").collection("private").doc("room").get());

  // Alice cannot elevate role or freely bump wallet balance
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "admin", updatedAt: nowMinus(500) }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ walletBalance: 99999, updatedAt: nowMinus(500) }));
});

test("Owner-only payment config & UPI payment request approval flow", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const ts = nowMinus(4000);

  // Alice cannot configure UPI/QR payment settings
  await assertFails(
    aliceDb.collection("appConfig").doc("payment").set({
      upiId: "attacker@upi",
      payeeName: "Fake",
      minDeposit: 10,
      maxDeposit: 10000,
      paymentsEnabled: true,
      dailyBonusEnabled: false,
      updatedBy: ALICE_UID,
      updatedAt: ts,
    })
  );

  // Owner configures their own UPI ID & toggles
  await assertSucceeds(
    adminDb.collection("appConfig").doc("payment").set({
      upiId: "owner@upi",
      payeeName: "Bharat FF Battle",
      qrBase64: "SAMPLEBASE64",
      instructions: "Pay and enter 12-digit UTR.",
      minDeposit: 10,
      maxDeposit: 5000,
      paymentsEnabled: true,
      dailyBonusEnabled: false,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Create Alice's profile with 0 free coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      ign: "AliceFF",
      ffUid: "123456789",
      role: "player",
      accountStatus: "active",
      walletBalance: 0,
      matchesPlayed: 0,
      wins: 0,
      totalKills: 0,
      totalEarned: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Free daily bonus coins are permanently blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 100,
      lastBonusDate: "2026-12-26",
      updatedAt: nowMinus(1000),
    })
  );

  // Alice can read owner's payment config and submit a PENDING payment request
  await assertSucceeds(aliceDb.collection("appConfig").doc("payment").get());
  await assertSucceeds(
    aliceDb.collection("paymentRequests").doc("req_1").set({
      userId: ALICE_UID,
      ign: "AliceFF",
      ffUid: "123456789",
      email: "alice@example.com",
      amount: 200,
      utrNumber: "412345678901",
      status: "PENDING",
      createdAt: nowMinus(1000),
      updatedAt: nowMinus(1000),
    })
  );

  // Alice cannot self-approve, and Bob cannot read Alice's request
  await assertFails(
    aliceDb.collection("paymentRequests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: nowMinus(500),
    })
  );
  await assertFails(bobDb.collection("paymentRequests").doc("req_1").get());

  // Only owner can approve
  await assertSucceeds(
    adminDb.collection("paymentRequests").doc("req_1").update({
      status: "APPROVED",
      adminNote: "Verified",
      updatedAt: nowMinus(500),
    })
  );
});

test("Global leaderboard privacy, anti-tamper stats, and FCM token isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const ts = nowMinus(2000);

  // Unauthenticated cannot read leaderboard
  await assertFails(unauthDb.collection("leaderboard").get());

  // Alice cannot fake initial wins or kills
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ign: "AliceFF",
      totalEarned: 99999,
      totalKills: 500,
      wins: 20,
      matchesPlayed: 20,
      updatedAt: ts,
    })
  );

  // Alice can create her initial 0-stat entry
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ign: "AliceFF",
      teamName: "Phoenix",
      totalEarned: 0,
      totalKills: 0,
      wins: 0,
      matchesPlayed: 0,
      updatedAt: ts,
    })
  );

  // Bob can read and list leaderboard
  await assertSucceeds(bobDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("leaderboard").orderBy("totalEarned", "desc").get());

  // Alice can update IGN/teamName and increment matchesPlayed, cannot inflate wins/kills/earnings
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      ign: "AlicePro",
      teamName: "PhoenixX",
      updatedAt: nowMinus(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      matchesPlayed: 1,
      updatedAt: nowMinus(900),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      wins: 10,
      updatedAt: nowMinus(800),
    })
  );
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      ign: "Hacked",
      updatedAt: nowMinus(800),
    })
  );

  // Admin can update winner stats
  await assertSucceeds(
    adminDb.collection("leaderboard").doc(ALICE_UID).update({
      wins: 1,
      totalKills: 8,
      totalEarned: 500,
      updatedAt: nowMinus(500),
    })
  );

  // FCM tokens are owner-only
  const tokenPayload = {
    userId: ALICE_UID,
    token: "sample_fcm_device_token_1234567890",
    platform: "android",
    updatedAt: ts,
  };
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").set(tokenPayload));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").set(tokenPayload));
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").get());
});

test("Live spectator score tracker access control and scheduledDate tournament support", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const ts = nowMinus(2000);

  await assertSucceeds(
    adminDb.collection("tournaments").doc("t_live").set({
      title: "Bermuda Pro Scrim",
      mode: "BR",
      format: "SQUAD",
      mapName: "Bermuda",
      entryType: "FREE",
      entryFee: 0,
      prizePool: 1500,
      perKillPrize: 25,
      maxSlots: 48,
      filledSlots: 0,
      scheduleText: "Dec 26, 8:00 PM",
      scheduledDate: "2026-12-26",
      status: "LIVE",
      roomReleased: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const scoreRef = adminDb.collection("tournaments").doc("t_live").collection("liveScores").doc(ALICE_UID);
  const aliceScoreRef = aliceDb.collection("tournaments").doc("t_live").collection("liveScores").doc(ALICE_UID);
  const unauthScoreRef = unauthDb.collection("tournaments").doc("t_live").collection("liveScores").doc(ALICE_UID);

  // Admin creates live score
  await assertSucceeds(
    scoreRef.set({
      tournamentId: "t_live",
      playerUid: ALICE_UID,
      ign: "AliceFF",
      teamName: "Phoenix",
      slotNumber: 1,
      kills: 4,
      survivalRank: 1,
      aliveStatus: "ALIVE",
      points: 16,
      updatedAt: ts,
    })
  );

  // Signed-in spectator can read & list liveScores; unauthenticated denied
  await assertSucceeds(aliceScoreRef.get());
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_live").collection("liveScores").get());
  await assertFails(unauthScoreRef.get());

  // Non-admin cannot create, update, or delete live scores
  await assertFails(
    aliceScoreRef.update({
      kills: 99,
      points: 999,
      updatedAt: nowMinus(500),
    })
  );
  await assertFails(aliceScoreRef.delete());

  // Admin can update & delete live scores
  await assertSucceeds(
    scoreRef.update({
      kills: 7,
      aliveStatus: "WINNER",
      points: 25,
      updatedAt: nowMinus(500),
    })
  );
  await assertSucceeds(scoreRef.delete());
});

test("Winning prize UPI withdrawal, owner QR scanner config, and diamond system removed", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const ts = nowMinus(4000);

  // Owner uploads custom QR scanner image & sets 1 Coin = ₹1 with withdrawals enabled
  await assertSucceeds(
    adminDb.collection("appConfig").doc("payment").set({
      upiId: "owner@upi",
      payeeName: "Bharat FF Battle",
      qrBase64: "CUSTOM_QR_SCANNER_BASE64",
      instructions: "Scan my QR and submit 12-digit UTR.",
      minDeposit: 10,
      maxDeposit: 10000,
      minWithdraw: 50,
      maxWithdraw: 5000,
      coinValueInr: 1,
      paymentsEnabled: true,
      withdrawEnabled: true,
      dailyBonusEnabled: true,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Non-admin cannot modify QR scanner or coin value
  await assertFails(
    aliceDb.collection("appConfig").doc("payment").update({
      qrBase64: "FAKE_QR",
      coinValueInr: 10,
      updatedAt: nowMinus(1000),
    })
  );

  // Create Alice profile with 0 free coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      ign: "AliceFF",
      ffUid: "123456789",
      role: "player",
      accountStatus: "active",
      walletBalance: 0,
      matchesPlayed: 0,
      wins: 0,
      totalKills: 0,
      totalEarned: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Even when config doc has dailyBonusEnabled: true, player still CANNOT claim free +100 coins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 100,
      lastBonusDate: "2026-12-26",
      updatedAt: nowMinus(1200),
    })
  );

  // Seed Alice with 500 earned prize coins (simulating owner-verified deposit / prize award)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      walletBalance: 500,
      totalEarned: 500,
    });
  });

  // Diamond exchange collection is completely locked/removed
  await assertFails(
    aliceDb.collection("diamondExchanges").doc("dx_removed").set({
      userId: ALICE_UID,
      ign: "AliceFF",
      ffUid: "123456789",
      email: "alice@example.com",
      packId: "pack_100",
      packName: "100 Diamonds",
      diamonds: 100,
      coinsCost: 100,
      status: "PENDING",
      createdAt: nowMinus(1000),
      updatedAt: nowMinus(1000),
    })
  );

  // Alice atomically submits a winning prize withdrawal request to her UPI
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("withdrawRequests").doc("wd_1"), {
    userId: ALICE_UID,
    ign: "AliceFF",
    ffUid: "123456789",
    email: "alice@example.com",
    amount: 200,
    upiId: "alice@ybl",
    accountName: "Alice",
    status: "PENDING",
    createdAt: nowMinus(1000),
    updatedAt: nowMinus(1000),
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 300,
    updatedAt: nowMinus(1000),
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_1"), {
    userId: ALICE_UID,
    type: "WITHDRAW",
    direction: "DEBIT",
    amount: 200,
    title: "Withdraw to alice@ybl",
    referenceId: "wd_1",
    createdAt: nowMinus(1000),
  });
  await assertSucceeds(batch.commit());

  // Unauthenticated and Bob cannot read Alice's withdrawal request
  await assertFails(unauthDb.collection("withdrawRequests").doc("wd_1").get());
  await assertFails(bobDb.collection("withdrawRequests").doc("wd_1").get());

  // Alice cannot self-mark PAID or request more than remaining balance
  await assertFails(
    aliceDb.collection("withdrawRequests").doc("wd_1").update({
      status: "PAID",
      updatedAt: nowMinus(500),
    })
  );
  await assertFails(
    aliceDb.collection("withdrawRequests").doc("wd_too_big").set({
      userId: ALICE_UID,
      ign: "AliceFF",
      ffUid: "123456789",
      email: "alice@example.com",
      amount: 999,
      upiId: "alice@ybl",
      status: "PENDING",
      createdAt: nowMinus(500),
      updatedAt: nowMinus(500),
    })
  );

  // Admin can mark PAID with payout UTR
  await assertSucceeds(
    adminDb.collection("withdrawRequests").doc("wd_1").update({
      status: "PAID",
      payoutUtr: "UTR412345678901",
      adminNote: "Paid via UPI",
      updatedAt: nowMinus(300),
    })
  );

  // When owner disables withdrawals, Alice cannot create a new request
  await assertSucceeds(
    adminDb.collection("appConfig").doc("payment").update({
      withdrawEnabled: false,
      updatedAt: nowMinus(200),
    })
  );
  await assertFails(
    aliceDb.collection("withdrawRequests").doc("wd_paused").set({
      userId: ALICE_UID,
      ign: "AliceFF",
      ffUid: "123456789",
      email: "alice@example.com",
      amount: 50,
      upiId: "alice@ybl",
      status: "PENDING",
      createdAt: nowMinus(100),
      updatedAt: nowMinus(100),
    })
  );
});



