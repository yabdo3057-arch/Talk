const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_root_001";
const OWNER_EMAIL = "yabdo3057@gmail.com";
const ADMIN_UID = "admin_staff_002";
const ALICE_UID = "alice_host_123";
const BOB_UID = "bob_member_456";
const EVE_UID = "eve_outsider_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function ownerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// =============================================================================
// 1. OWNER HIERARCHY & SPOOFING PROTECTION
// =============================================================================

test("Owner RBAC: spoofed unverified owner email is rejected; verified Owner has full exclusive governance", async () => {
  const spoofedOwnerDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();
  const realOwnerDb = ownerDb();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  // Spoofed unverified email cannot write platformConfig or staffRoles
  await assertFails(
    spoofedOwnerDb.collection("platformConfig").doc("global").set({
      announcementBanner: "Hacked",
      maintenanceMode: false,
      allowRoomCreation: true,
      globalChatEnabled: true,
      updatedBy: "spoof_uid",
      updatedAt: now,
    })
  );

  // Verified Owner can write global platformConfig
  await assertSucceeds(
    realOwnerDb.collection("platformConfig").doc("global").set({
      announcementBanner: "Welcome to TalkStage Official Launch!",
      maintenanceMode: false,
      allowRoomCreation: true,
      globalChatEnabled: true,
      updatedBy: OWNER_UID,
      updatedAt: now,
    })
  );

  // Any signed-in user can read global config, but cannot list or edit it
  await assertSucceeds(bobDb.collection("platformConfig").doc("global").get());
  await assertFails(bobDb.collection("platformConfig").get());

  // Verified Owner appoints ADMIN_UID as Admin in staffRoles
  await assertSucceeds(
    realOwnerDb.collection("staffRoles").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Admin Sam",
      handle: "adminsam",
      role: "admin",
      canCloseRooms: true,
      canBanUsers: true,
      canManageReports: true,
      assignedBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin CANNOT modify staffRoles or platformConfig (Owner-only authority!)
  await assertFails(
    adminDb.collection("staffRoles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      handle: "bob",
      role: "admin",
      canCloseRooms: true,
      canBanUsers: true,
      canManageReports: true,
      assignedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("platformConfig").doc("global").update({
      maintenanceMode: true,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(adminDb.collection("staffRoles").get());

  // Owner CAN list all staffRoles and revoke an admin
  await assertSucceeds(realOwnerDb.collection("staffRoles").get());
  await assertSucceeds(realOwnerDb.collection("staffRoles").doc(ADMIN_UID).delete());
});

// =============================================================================
// 2. OWNER ROOM OVERRIDE, FEATURING & GLOBAL BAN ENFORCEMENT
// =============================================================================

test("Owner can feature, force-close, reopen, and delete any room; banned users blocked from creating rooms or messaging", async () => {
  const realOwnerDb = ownerDb();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const created = pastDate(10000);

  // Alice creates a private room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_priv_1").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      title: "Private Lounge",
      topic: "VIP talk",
      category: "Social",
      bannerKey: "social",
      visibility: "private",
      roomCode: "7777",
      roomStatus: "live",
      maxStageSeats: 4,
      memberCount: 1,
      stageCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot self-feature her own room
  await assertFails(
    aliceDb.collection("rooms").doc("room_priv_1").update({
      featured: true,
      updatedAt: pastDate(2000),
    })
  );

  // Owner can list ALL rooms (including private), feature, close, reopen, and delete
  await assertSucceeds(realOwnerDb.collection("rooms").get());
  await assertSucceeds(
    realOwnerDb.collection("rooms").doc("room_priv_1").update({
      featured: true,
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    realOwnerDb.collection("rooms").doc("room_priv_1").update({
      roomStatus: "ended",
      updatedAt: pastDate(1200),
    })
  );
  // Owner can reopen an ended room (terminal lock override), whereas Alice cannot
  await assertFails(
    aliceDb.collection("rooms").doc("room_priv_1").update({
      roomStatus: "live",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    realOwnerDb.collection("rooms").doc("room_priv_1").update({
      roomStatus: "live",
      updatedAt: pastDate(900),
    })
  );

  // Owner globally bans Eve
  await assertSucceeds(
    realOwnerDb.collection("bannedUsers").doc(EVE_UID).set({
      userId: EVE_UID,
      displayName: "Eve",
      reason: "Repeated harassment",
      bannedBy: OWNER_UID,
      createdAt: pastDate(800),
    })
  );

  // Banned user Eve CANNOT create a room or send messages
  await assertFails(
    eveDb.collection("rooms").doc("eve_room").set({
      hostId: EVE_UID,
      hostName: "Eve",
      title: "Banned Room",
      topic: "",
      category: "Social",
      bannerKey: "social",
      visibility: "public",
      roomStatus: "live",
      maxStageSeats: 4,
      memberCount: 1,
      stageCount: 1,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    eveDb.collection("rooms").doc("room_priv_1").collection("messages").doc("eve_msg").set({
      roomId: "room_priv_1",
      senderId: EVE_UID,
      senderName: "Eve",
      senderRole: "listener",
      messageType: "text",
      text: "Blocked text",
      createdAt: pastDate(400),
    })
  );

  // Non-owner cannot spoof senderRole = 'owner'
  await assertFails(
    aliceDb.collection("rooms").doc("room_priv_1").collection("messages").doc("spoof_msg").set({
      roomId: "room_priv_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderRole: "owner",
      messageType: "text",
      text: "Fake owner",
      createdAt: pastDate(400),
    })
  );

  // Real Owner can send message with senderRole = 'owner' and delete Alice's room
  await assertSucceeds(
    realOwnerDb.collection("rooms").doc("room_priv_1").collection("messages").doc("owner_msg").set({
      roomId: "room_priv_1",
      senderId: OWNER_UID,
      senderName: "Owner",
      senderRole: "owner",
      messageType: "text",
      text: "Official owner announcement",
      createdAt: pastDate(300),
    })
  );
  await assertSucceeds(realOwnerDb.collection("rooms").doc("room_priv_1").delete());
});

// =============================================================================
// 3. PROFILES, PALS, DIRECT THREADS & REPORT RESOLUTION
// =============================================================================

test("Standard profiles, pals, direct threads, and Owner report resolution work with strict isolation", async () => {
  const realOwnerDb = ownerDb();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice",
      bio: "Hello",
      status: "online",
      discoverable: true,
      roomsHostedCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner can list all profiles; non-owner unfiltered list denied
  await assertSucceeds(realOwnerDb.collection("publicProfiles").get());
  await assertFails(bobDb.collection("publicProfiles").get());
  await assertSucceeds(bobDb.collection("publicProfiles").where("discoverable", "==", true).get());

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: futureDate(),
    })
  );

  // Direct thread isolation
  const sorted = [ALICE_UID, BOB_UID].sort();
  const threadId = `${sorted[0]}_${sorted[1]}`;
  await assertSucceeds(
    aliceDb.collection("directThreads").doc(threadId).set({
      participantIds: sorted,
      userAId: sorted[0],
      userAName: "Alice",
      userBId: sorted[1],
      userBName: "Bob",
      lastMessageText: "",
      lastSenderId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(eveDb.collection("directThreads").doc(threadId).get());

  // Safety report: Bob creates 'open' report, cannot self-resolve; Owner can list & resolve
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_101").set({
      reporterId: BOB_UID,
      targetType: "user",
      targetId: EVE_UID,
      reason: "Spamming",
      status: "open",
      createdAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("reports").doc("rep_101").update({
      status: "resolved",
      reviewedBy: BOB_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(realOwnerDb.collection("reports").get());
  await assertSucceeds(
    realOwnerDb.collection("reports").doc("rep_101").update({
      status: "resolved",
      resolutionNote: "User warned and banned",
      reviewedBy: OWNER_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(realOwnerDb.collection("reports").doc("rep_101").delete());
});

// =============================================================================
// 4. PALTALK NICKNAMES (4+ USER, 1-3 ADMIN/OWNER ONLY) & CROWN GIFT LEVELING
// =============================================================================

test("Paltalk Nicknames & Crown Gifts: standard users limited to 4+ English chars; Owner/Admin mint 1-3 chars; peer gifts raise crown 1-5 safely", async () => {
  const realOwnerDb = ownerDb();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  // Appoint ADMIN_UID with Red Admin Job Title
  await assertSucceeds(
    realOwnerDb.collection("staffRoles").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "SamAdmin",
      handle: "samadmin",
      role: "admin",
      jobTitle: "HEAD ADMIN",
      canMintShortNicks: true,
      canCloseRooms: true,
      canBanUsers: true,
      canManageReports: true,
      assignedBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Standard user Alice CANNOT register 1, 2, or 3 letter nicknames
  for (const shortNick of ["A", "DJ", "VIP"]) {
    await assertFails(
      aliceDb.collection("nicknames").doc(shortNick.toLowerCase()).set({
        nickname: shortNick,
        lowerNickname: shortNick.toLowerCase(),
        ownerUid: ALICE_UID,
        isRareShort: true,
        createdBy: ALICE_UID,
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  // Standard user Alice CANNOT register non-English nickname
  await assertFails(
    aliceDb.collection("nicknames").doc("ahmed").set({
      nickname: "احمد",
      lowerNickname: "ahmed",
      ownerUid: ALICE_UID,
      isRareShort: false,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Standard user Alice CAN register a 4+ English letter nickname
  await assertSucceeds(
    aliceDb.collection("nicknames").doc("alex").set({
      nickname: "Alex",
      lowerNickname: "alex",
      ownerUid: ALICE_UID,
      isRareShort: false,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner CAN mint a 1-letter Royal nickname; Admin CAN mint a 2- or 3-letter rare nickname
  await assertSucceeds(
    realOwnerDb.collection("nicknames").doc("k").set({
      nickname: "K",
      lowerNickname: "k",
      ownerUid: OWNER_UID,
      isRareShort: true,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("nicknames").doc("vip").set({
      nickname: "VIP",
      lowerNickname: "vip",
      ownerUid: BOB_UID,
      isRareShort: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create Alice & Bob profiles (Alice cannot spoof authorityTier = 'owner' or 'admin')
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alex",
      handle: "alex",
      bio: "",
      status: "online",
      discoverable: true,
      roomsHostedCount: 0,
      authorityTier: "owner",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alex",
      handle: "alex",
      nickname: "Alex",
      nicknameRegistered: true,
      authorityTier: "member",
      staffTitle: "",
      crownLevel: 0,
      crownPoints: 0,
      coinBalance: 500,
      bio: "Hello",
      status: "online",
      discoverable: true,
      roomsHostedCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("publicProfiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bobby",
      handle: "bobby",
      nickname: "Bobby",
      nicknameRegistered: true,
      authorityTier: "member",
      staffTitle: "",
      crownLevel: 0,
      crownPoints: 0,
      coinBalance: 500,
      bio: "Hi",
      status: "online",
      discoverable: true,
      roomsHostedCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice CANNOT self-inflate her own crownLevel/crownPoints
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).update({
      crownPoints: 1500,
      crownLevel: 3,
      updatedAt: pastDate(1500),
    })
  );

  // Bob sends a gift to Alice -> increments Alice's crownPoints & upgrades crownLevel to 1!
  await assertSucceeds(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      crownPoints: 125,
      crownLevel: 1,
      updatedAt: pastDate(1200),
    })
  );

  // Bob CANNOT touch Alice's displayName or authorityTier during a gift update
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      crownPoints: 250,
      crownLevel: 1,
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );
});
