const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write any AkışTV collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/playlists`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/channels`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}/syncState/current`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}/preferences/settings`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/playlists/pl_1`).set({
      userId: ALICE_UID,
      name: "Unauthorized",
      sourceUrl: "",
      channelCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create and update Xtream & M3U playlists; cross-user blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/playlists/pl_xtream`).set({
      userId: ALICE_UID,
      name: "Ev Xtream",
      sourceUrl: "",
      sourceType: "XTREAM",
      xtreamServer: "http://panel.example.com:8080",
      xtreamUsername: "demo_user",
      xtreamPassword: "secret_password",
      channelCount: 150,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List & refresh
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/playlists`).get());
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/playlists/pl_xtream`).update({
      channelCount: 180,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked (especially protecting Xtream credentials)
  await assertFails(bob.doc(`users/${ALICE_UID}/playlists/pl_xtream`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/playlists`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/playlists/pl_xtream`).delete());

  // Invalid sourceType rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/playlists/pl_bad`).set({
      userId: ALICE_UID,
      name: "Bad",
      sourceUrl: "",
      sourceType: "HACK",
      channelCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Immutable createdAt rejection
  await assertFails(
    alice.doc(`users/${ALICE_UID}/playlists/pl_xtream`).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Channel VOD/SERIES with cover art and IMDb rating validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/channels/ch_vod1`).set({
      userId: ALICE_UID,
      playlistId: "pl_xtream",
      title: "Inception",
      groupName: "Bilim Kurgu",
      streamUrl: "http://panel.example.com:8080/movie/demo/pass/101.mp4",
      logoUrl: "https://image.tmdb.org/t/p/w500/example.jpg",
      contentType: "VOD",
      rating: "8.8",
      releaseYear: "2010",
      plot: "Rüyalar içinde geçen bir gerilim.",
      externalId: "101",
      favorite: false,
      positionMs: 0,
      durationMs: 0,
      lastDeviceName: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/channels/ch_series1`).set({
      userId: ALICE_UID,
      playlistId: "pl_xtream",
      title: "Örnek Dizi",
      groupName: "Dram",
      streamUrl: "http://panel.example.com:8080",
      logoUrl: "https://image.tmdb.org/t/p/w500/series.jpg",
      contentType: "SERIES",
      rating: "9.1",
      releaseYear: "2023",
      plot: "Sürükleyici bir hikaye.",
      externalId: "550",
      favorite: true,
      positionMs: 0,
      durationMs: 0,
      lastDeviceName: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Refresh metadata action with IMDb rating
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/channels/ch_vod1`).update({
      title: "Inception (4K)",
      rating: "8.8",
      releaseYear: "2010",
      plot: "Güncellenmiş özet.",
      logoUrl: "https://image.tmdb.org/t/p/w500/example2.jpg",
      contentType: "VOD",
      groupName: "Bilim Kurgu",
      playlistId: "pl_xtream",
      externalId: "101",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Playback progress sync
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/channels/ch_vod1`).update({
      positionMs: 124500,
      durationMs: 8880000,
      lastDeviceName: "Google TV",
      lastPlayedAt: new Date(Date.now() - 500),
      contentType: "VOD",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid contentType
  await assertFails(
    alice.doc(`users/${ALICE_UID}/channels/ch_vod1`).update({
      contentType: "OTHER",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("SyncState current snapshot with IMDb rating and Preferences", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/syncState/current`).set({
      userId: ALICE_UID,
      channelId: "ch_vod1",
      playlistId: "pl_xtream",
      channelTitle: "Inception",
      groupName: "Bilim Kurgu",
      streamUrl: "http://panel.example.com:8080/movie/demo/pass/101.mp4",
      logoUrl: "https://image.tmdb.org/t/p/w500/example.jpg",
      contentType: "VOD",
      rating: "8.8",
      releaseYear: "2010",
      positionMs: 95000,
      durationMs: 8880000,
      deviceName: "Google TV",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/syncState/current`).update({
      positionMs: 120000,
      rating: "8.8",
      releaseYear: "2010",
      deviceName: "Pixel 8",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bob.doc(`users/${ALICE_UID}/syncState/current`).get());

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/preferences/settings`).set({
      userId: ALICE_UID,
      autoResume: true,
      seekStepSeconds: 10,
      createdAt: past,
      updatedAt: past,
    })
  );
});
