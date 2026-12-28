const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCLOUD_PROJECT || process.env.GCP_PROJECT || "demo-taha-test";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 2000);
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

test("Unauthenticated users and any non-user public collections are strictly denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-14").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("latest").get()
  );
  await assertFails(unauthDb.collection("gatherings").get());
  await assertFails(aliceDb.collection("gatherings").get());
  await assertFails(aliceDb.collection("gatherings").doc("g_1").set({ title: "Public" }));
  await assertFails(aliceDb.collection("users").get());
});

test("User profile: owner can create and update valid profile, others are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina",
      preferredMethod: "MWL",
      streakDays: 3,
      totalPrayersLogged: 15,
      totalDhikrCount: 99,
      unlockedBadges: ["first_prayer"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      streakDays: 99,
      updatedAt: pastTimestamp(),
    })
  );
  // Shadow field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTimestamp(),
    })
  );
  // Valid update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakDays: 4,
      totalPrayersLogged: 20,
      updatedAt: pastTimestamp(),
    })
  );
});

test("Worship logs: owner can write valid daily log and query own subcollection; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-14").set({
      userId: ALICE_UID,
      dateKey: "2026-11-14",
      fajrDone: true,
      dhuhrDone: true,
      asrDone: false,
      maghribDone: false,
      ishaDone: false,
      sunnahCount: 4,
      dhikrCount: 33,
      quranPages: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("worship_logs").get()
  );
  // Invalid dateKey mismatch rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-15").set({
      userId: ALICE_UID,
      dateKey: "2026-11-14",
      fajrDone: true,
      dhuhrDone: false,
      asrDone: false,
      maghribDone: false,
      ishaDone: false,
      sunnahCount: 0,
      dhikrCount: 0,
      quranPages: 0,
      createdAt: ts,
    })
  );
});

test("Cloud backups: owner can create, read, update, and delete snapshot; cross-user and shadow fields blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTimestamp();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("latest");

  const validCreate = {
    userId: ALICE_UID,
    schemaVersion: 1,
    deviceLabel: "Pixel 9",
    settings: {
      cityName: "Cairo",
      language: "ar",
      use24Hour: false,
    },
    worshipSummary: {
      streakDays: 7,
      totalPrayersLogged: 35,
      bookmarksCount: 2,
    },
    recentPrayerLogs: [
      {
        dateKey: "2026-11-19",
        fajrDone: true,
        dhuhrDone: true,
        asrDone: true,
        maghribDone: false,
        ishaDone: false,
        sunnahCount: 4,
        dhikrCount: 99,
        quranPages: 4,
      },
    ],
    recentDhikrSessions: [],
    quranBookmarks: [
      {
        surahNumber: 2,
        ayahNumber: 255,
        surahName: "Al-Baqarah",
        arabicSnippet: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ",
        pageNumber: 42,
        savedAtMillis: 1700000000000,
      },
    ],
    customTasbihPresets: [],
    ayahNotes: [
      {
        surahNumber: 2,
        ayahNumber: 255,
        noteText: "Ayat Al-Kursi reflection",
        updatedAt: 1700000000000,
      },
    ],
    personalDuas: [
      {
        title: "دعاء للوالدين",
        content: "رب ارحمهما كما ربياني صغيرا",
        category: "عام",
        updatedAt: 1700000000000,
      },
    ],
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated blocked
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("latest").set(validCreate)
  );

  // Owner create succeeds
  await assertSucceeds(docRef.set(validCreate));

  // Owner read & list succeed; Bob denied
  await assertSucceeds(docRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cloud_backups").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("latest").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_backups").get());

  // Shadow field or immutable field mutation rejected
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    docRef.update({
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
  // Future timestamp rejected
  await assertFails(
    docRef.update({
      deviceLabel: "Pixel 9 Pro",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Owner valid partial update succeeds
  await assertSucceeds(
    docRef.update({
      schemaVersion: 2,
      deviceLabel: "Pixel 9 Pro",
      settings: validCreate.settings,
      worshipSummary: validCreate.worshipSummary,
      recentPrayerLogs: validCreate.recentPrayerLogs,
      recentDhikrSessions: [],
      quranBookmarks: validCreate.quranBookmarks,
      customTasbihPresets: [],
      ayahNotes: validCreate.ayahNotes,
      personalDuas: validCreate.personalDuas,
      updatedAt: pastTimestamp(),
    })
  );

  // Bob cannot delete Alice's cloud backup; Alice can delete her own backup for account deletion
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("latest").delete());
  await assertSucceeds(docRef.delete());
});

test("Group Khatmah rooms: authenticated create/join/claim, scoped list, schema/immutability guards, owner-only delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const roomCode = "RAMADAN26";
  const ts = pastTimestamp();

  const aliceRoomRef = aliceDb.collection("khatmah_rooms").doc(roomCode);
  const bobRoomRef = bobDb.collection("khatmah_rooms").doc(roomCode);

  const validRoom = {
    roomCode,
    title: "Family Khatmah",
    ownerId: ALICE_UID,
    ownerName: "Amina",
    memberUids: [ALICE_UID],
    juzStatuses: {
      "1": {
        status: "CLAIMED",
        uid: ALICE_UID,
        name: "Amina",
        updatedAtMillis: 1700000000000,
      },
    },
    completedCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated access denied
  await assertFails(unauthDb.collection("khatmah_rooms").doc(roomCode).set(validRoom));
  await assertFails(unauthDb.collection("khatmah_rooms").doc(roomCode).get());
  await assertFails(unauthDb.collection("khatmah_rooms").get());

  // Invalid room code format denied
  await assertFails(
    aliceDb.collection("khatmah_rooms").doc("bad_code!").set({ ...validRoom, roomCode: "bad_code!" })
  );

  // Spoofed ownerId denied
  await assertFails(
    bobDb.collection("khatmah_rooms").doc(roomCode).set(validRoom)
  );

  // Alice creates valid room
  await assertSucceeds(aliceRoomRef.set(validRoom));

  // Unscoped collection list denied; scoped member list allowed for Alice, denied for Bob until he joins
  await assertFails(aliceDb.collection("khatmah_rooms").get());
  await assertSucceeds(
    aliceDb.collection("khatmah_rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("khatmah_rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob can fetch room by invite code and join + claim Juz 2
  await assertSucceeds(bobRoomRef.get());
  await assertSucceeds(
    bobRoomRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      juzStatuses: {
        ...validRoom.juzStatuses,
        "2": {
          status: "COMPLETED",
          uid: BOB_UID,
          name: "Bilal",
          updatedAtMillis: 1700000005000,
        },
      },
      completedCount: 1,
      updatedAt: pastTimestamp(),
    })
  );

  // Now Bob can list his joined rooms
  await assertSucceeds(
    bobDb.collection("khatmah_rooms").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Non-owner Bob cannot rename the room, tamper with ownerId/createdAt, add shadow fields, or delete
  await assertFails(
    bobRoomRef.update({
      title: "Hijacked Title",
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    bobRoomRef.update({
      ownerId: BOB_UID,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    bobRoomRef.update({
      isAdmin: true,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(bobRoomRef.delete());
  await assertFails(charlieDb.collection("khatmah_rooms").doc(roomCode).delete());

  // Owner Alice can rename and delete
  await assertSucceeds(
    aliceRoomRef.update({
      title: "Ramadan Family Khatmah",
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(aliceRoomRef.delete());
});

test("Group Khatmah rooms: block non-owner member eviction, Juz stealing, tampering, and UID forgery; allow self-leave and own Juz edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieUid = "charlie_789";
  const daveUid = "dave_000";
  const charlieDb = testEnv.authenticatedContext(charlieUid).firestore();
  const roomCode = "SECURE26";
  const ts = pastTimestamp();

  const aliceRoomRef = aliceDb.collection("khatmah_rooms").doc(roomCode);
  const bobRoomRef = bobDb.collection("khatmah_rooms").doc(roomCode);
  const charlieRoomRef = charlieDb.collection("khatmah_rooms").doc(roomCode);

  const aliceJuz1 = {
    status: "CLAIMED",
    uid: ALICE_UID,
    name: "Amina",
    updatedAtMillis: 1700000000000,
  };
  const bobJuz2 = {
    status: "CLAIMED",
    uid: BOB_UID,
    name: "Bilal",
    updatedAtMillis: 1700000001000,
  };

  await assertSucceeds(
    aliceRoomRef.set({
      roomCode,
      title: "Secure Family Khatmah",
      ownerId: ALICE_UID,
      ownerName: "Amina",
      memberUids: [ALICE_UID],
      juzStatuses: { "1": aliceJuz1 },
      completedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob joins and claims Juz 2
  await assertSucceeds(
    bobRoomRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      juzStatuses: { "1": aliceJuz1, "2": bobJuz2 },
      completedCount: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Charlie joins without touching Juz slots
  await assertSucceeds(
    charlieRoomRef.update({
      memberUids: [ALICE_UID, BOB_UID, charlieUid],
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 1: Non-owner Bob attempts to evict Charlie
  await assertFails(
    bobRoomRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 2: Non-owner Bob attempts duplicate-UID eviction of Charlie
  await assertFails(
    bobRoomRef.update({
      memberUids: [ALICE_UID, ALICE_UID, BOB_UID],
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 3: Non-owner Bob attempts to add arbitrary user Dave
  await assertFails(
    bobRoomRef.update({
      memberUids: [ALICE_UID, BOB_UID, charlieUid, daveUid],
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 4: Non-owner Bob attempts to steal Alice's Juz 1
  await assertFails(
    bobRoomRef.update({
      juzStatuses: {
        "1": {
          status: "CLAIMED",
          uid: BOB_UID,
          name: "Bilal",
          updatedAtMillis: 1700000009000,
        },
        "2": bobJuz2,
      },
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 5: Non-owner Bob attempts to tamper with Alice's Juz 1 (mark COMPLETED)
  await assertFails(
    bobRoomRef.update({
      juzStatuses: {
        "1": {
          ...aliceJuz1,
          status: "COMPLETED",
          updatedAtMillis: 1700000009000,
        },
        "2": bobJuz2,
      },
      completedCount: 1,
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 5b: Non-owner Bob attempts to inflate completedCount without touching any Juz
  await assertFails(
    bobRoomRef.update({ completedCount: 30, updatedAt: pastTimestamp() })
  );

  // Attack 6: Non-owner Bob attempts to delete/release Alice's Juz 1
  await assertFails(
    bobRoomRef.update({
      juzStatuses: { "2": bobJuz2 },
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 7: Non-owner Bob attempts to forge Alice's UID on unassigned Juz 3
  await assertFails(
    bobRoomRef.update({
      juzStatuses: {
        "1": aliceJuz1,
        "2": bobJuz2,
        "3": {
          status: "CLAIMED",
          uid: ALICE_UID,
          name: "Amina",
          updatedAtMillis: 1700000009000,
        },
      },
      updatedAt: pastTimestamp(),
    })
  );

  // Attack 8: Invalid Juz key outside 1..30 is rejected
  await assertFails(
    bobRoomRef.update({
      juzStatuses: {
        "1": aliceJuz1,
        "2": bobJuz2,
        "99": {
          status: "CLAIMED",
          uid: BOB_UID,
          name: "Bilal",
          updatedAtMillis: 1700000009000,
        },
      },
      updatedAt: pastTimestamp(),
    })
  );

  // Legitimate: Bob completes his own Juz 2
  const bobJuz2Completed = {
    ...bobJuz2,
    status: "COMPLETED",
    updatedAtMillis: 1700000010000,
  };
  await assertSucceeds(
    bobRoomRef.update({
      juzStatuses: { "1": aliceJuz1, "2": bobJuz2Completed },
      completedCount: 1,
      updatedAt: pastTimestamp(),
    })
  );

  // Legitimate: Bob releases his own Juz 2
  await assertSucceeds(
    bobRoomRef.update({
      juzStatuses: { "1": aliceJuz1 },
      completedCount: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Legitimate: Charlie leaves the room (removing only himself)
  await assertSucceeds(
    charlieRoomRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTimestamp(),
    })
  );

  // Legitimate: Owner Alice can release another member's Juz slot
  await assertSucceeds(
    bobRoomRef.update({
      juzStatuses: { "1": aliceJuz1, "2": bobJuz2 },
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(
    aliceRoomRef.update({
      juzStatuses: { "1": aliceJuz1 },
      completedCount: 0,
      updatedAt: pastTimestamp(),
    })
  );
});

test("Hardened rules: owner invalid juzStatuses, 50-member cap, duplicate memberUids, roomCode >= 8 chars, cloud_backups 'latest'-only, and worship_logs bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTimestamp();

  // 1. cloud_backups only allows backupId == 'latest'
  const validBackup = {
    userId: ALICE_UID,
    schemaVersion: 1,
    deviceLabel: "Pixel 9",
    settings: { cityName: "Cairo" },
    worshipSummary: { streakDays: 1 },
    recentPrayerLogs: [],
    recentDhikrSessions: [],
    quranBookmarks: [],
    customTasbihPresets: [],
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("arbitrary_id").set(validBackup)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("latest").set(validBackup)
  );

  // 2. worship_logs field bounds validation (sunnahCount <= 50, dhikrCount <= 100000, quranPages <= 604, non-negative)
  const baseLog = {
    userId: ALICE_UID,
    dateKey: "2026-11-28",
    fajrDone: true,
    dhuhrDone: true,
    asrDone: true,
    maghribDone: true,
    ishaDone: true,
    sunnahCount: 12,
    dhikrCount: 100,
    quranPages: 20,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-28").set({
      ...baseLog,
      sunnahCount: 51,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-28").set({
      ...baseLog,
      dhikrCount: 100001,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-28").set({
      ...baseLog,
      quranPages: 605,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-28").set({
      ...baseLog,
      quranPages: -1,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("worship_logs").doc("2026-11-28").set(baseLog)
  );

  // 3. roomCode shorter than 8 characters is rejected
  const shortCode = "ABC123";
  await assertFails(
    aliceDb.collection("khatmah_rooms").doc(shortCode).set({
      roomCode: shortCode,
      title: "Short Code Room",
      ownerId: ALICE_UID,
      ownerName: "Amina",
      memberUids: [ALICE_UID],
      juzStatuses: {},
      completedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 4. Create valid room for owner juzStatuses validation, duplicate UID, and 50-member limit tests
  const roomCode = "HARDEN26";
  const aliceRoomRef = aliceDb.collection("khatmah_rooms").doc(roomCode);
  await assertSucceeds(
    aliceRoomRef.set({
      roomCode,
      title: "Hardened Khatmah",
      ownerId: ALICE_UID,
      ownerName: "Amina",
      memberUids: [ALICE_UID],
      juzStatuses: {},
      completedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner submitting invalid juzStatuses entry (invalid status / missing fields / extra field) must fail
  await assertFails(
    aliceRoomRef.update({
      juzStatuses: {
        "1": {
          status: "HACKED_STATUS",
          uid: ALICE_UID,
          name: "Amina",
          updatedAtMillis: 1700000000000,
        },
      },
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    aliceRoomRef.update({
      juzStatuses: {
        "1": {
          status: "CLAIMED",
          uid: ALICE_UID,
          name: "Amina",
          updatedAtMillis: 1700000000000,
          injected: true,
        },
      },
      updatedAt: pastTimestamp(),
    })
  );

  // Duplicate memberUids rejected even for owner
  await assertFails(
    aliceRoomRef.update({
      memberUids: [ALICE_UID, ALICE_UID],
      updatedAt: pastTimestamp(),
    })
  );

  // 50 members allowed, 51st member rejected for both owner and self-joining non-owner
  const fiftyMembers = [ALICE_UID];
  for (let i = 1; i < 50; i++) {
    fiftyMembers.push(`member_${i}`);
  }
  await assertSucceeds(
    aliceRoomRef.update({
      memberUids: fiftyMembers,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    aliceRoomRef.update({
      memberUids: [...fiftyMembers, "member_50"],
      updatedAt: pastTimestamp(),
    })
  );
  const member51Db = testEnv.authenticatedContext("member_51").firestore();
  await assertFails(
    member51Db.collection("khatmah_rooms").doc(roomCode).update({
      memberUids: [...fiftyMembers, "member_51"],
      updatedAt: pastTimestamp(),
    })
  );
});


