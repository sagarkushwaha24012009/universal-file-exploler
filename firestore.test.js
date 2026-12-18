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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workspaces").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workspaces").doc("ws_1").set({
      userId: ALICE_UID,
      name: "Work",
      colorToken: "CORAL",
      description: "Test",
      pinnedCount: 0,
      itemUris: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete workspace; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const wsRef = aliceDb.collection("users").doc(ALICE_UID).collection("workspaces").doc("ws_design");

  await assertSucceeds(wsRef.set({
    userId: ALICE_UID,
    name: "Design Assets",
    colorToken: "CORAL",
    description: "SVGs, icons, and mockups",
    pinnedCount: 1,
    itemUris: ["content://com.android.providers.downloads/document/1"],
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workspaces").get());
  await assertSucceeds(wsRef.update({ name: "Brand Assets", updatedAt: new Date(Date.now() - 1000) }));

  // Shadow update & immutable field violation denied
  await assertFails(wsRef.update({ extraField: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(wsRef.update({ createdAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 500) }));
  await assertFails(wsRef.update({ name: "Bad", updatedAt: new Date(Date.now() + 60000) }));

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workspaces").doc("ws_design").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workspaces").get());
  await assertSucceeds(wsRef.delete());
});

test("Bookmark creation enforces schema and forbids extra id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks");

  await assertSucceeds(col.doc("bm_1").set({
    userId: ALICE_UID,
    displayName: "spec.pdf",
    extension: "pdf",
    mimeType: "application/pdf",
    departmentId: "documents",
    uriString: "content://provider/doc/1",
    sizeBytes: 24576,
    sha256Hex: "abc123",
    tags: ["spec", "work"],
    note: "Review later",
    favorite: true,
    createdAt: now,
    updatedAt: now,
  }));

  await assertFails(col.doc("bm_bad").set({
    id: "bm_bad",
    userId: ALICE_UID,
    displayName: "bad.pdf",
    extension: "pdf",
    mimeType: "application/pdf",
    departmentId: "documents",
    uriString: "content://provider/doc/2",
    sizeBytes: 100,
    sha256Hex: "",
    tags: [],
    note: "",
    favorite: false,
    createdAt: now,
    updatedAt: now,
  }));
});

test("AiSession, Preset, and Preferences validate enums and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("aiSessions").doc("sess_1").set({
    userId: ALICE_UID,
    title: "Code Review",
    contextFileName: "MainActivity.kt",
    mode: "CODE",
    lastPrompt: "Explain this file",
    lastResponse: "This configures App Check and hosts Compose navigation.",
    messageCount: 2,
    createdAt: now,
    updatedAt: now,
  }));

  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("aiSessions").doc("sess_bad").set({
    userId: ALICE_UID,
    title: "Invalid",
    contextFileName: "",
    mode: "UNKNOWN_MODE",
    lastPrompt: "",
    lastResponse: "",
    messageCount: 0,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("pre_1").set({
    userId: ALICE_UID,
    name: "WebP 80%",
    sourceCategory: "Images",
    targetFormat: "webp",
    quality: 80,
    maxDimensionPx: 1920,
    stripMetadata: true,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("default").set({
    userId: ALICE_UID,
    darkModeEnabled: false,
    highContrastBorders: true,
    defaultViewMode: "GRID",
    aiConsentGranted: true,
    defaultAiMode: "BALANCED",
    stripExifOnExport: true,
    updatedAt: now,
  }));

  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("other").set({
    userId: ALICE_UID,
    darkModeEnabled: false,
    highContrastBorders: true,
    defaultViewMode: "GRID",
    aiConsentGranted: false,
    defaultAiMode: "QUICK",
    stripExifOnExport: false,
    updatedAt: now,
  }));
});
