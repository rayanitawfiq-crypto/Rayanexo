// Firebase Web configuration shared with the Android APK's project & Firestore database.
// GitHub Actions automatically replaces __FIREBASE_WEB_*__ placeholders from repository secrets,
// or you can paste them once via the in-app setup dialog.
export const DEFAULT_FIREBASE_CONFIG = {
  apiKey: "__FIREBASE_WEB_API_KEY__",
  authDomain: "gen-lang-client-0573799413.firebaseapp.com",
  projectId: "gen-lang-client-0573799413",
  storageBucket: "gen-lang-client-0573799413.firebasestorage.app",
  messagingSenderId: "197618615495",
  appId: "__FIREBASE_WEB_APP_ID__",
};

export const FIRESTORE_DATABASE_ID = "ai-studio-android-e9b3830c-cfad-4d17-ad2c-f4d9658e1db4";
export const WEB_APPCHECK_DEBUG_TOKEN = "__FIREBASE_WEB_APPCHECK_DEBUG_TOKEN__";

const STORAGE_KEY = "rayanexo_firebase_web_cfg";

function cleanPlaceholder(val, fallback = "") {
  const s = String(val || "").trim();
  return s && !s.startsWith("__FIREBASE") ? s : fallback;
}

export function loadEffectiveFirebaseConfig() {
  let saved = null;
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) saved = JSON.parse(raw);
  } catch {
    saved = null;
  }
  const apiKey = (saved?.apiKey && saved.apiKey.trim()) || cleanPlaceholder(DEFAULT_FIREBASE_CONFIG.apiKey);
  const appId = (saved?.appId && saved.appId.trim()) || cleanPlaceholder(DEFAULT_FIREBASE_CONFIG.appId);
  const merged = {
    ...DEFAULT_FIREBASE_CONFIG,
    apiKey,
    appId,
  };
  const hasRealKey = Boolean(apiKey && appId);
  const appCheckDebugToken =
    (saved?.appCheckDebugToken && saved.appCheckDebugToken.trim()) ||
    cleanPlaceholder(WEB_APPCHECK_DEBUG_TOKEN);

  return {
    config: merged,
    appCheckDebugToken,
    isConfigured: hasRealKey,
  };
}

export function saveLocalFirebaseWebConfig(apiKey, appId, appCheckDebugToken = "") {
  localStorage.setItem(
    STORAGE_KEY,
    JSON.stringify({
      apiKey: String(apiKey || "").trim(),
      appId: String(appId || "").trim(),
      appCheckDebugToken: String(appCheckDebugToken || "").trim(),
    })
  );
}
