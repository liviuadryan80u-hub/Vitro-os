const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vitroos";
const BOB_UID = "bob_vitroos";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleSettings(uid, now) {
  return {
    userId: uid,
    themeMode: "ADAPTIVE",
    activeIconStyle: "LIQUID_GLASS",
    iconPackPackage: "",
    gridColumns: 4,
    gridRows: 6,
    iconScale: 1.0,
    batterySaverGlass: false,
    autoDailyTheme: true,
    showNotificationBadges: true,
    showSmartWidgets: true,
    dockPackages: ["com.android.dialer"],
    pinnedPackages: ["com.android.settings"],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot access VitroOS collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(db.collection("users").doc(ALICE_UID).collection("settings").doc("profile").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("settings").doc("profile").set(sampleSettings(ALICE_UID, past)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("folders").get());
});

test("Owner can create, read, list, and partially update settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("profile");

  await assertSucceeds(ref.set(sampleSettings(ALICE_UID, past)));
  await assertSucceeds(ref.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("settings").get());
  await assertSucceeds(ref.update({ themeMode: "NIGHT", batterySaverGlass: true, gridColumns: 6, iconScale: 1.25, showHomeLabels: false, showSearchBar: true, updatedAt: new Date(Date.now() - 1000) }));

  // Reject ghost field & future timestamp & immutable createdAt mutation & invalid grid
  await assertFails(ref.update({ ghostField: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(ref.update({ themeMode: "DAY", updatedAt: new Date(Date.now() + 60000) }));
  await assertFails(ref.update({ createdAt: new Date(Date.now() - 100), updatedAt: new Date(Date.now() - 100) }));
  await assertFails(ref.update({ gridColumns: 2, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(ref.update({ gridColumns: 99, updatedAt: new Date(Date.now() - 500) }));
});

test("Cross-user access is strictly denied across settings, vault, and folders", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobDb = ctx.firestore();
    await bobDb.collection("users").doc(BOB_UID).collection("settings").doc("profile").set(sampleSettings(BOB_UID, past));
    await bobDb.collection("users").doc(BOB_UID).collection("vault").doc("config").set({
      userId: BOB_UID,
      hiddenPackages: ["com.secret.app"],
      lockedPackages: ["com.secret.app"],
      requireBiometric: true,
      autoLockSeconds: 30,
      disguiseIcon: false,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("settings").doc("profile").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("vault").doc("config").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("vault").doc("config").update({ requireBiometric: false, updatedAt: new Date(Date.now() - 1000) }));
});

test("Owner can manage dailyThemes, gestures, folders, vault, and smartInsights", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyThemes").doc("MONDAY").set({
      userId: ALICE_UID,
      dayOfWeek: "MONDAY",
      title: "Glacial Start",
      accentHex: "#38BDF8",
      glassOpacity: 0.28,
      blurIntensity: 18,
      backdropPreset: "AUTO",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyThemes").doc("TUESDAY").set({
      userId: ALICE_UID,
      dayOfWeek: "TUESDAY",
      title: "Bad Color",
      accentHex: "NOTHEX",
      glassOpacity: 0.28,
      blurIntensity: 18,
      backdropPreset: "AUTO",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gestures").doc("SWIPE_UP").set({
      userId: ALICE_UID,
      trigger: "SWIPE_UP",
      action: "OPEN_DRAWER",
      enabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gestures").doc("PINCH_IN").set({
      userId: ALICE_UID,
      trigger: "PINCH_IN",
      action: "LOCAL_SORT",
      enabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("folders").doc("ai_work").set({
      userId: ALICE_UID,
      name: "Focus Work",
      packages: ["com.android.settings"],
      source: "GEMINI_AI",
      sortOrder: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("folders").doc("local_social").set({
      userId: ALICE_UID,
      name: "Social & Chat",
      packages: ["com.whatsapp"],
      source: "LOCAL",
      sortOrder: 2,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault").doc("config").set({
      userId: ALICE_UID,
      hiddenPackages: [],
      lockedPackages: [],
      requireBiometric: true,
      autoLockSeconds: 60,
      disguiseIcon: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("smartInsights").doc("latest").set({
      userId: ALICE_UID,
      headline: "Dimineata productiva",
      summary: "Aplicatiile tale de comunicare si utilitare sunt cele mai folosite acum.",
      focusTip: "Activeaza modul Economic seara pentru autonomie maxima.",
      recommendedPackages: ["com.android.settings"],
      suggestedWidgetTitle: "Ritm Zilnic",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject @DocumentId `id` key on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("folders").doc("bad_id_key").set({
      id: "bad_id_key",
      userId: ALICE_UID,
      name: "Forbidden Id",
      packages: [],
      source: "MANUAL",
      sortOrder: 2,
      createdAt: past,
      updatedAt: past,
    })
  );
});
