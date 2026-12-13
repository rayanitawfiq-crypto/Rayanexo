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
export const WEB_RECAPTCHA_SITE_KEY = "__FIREBASE_WEB_RECAPTCHA_KEY__";
export const WEB_RECAPTCHA_PROVIDER = "__FIREBASE_WEB_RECAPTCHA_PROVIDER__";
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
  const recaptchaKey =
    (saved?.recaptchaKey && saved.recaptchaKey.trim()) ||
    cleanPlaceholder(WEB_RECAPTCHA_SITE_KEY);
  const rawProvider =
    (saved?.recaptchaProvider && saved.recaptchaProvider.trim().toLowerCase()) ||
    cleanPlaceholder(WEB_RECAPTCHA_PROVIDER, "v3").toLowerCase();
  const recaptchaProvider = rawProvider === "enterprise" ? "enterprise" : "v3";
  const appCheckDebugToken =
    (saved?.appCheckDebugToken && saved.appCheckDebugToken.trim()) ||
    cleanPlaceholder(WEB_APPCHECK_DEBUG_TOKEN);

  return {
    config: merged,
    recaptchaKey,
    recaptchaProvider,
    appCheckDebugToken,
    isConfigured: hasRealKey,
  };
}

export function saveLocalFirebaseWebConfig(
  apiKey,
  appId,
  recaptchaKey = "",
  recaptchaProvider = "v3",
  appCheckDebugToken = ""
) {
  localStorage.setItem(
    STORAGE_KEY,
    JSON.stringify({
      apiKey: String(apiKey || "").trim(),
      appId: String(appId || "").trim(),
      recaptchaKey: String(recaptchaKey || "").trim(),
      recaptchaProvider: recaptchaProvider === "enterprise" ? "enterprise" : "v3",
      appCheckDebugToken: String(appCheckDebugToken || "").trim(),
    })
  );
}
