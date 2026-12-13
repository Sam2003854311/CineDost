const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_user_001";
const ALICE_UID = "alice_viewer_001";
const BOB_UID = "bob_viewer_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTitlePayload(createdBy = ADMIN_UID, status = "published") {
  const now = new Date(Date.now() - 2000);
  return {
    title: "Orbital Rift",
    synopsis: "A deep-space crew faces an unknown cosmic anomaly.",
    mediaType: "SERIES",
    genre: "Sci-Fi",
    language: "English",
    releaseYear: 2026,
    durationMinutes: 132,
    ageRating: "U/A 13+",
    ratingScore: 8.9,
    vipRequired: true,
    featured: true,
    status,
    posterUrl: "",
    backdropUrl: "",
    streamUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
    localArtworkKey: "scifi",
    castList: ["Ananya Rao", "Vikram Sen"],
    createdBy,
    createdAt: now,
    updatedAt: now,
  };
}

function validEpisodePayload(createdBy = ADMIN_UID, status = "published") {
  const now = new Date(Date.now() - 2000);
  return {
    seasonNumber: 1,
    episodeNumber: 1,
    episodeTitle: "Signal Zero",
    synopsis: "First contact above Europa.",
    durationMinutes: 46,
    streamUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
    thumbnailUrl: "",
    status,
    createdBy,
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("titles").where("status", "==", "published").get());
  await assertFails(unauthDb.collection("titles").doc("t1").set(validTitlePayload()));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing: unverified admin email is denied admin writes", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "kamarar2003@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("titles").doc("spoof_title").set(validTitlePayload("spoof_uid"))
  );
});

test("Verified admin can create, update, and delete titles and episodes; non-admin cannot", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "kamarar2003@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Admin creates published series
  await assertSucceeds(
    adminDb.collection("titles").doc("series_1").set(validTitlePayload(ADMIN_UID, "published"))
  );

  // Admin creates draft title
  await assertSucceeds(
    adminDb.collection("titles").doc("draft_1").set(validTitlePayload(ADMIN_UID, "draft"))
  );

  // Non-admin cannot create or update titles
  await assertFails(
    aliceDb.collection("titles").doc("alice_title").set(validTitlePayload(ALICE_UID, "published"))
  );
  await assertFails(
    aliceDb.collection("titles").doc("series_1").update({ featured: false, updatedAt: new Date(Date.now() - 500) })
  );

  // Non-admin cannot inject @DocumentId 'id' field even as admin
  await assertFails(
    adminDb.collection("titles").doc("bad_id_doc").set({ id: "bad_id_doc", ...validTitlePayload(ADMIN_UID) })
  );

  // Admin partial update preserving createdAt/createdBy succeeds
  await assertSucceeds(
    adminDb.collection("titles").doc("series_1").update({
      vipRequired: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin cannot mutate immutable createdAt
  await assertFails(
    adminDb.collection("titles").doc("series_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin creates episode under series_1
  await assertSucceeds(
    adminDb.collection("titles").doc("series_1").collection("episodes").doc("ep_1")
      .set(validEpisodePayload(ADMIN_UID, "published"))
  );

  // Viewer queries: filtered published query succeeds, unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("titles").where("status", "==", "published").get()
  );
  await assertFails(aliceDb.collection("titles").get());
  await assertFails(aliceDb.collection("titles").doc("draft_1").get());

  // Viewer episode query aligned with rule
  await assertSucceeds(
    aliceDb.collection("titles").doc("series_1").collection("episodes")
      .where("status", "==", "published").get()
  );
  await assertFails(
    aliceDb.collection("titles").doc("series_1").collection("episodes").get()
  );
});

test("Curated collections enforce active filter for viewers and full CRUD for admins", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "kamarar2003@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("curated_collections").doc("col_1").set({
      name: "Originals",
      subtitle: "Best of CinePulse",
      genreFilter: "",
      sortOrder: 1,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("curated_collections").where("active", "==", true).get()
  );
  await assertFails(aliceDb.collection("curated_collections").get());
  await assertFails(aliceDb.collection("curated_collections").doc("col_1").delete());
});

test("User profile, watchlist, and watch history enforce per-user isolation and referential integrity", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("titles").doc("movie_1").set(validTitlePayload());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice creates her own profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "Hindi",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: now })
  );

  // Alice adds movie_1 to watchlist; orphan titleId fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("movie_1").set({
      titleId: "movie_1",
      addedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("missing_movie").set({
      titleId: "missing_movie",
      addedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );

  // Alice creates and updates watch_history
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("movie_1").set({
      titleId: "movie_1",
      episodeId: "",
      positionMs: 15000,
      durationMs: 120000,
      completed: false,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("movie_1").update({
      episodeId: "",
      positionMs: 65000,
      durationMs: 120000,
      completed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watch_history").get()
  );
});

test("Admin RBAC collection blocks self-promotion and allows admin delegation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "kamarar2003@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice cannot promote herself
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      adminUid: ALICE_UID,
      note: "Self-promote",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );

  // Alice can safely check her own /admins/{uid} document without PERMISSION_DENIED
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("admins").doc(BOB_UID).get());

  // Bootstrapped admin grants Alice admin role
  await assertSucceeds(
    adminDb.collection("admins").doc(ALICE_UID).set({
      adminUid: ALICE_UID,
      note: "Content Curator",
      grantedBy: ADMIN_UID,
      createdAt: now,
    })
  );

  // Now Alice can publish a title!
  await assertSucceeds(
    aliceDb.collection("titles").doc("alice_curated").set(validTitlePayload(ALICE_UID, "published"))
  );
});
