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

const STORAGE_KEY = "rayanexo_firebase_web_cfg";

export function loadEffectiveFirebaseConfig() {
  let saved = null;
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) saved = JSON.parse(raw);
  } catch {
    saved = null;
  }
  const merged = {
    ...DEFAULT_FIREBASE_CONFIG,
    ...(saved || {}),
  };
  const hasRealKey =
    merged.apiKey &&
    !merged.apiKey.startsWith("__FIREBASE") &&
    merged.appId &&
    !merged.appId.startsWith("__FIREBASE");
  const recaptchaKey =
    (saved?.recaptchaKey && saved.recaptchaKey.trim()) ||
    (!WEB_RECAPTCHA_SITE_KEY.startsWith("__FIREBASE") ? WEB_RECAPTCHA_SITE_KEY.trim() : "");
  return { config: merged, recaptchaKey, isConfigured: Boolean(hasRealKey) };
}

export function saveLocalFirebaseWebConfig(apiKey, appId, recaptchaKey = "") {
  localStorage.setItem(
    STORAGE_KEY,
    JSON.stringify({
      apiKey: apiKey.trim(),
      appId: appId.trim(),
      recaptchaKey: recaptchaKey.trim(),
    })
  );
}
