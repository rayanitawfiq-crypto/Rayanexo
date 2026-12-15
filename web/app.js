import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  GoogleAuthProvider,
  GithubAuthProvider,
  OAuthProvider,
  signInWithPopup,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  updateProfile,
  sendPasswordResetEmail,
  signOut,
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  addDoc,
  updateDoc,
  deleteDoc,
  onSnapshot,
  query,
  where,
  orderBy,
  limit,
  serverTimestamp,
  writeBatch,
  runTransaction,
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";

import {
  FIRESTORE_DATABASE_ID,
  loadEffectiveFirebaseConfig,
  saveLocalFirebaseWebConfig,
} from "./firebase-config.js";
import { APP_LANGUAGES, STRINGS } from "./i18n.js";

const ADMIN_EMAIL = "rayanitawfiq@gmail.com";
const DEFAULT_TELEGRAM_URL = "https://t.me/+9647504852195";
const DEFAULT_WHATSAPP_URL = "https://wa.me/9647504852195";
const DEFAULT_PORTAL_URL = "https://gen-lang-client-0573799413.web.app";

const ICONS = {
  menu: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 9h16M4 15h16"/></svg>`,
  plus: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>`,
  close: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12"/></svg>`,
  chevronDown: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6"/></svg>`,
  check: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>`,
  sparkle: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="m12 3 1.9 5.3L19 10.2l-5.1 1.9L12 17.5l-1.9-5.4L5 10.2l5.1-1.9Z"/></svg>`,
  library: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2Z"/></svg>`,
  image: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="18" height="18" rx="4"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/></svg>`,
  video: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="5" width="14" height="14" rx="3"/><path d="m16 10 6-3v10l-6-3Z"/></svg>`,
  globe: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9.5"/><path d="M2.5 12h19M12 2.5a14 14 0 0 1 0 19 14 14 0 0 1 0-19Z"/></svg>`,
  crown: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="m3 18 1.5-10 4.5 4 3-6 3 6 4.5-4L21 18Z"/><path d="M4 21h16"/></svg>`,
  shield: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z"/></svg>`,
  paperclip: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="m21.4 11.1-9.2 9.2a6 6 0 0 1-8.5-8.5l9.2-9.2a4 4 0 1 1 5.7 5.7l-9.2 9.2a2 2 0 1 1-2.8-2.8l8.5-8.5"/></svg>`,
  arrowUp: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V5M5 12l7-7 7 7"/></svg>`,
  edit: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/></svg>`,
  trash: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18M8 6V4h8v2M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/></svg>`,
  copy: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>`,
  download: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3"/></svg>`,
  user: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4"/><path d="M20 21a8 8 0 0 0-16 0"/></svg>`,
  external: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/></svg>`,
  expand: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M15 3h6v6M9 21H3v-6M21 3l-7 7M3 21l7-7"/></svg>`,
  zoomIn: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3M11 8v6M8 11h6"/></svg>`,
  zoomOut: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3M8 11h6"/></svg>`,
  database: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><ellipse cx="12" cy="5" rx="9" ry="3"/><path d="M3 5v14c0 1.66 4 3 9 3s9-1.34 9-3V5M3 12c0 1.66 4 3 9 3s9-1.34 9-3"/></svg>`,
};

const PLANS = {
  free: { wire: "free", chatLimit: 30, imageLimit: 5, videoLimit: 50, defaultUsd: 0 },
  starter: { wire: "starter", chatLimit: 500, imageLimit: 80, videoLimit: 1000, defaultUsd: 20 },
  pro: { wire: "pro", chatLimit: 1500, imageLimit: 250, videoLimit: 3000, defaultUsd: 45 },
  ultra: { wire: "ultra", chatLimit: 4000, imageLimit: 600, videoLimit: 7500, defaultUsd: 99 },
  business: { wire: "business", chatLimit: 10000, imageLimit: 1500, videoLimit: 20000, defaultUsd: 200 },
};

const MODEL_OPTIONS = [
  { id: "gemini-4-hydrogen", label: "Pro Chat", tag: "Flagship reasoning" },
  { id: "gemini-3.8-flash", label: "Balanced Chat", tag: "Fast & smart" },
  { id: "gemini-3.5-flash-lite", label: "Fast Chat", tag: "Instant replies" },
];

const DEFAULT_PAYMENT_METHODS = [
  { id: "fib", methodId: "fib", displayName: "First Iraq Bank (FIB)", short: "FIB", accountName: "Rayanexo Official", accountNumber: "", instructions: "", enabled: true, sortOrder: 1 },
  { id: "zain_cash", methodId: "zain_cash", displayName: "Zain Cash", short: "Zain", accountName: "Rayanexo Official", accountNumber: "", instructions: "", enabled: true, sortOrder: 2 },
  { id: "super_qi", methodId: "super_qi", displayName: "SuperQi", short: "Qi", accountName: "Rayanexo Official", accountNumber: "", instructions: "", enabled: true, sortOrder: 3 },
  { id: "fastpay", methodId: "fastpay", displayName: "FastPay", short: "FP", accountName: "Rayanexo Official", accountNumber: "", instructions: "", enabled: true, sortOrder: 4 },
  { id: "usdt_trc20", methodId: "usdt_trc20", displayName: "USDT (TRC20)", short: "USDT", accountName: "Rayanexo Official", accountNumber: "", instructions: "", enabled: true, sortOrder: 5 },
];

const state = {
  firebaseReady: false,
  app: null,
  auth: null,
  db: null,
  ai: null,
  aiMod: null,
  user: null,
  userProfile: null,
  isAdmin: false,
  lang: localStorage.getItem("pref_lang") || "en",
  theme: localStorage.getItem("pref_theme") || "dark",
  section: "ASK",
  selectedModel: MODEL_OPTIONS[0].id,
  modelMenuOpen: false,
  selectedChatId: null,
  chats: [],
  messages: [],
  optimisticPrompt: null,
  streamingText: null,
  isSending: false,
  attachedImage: null,
  attachedFile: null,
  creations: [],
  websiteProjects: [],
  paymentConfigs: [...DEFAULT_PAYMENT_METHODS],
  billingSettings: {
    iqdPerUsd: 1690,
    starterPriceUsd: 20,
    proPriceUsd: 45,
    ultraPriceUsd: 99,
    businessPriceUsd: 200,
    telegramUrl: DEFAULT_TELEGRAM_URL,
    whatsappUrl: DEFAULT_WHATSAPP_URL,
    webPortalUrl: "",
  },
  userOrders: [],
  adminOrders: [],
  adminTab: "orders",
  adminOrderFilter: "pending",
  libraryFilter: "all",
  webState: {
    projectId: null,
    html: "",
    title: "",
    mode: "preview",
    viewport: "mobile",
    loading: false,
    useDb: false,
    messages: [],
    steps: [],
    fullscreenOpen: false,
    zoom: 1,
    publishedSiteId: null,
    publishedUrl: "",
    publishing: false,
    userStartedNew: false,
  },
  imageState: { ratio: "1:1", style: "Photorealistic", items: [], pending: null, loading: false },
  videoState: { duration: "10s", ratio: "16:9", style: "Cinematic", items: [], pending: null, stageText: "", loading: false },
  searchQuery: "",
  pendingAuthAction: null,
  localPrefSyncUntil: 0,
  unsubs: [],
};

function t() {
  return STRINGS[state.lang] || STRINGS.en;
}

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function formatIqd(amount) {
  return Number(amount || 0).toLocaleString("en-US");
}

function planSpec(planWire) {
  return PLANS[planWire] || PLANS.free;
}

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

function videoCostFor(dur) {
  if (dur === "5s") return 10;
  if (dur === "15s") return 25;
  return 15;
}

function usageForToday() {
  const p = state.userProfile;
  const spec = planSpec(p?.plan);
  const sameDay = p?.dailyDate === todayIso();
  return {
    plan: p?.plan || "free",
    chatUsed: sameDay ? Number(p?.chatUsedToday || 0) : 0,
    imageUsed: sameDay ? Number(p?.imageUsedToday || 0) : 0,
    videoUsed: sameDay ? Number(p?.videoUsedToday || 0) : 0,
    chatLimit: spec.chatLimit,
    imageLimit: spec.imageLimit,
    videoLimit: spec.videoLimit,
  };
}

let toastTimer = null;
function showToast(msg) {
  const el = document.getElementById("toastBanner");
  if (!el || !msg) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add("hidden"), 4000);
}
document.getElementById("toastBanner")?.addEventListener("click", () => {
  document.getElementById("toastBanner")?.classList.add("hidden");
});

function formatAuthError(err) {
  const code = err?.code || "";
  if (code === "auth/unauthorized-domain") {
    return t().unauthorizedDomainNote.replace("%s", window.location.hostname || "domain");
  }
  return err?.message || "Authentication failed";
}

function applyLocaleAndTheme() {
  const langMeta = APP_LANGUAGES.find((l) => l.code === state.lang) || APP_LANGUAGES[0];
  document.documentElement.lang = langMeta.code;
  document.documentElement.dir = langMeta.rtl ? "rtl" : "ltr";
  document.documentElement.setAttribute("data-theme", state.theme === "light" ? "light" : "dark");
  const metaTheme = document.querySelector('meta[name="theme-color"]');
  if (metaTheme) metaTheme.setAttribute("content", state.theme === "light" ? "#f2f2f7" : "#000000");
}

function renderMarkdown(md) {
  let text = escapeHtml(md);
  text = text.replace(/```(\w*)\n([\s\S]*?)```/g, (_, _lang, code) => `<pre><code>${code.trim()}</code></pre>`);
  text = text.replace(/`([^`]+)`/g, "<code>$1</code>");
  text = text.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  text = text.replace(/\n/g, "<br/>");
  return text;
}

function compressImageFileToBase64(file, maxDim = 720, maxLen = 320000) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    const url = URL.createObjectURL(file);
    img.onload = () => {
      URL.revokeObjectURL(url);
      const scale = Math.min(maxDim / img.width, maxDim / img.height, 1);
      const canvas = document.createElement("canvas");
      canvas.width = Math.max(1, Math.round(img.width * scale));
      canvas.height = Math.max(1, Math.round(img.height * scale));
      const ctx = canvas.getContext("2d");
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      let quality = 0.82;
      let b64 = "";
      do {
        b64 = canvas.toDataURL("image/jpeg", quality).split(",")[1] || "";
        quality -= 0.14;
      } while (b64.length > maxLen && quality >= 0.25);
      resolve(b64);
    };
    img.onerror = (e) => {
      URL.revokeObjectURL(url);
      reject(e);
    };
    img.src = url;
  });
}

// Strict Gemini turn-alternation sanitizer:
// Ensures history starts with 'user', strictly alternates 'user' <-> 'model',
// and NEVER ends with 'user' before calling chat.sendMessageStream().
function buildSanitizedGeminiHistory(messages) {
  const cleaned = [];
  for (const m of messages.slice(-14)) {
    const text = String(m?.content || "").trim();
    if (!text) continue;
    const role = m.role === "model" ? "model" : "user";
    if (cleaned.length === 0 && role === "model") continue;
    if (cleaned.length > 0 && cleaned[cleaned.length - 1].role === role) {
      // Replace consecutive same-role message with the newer one to keep strict alternation
      cleaned[cleaned.length - 1] = { role, parts: [{ text }] };
    } else {
      cleaned.push({ role, parts: [{ text }] });
    }
  }
  while (cleaned.length > 0 && cleaned[cleaned.length - 1].role === "user") {
    cleaned.pop();
  }
  return cleaned;
}

function isNonTransientAiError(err) {
  const msg = String(err?.message || err || "").toLowerCase();
  return (
    msg.includes("app check") ||
    msg.includes("appcheck") ||
    /\b(400|401|403)\b/.test(msg)
  );
}

function isAppCheckFailure(err) {
  const msg = String(err?.message || err || "").toLowerCase();
  return (
    msg.includes("app check") ||
    msg.includes("appcheck") ||
    msg.includes("[401]") ||
    msg.includes("401 ")
  );
}

function handleAiFailure(err, fallbackMsg) {
  if (isAppCheckFailure(err)) {
    showToast(t().appCheckInvalidNote);
    return;
  }
  showToast(err?.message || fallbackMsg);
}

function effectiveBillingSettings() {
  const raw = state.billingSettings || {};
  const isLegacyDoc = raw.starterPriceUsd == null;
  const tg =
    !raw.telegramUrl || raw.telegramUrl.includes("rayanexo_support")
      ? DEFAULT_TELEGRAM_URL
      : raw.telegramUrl;
  const wa =
    !raw.whatsappUrl || raw.whatsappUrl.includes("9647500000000")
      ? DEFAULT_WHATSAPP_URL
      : raw.whatsappUrl;
  return {
    iqdPerUsd: Number(raw.iqdPerUsd) || 1690,
    starterPriceUsd: isLegacyDoc ? 20 : Number(raw.starterPriceUsd) || 20,
    proPriceUsd: isLegacyDoc ? 45 : Number(raw.proPriceUsd) || 45,
    ultraPriceUsd: isLegacyDoc ? 99 : Number(raw.ultraPriceUsd) || 99,
    businessPriceUsd: isLegacyDoc ? 200 : Number(raw.businessPriceUsd) || 200,
    telegramUrl: tg,
    whatsappUrl: wa,
    webPortalUrl: (raw.webPortalUrl || "").trim(),
  };
}

function buildPublicSiteUrl(siteId) {
  const bs = effectiveBillingSettings();
  const baseRaw = bs.webPortalUrl || `${window.location.origin}${window.location.pathname}`;
  const clean = baseRaw.split("?")[0];
  return `${clean}?site=${encodeURIComponent(siteId)}`;
}

function injectRayanexoDbRuntime(rawHtml, siteId, initialZoom = 1) {
  const html = String(rawHtml || "");
  const guardCss = `<meta name="viewport" content="width=device-width, initial-scale=1.0"/><style>html,body{min-height:100%;max-width:100%;overflow-x:hidden;box-sizing:border-box;margin:0;}*,*::before,*::after{box-sizing:border-box;}</style>`;
  const bridgeJs = `<script>(function(){
    try{
      window.localStorage.getItem("__rx_test");
    }catch(_){
      var mem={};
      var store={getItem:function(k){return Object.prototype.hasOwnProperty.call(mem,k)?mem[k]:null;},setItem:function(k,v){mem[String(k)]=String(v);},removeItem:function(k){delete mem[String(k)];},clear:function(){mem={};},key:function(i){return Object.keys(mem)[i]||null;},get length(){return Object.keys(mem).length;}};
      try{Object.defineProperty(window,"localStorage",{value:store,configurable:true});}catch(e){}
      try{Object.defineProperty(window,"sessionStorage",{value:store,configurable:true});}catch(e){}
    }
    var z=${Number(initialZoom) || 1};
    if(z!==1){try{document.documentElement.style.zoom=String(z);}catch(e){}}
    var pending={};var seq=0;
    window.addEventListener("message",function(ev){
      var d=ev.data;if(!d)return;
      if(d.__rxZoom!=null){try{document.documentElement.style.zoom=String(d.__rxZoom);}catch(e){}return;}
      if(!d.__rayanexoDbRes||!pending[d.reqId])return;
      var cb=pending[d.reqId];delete pending[d.reqId];
      if(d.error)cb.reject(new Error(d.error));else cb.resolve(d.result);
    });
    window.addEventListener("DOMContentLoaded",function(){
      setTimeout(function(){
        try{
          if(document.body){
            var cs=getComputedStyle(document.body);
            if(cs.opacity==="0")document.body.style.opacity="1";
            document.querySelectorAll("[data-aos],.reveal,.fade-in,section,main").forEach(function(el){
              if(getComputedStyle(el).opacity==="0")el.style.opacity="1";
            });
          }
        }catch(e){}
      },750);
    });
    function call(op,col,id,data){
      return new Promise(function(resolve,reject){
        var reqId="rx_"+(++seq)+"_"+Date.now();
        pending[reqId]={resolve:resolve,reject:reject};
        window.parent.postMessage({__rayanexoDb:true,reqId:reqId,siteId:${JSON.stringify(siteId || "__draft__")},op:op,col:col||"items",id:id||"",data:data||null},"*");
        setTimeout(function(){if(pending[reqId]){delete pending[reqId];reject(new Error("DB timeout"));}},10000);
      });
    }
    window.RayanexoDB={
      getAll:function(col){return call("getAll",col);},
      add:function(col,data){return call("add",col,"",data);},
      update:function(col,id,data){return call("update",col,id,data);},
      remove:function(col,id){return call("remove",col,id);}
    };
  })();<\/script>`;
  const injection = guardCss + bridgeJs;
  if (/<head[^>]*>/i.test(html)) {
    return html.replace(/<head[^>]*>/i, (m) => `${m}\n${injection}`);
  }
  return `<!DOCTYPE html><html><head>${injection}</head><body>${html}</body></html>`;
}

let dbBridgeInstalled = false;
function installRayanexoDbBridge(resolveSiteIdFn) {
  if (dbBridgeInstalled) return;
  dbBridgeInstalled = true;
  window.addEventListener("message", async (ev) => {
    const msg = ev.data;
    if (!msg || !msg.__rayanexoDb) return;
    const reply = (payload) => {
      try {
        ev.source?.postMessage({ __rayanexoDbRes: true, reqId: msg.reqId, ...payload }, "*");
      } catch {}
    };
    try {
      const siteId = resolveSiteIdFn(msg.siteId);
      const col = String(msg.col || "items");
      if (!siteId || siteId === "__draft__" || !state.db) {
        const lsKey = `rayanexo_draft_db_${col}`;
        let rows = [];
        try {
          rows = JSON.parse(localStorage.getItem(lsKey) || "[]");
        } catch {}
        if (msg.op === "getAll") {
          return reply({ result: rows });
        }
        if (msg.op === "add") {
          const id = Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
          const item = { id, collection: col, ...(msg.data || {}), createdAt: Date.now() };
          rows.unshift(item);
          localStorage.setItem(lsKey, JSON.stringify(rows));
          return reply({ result: item });
        }
        if (msg.op === "update") {
          rows = rows.map((r) => (r.id === msg.id ? { ...r, ...(msg.data || {}) } : r));
          localStorage.setItem(lsKey, JSON.stringify(rows));
          return reply({ result: true });
        }
        if (msg.op === "remove") {
          rows = rows.filter((r) => r.id !== msg.id);
          localStorage.setItem(lsKey, JSON.stringify(rows));
          return reply({ result: true });
        }
        return reply({ result: null });
      }

      const dataCol = collection(state.db, "publishedSites", siteId, "data");
      if (msg.op === "getAll") {
        const snap = await getDocs(query(dataCol, where("col", "==", col), limit(100)));
        const rows = snap.docs
          .map((d) => {
            const raw = d.data();
            let parsed = {};
            try {
              parsed = JSON.parse(raw.payload || "{}");
            } catch {}
            const ts = raw.createdAt?.toMillis?.() || 0;
            return { id: d.id, ...parsed, _ts: ts };
          })
          .sort((a, b) => b._ts - a._ts)
          .map(({ _ts, ...rest }) => rest);
        return reply({ result: rows });
      }
      if (msg.op === "add") {
        const cleanData = msg.data || {};
        await addDoc(dataCol, {
          col,
          payload: JSON.stringify(cleanData).slice(0, 50000),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        }).then((ref) => reply({ result: { id: ref.id, ...cleanData } }));
        return;
      }
      if (msg.op === "update") {
        const docRef = doc(state.db, "publishedSites", siteId, "data", String(msg.id));
        const existingSnap = await getDoc(docRef);
        let prev = {};
        if (existingSnap.exists()) {
          try {
            prev = JSON.parse(existingSnap.data().payload || "{}");
          } catch {}
        }
        const merged = { ...prev, ...(msg.data || {}) };
        await updateDoc(docRef, {
          col,
          payload: JSON.stringify(merged).slice(0, 50000),
          updatedAt: serverTimestamp(),
        });
        return reply({ result: { id: String(msg.id), ...merged } });
      }
      if (msg.op === "remove") {
        await deleteDoc(doc(state.db, "publishedSites", siteId, "data", String(msg.id)));
        return reply({ result: true });
      }
      reply({ result: null });
    } catch (err) {
      reply({ error: err?.message || "Database error" });
    }
  });
}

async function launchPublicPublishedSite(siteId) {
  const host = document.getElementById("publishedSiteHost");
  const appEl = document.getElementById("app");
  if (!host || !state.db) return;
  if (appEl) appEl.classList.add("hidden");
  host.classList.remove("hidden");
  host.innerHTML = `<div style="display:flex;height:100%;align-items:center;justify-content:center;background:#000;color:#fff;font-family:sans-serif"><div class="typing-dots"><span></span><span></span><span></span></div></div>`;
  try {
    const snap = await getDoc(doc(state.db, "publishedSites", siteId));
    if (!snap.exists()) {
      host.innerHTML = `<div style="display:flex;height:100%;align-items:center;justify-content:center;background:#000;color:#fff;padding:24px;text-align:center">${escapeHtml(t().siteNotFound)}</div>`;
      return;
    }
    const data = snap.data();
    document.title = data.title || "Rayanexo Site";
    installRayanexoDbBridge(() => siteId);
    const iframe = document.createElement("iframe");
    iframe.setAttribute("sandbox", "allow-scripts allow-forms allow-modals allow-popups");
    iframe.srcdoc = injectRayanexoDbRuntime(data.html || data.htmlContent || "", siteId);
    host.innerHTML = "";
    host.appendChild(iframe);
  } catch (err) {
    host.innerHTML = `<div style="display:flex;height:100%;align-items:center;justify-content:center;background:#000;color:#fff;padding:24px;text-align:center">${escapeHtml(err?.message || t().siteNotFound)}</div>`;
  }
}

async function initFirebase() {
  const {
    config,
    appCheckDebugToken,
    isConfigured,
  } = loadEffectiveFirebaseConfig();
  if (!isConfigured) {
    state.firebaseReady = false;
    return;
  }

  try {
    state.app = initializeApp(config);
    state.auth = getAuth(state.app);
    state.db = getFirestore(state.app, FIRESTORE_DATABASE_ID);
    state.firebaseReady = true;

    const publicSiteId = new URLSearchParams(window.location.search).get("site");
    if (publicSiteId) {
      await launchPublicPublishedSite(publicSiteId);
      return;
    }

    if (appCheckDebugToken) {
      try {
        self.FIREBASE_APPCHECK_DEBUG_TOKEN =
          appCheckDebugToken === "true" ? true : appCheckDebugToken;
        const acMod = await import("https://www.gstatic.com/firebasejs/11.10.0/firebase-app-check.js");
        acMod.initializeAppCheck(state.app, {
          provider: new acMod.CustomProvider({
            getToken: async () => ({ token: "", expireTimeMillis: Date.now() }),
          }),
          isTokenAutoRefreshEnabled: true,
        });
      } catch (e) {
        console.warn("App Check Web init warning:", e?.message || e);
      }
    }

    try {
      const aiMod = await import("https://www.gstatic.com/firebasejs/11.10.0/firebase-ai.js");
      state.aiMod = aiMod;
      state.ai = aiMod.getAI(state.app, { backend: new aiMod.GoogleAIBackend() });
    } catch (e) {
      console.warn("Firebase AI Web init skipped:", e?.message || e);
    }

    subscribePublicConfigs();

    onAuthStateChanged(state.auth, async (user) => {
      state.user = user;
      clearUserSubscriptions();
      if (user) {
        await ensureUserProfile(user);
        subscribeUserData(user);
      } else {
        state.userProfile = null;
        state.isAdmin = false;
        state.chats = [];
        state.messages = [];
        state.creations = [];
        state.websiteProjects = [];
        state.userOrders = [];
        state.adminOrders = [];
        state.webState = {
          projectId: null,
          html: "",
          title: "",
          mode: "preview",
          viewport: "mobile",
          loading: false,
          useDb: false,
          messages: [],
          steps: [],
          fullscreenOpen: false,
          zoom: 1,
          publishedSiteId: null,
          publishedUrl: "",
          publishing: false,
          userStartedNew: false,
        };
      }
      renderAll();
    });
  } catch (err) {
    console.error("Firebase init failed:", err);
    showToast(err?.message || "Firebase initialization failed");
  }
}

function clearUserSubscriptions() {
  state.unsubs.forEach((u) => {
    try {
      u();
    } catch {}
  });
  state.unsubs = [];
}

function subscribePublicConfigs() {
  if (!state.db) return;
  onSnapshot(collection(state.db, "paymentConfigs"), (snap) => {
    const map = {};
    snap.docs.forEach((d) => {
      map[d.id] = { id: d.id, ...d.data() };
    });
    state.paymentConfigs = DEFAULT_PAYMENT_METHODS.map((def) => ({
      ...def,
      ...(map[def.id] || {}),
    })).sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
    if (state.section === "UPGRADE" || state.section === "ADMIN") renderAll();
  });

  onSnapshot(doc(state.db, "appConfig", "billing"), (snap) => {
    if (snap.exists()) {
      state.billingSettings = { ...state.billingSettings, ...snap.data() };
      if (state.section === "UPGRADE" || state.section === "ADMIN") renderAll();
    }
  });
}

async function ensureUserProfile(user) {
  const ref = doc(state.db, "users", user.uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    const payload = {
      userId: user.uid,
      name: user.displayName || user.email?.split("@")[0] || "Creator",
      email: user.email || "",
      plan: "free",
      dailyDate: todayIso(),
      chatUsedToday: 0,
      imageUsedToday: 0,
      videoUsedToday: 0,
      preferredLanguage: state.lang,
      preferredTheme: state.theme,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (user.photoURL) payload.photoUrl = user.photoURL;
    await setDoc(ref, payload);
  }
}

function subscribeUserData(user) {
  const profileUnsub = onSnapshot(doc(state.db, "users", user.uid), (snap) => {
    state.userProfile = snap.exists() ? { id: snap.id, ...snap.data() } : null;
    const email = user.email || state.userProfile?.email || "";
    state.isAdmin = email.toLowerCase() === ADMIN_EMAIL || state.userProfile?.role === "admin";
    const allowRemoteSync = Date.now() > (state.localPrefSyncUntil || 0);
    if (allowRemoteSync && state.userProfile?.preferredLanguage && state.userProfile.preferredLanguage !== state.lang) {
      state.lang = state.userProfile.preferredLanguage;
      localStorage.setItem("pref_lang", state.lang);
    }
    if (allowRemoteSync && state.userProfile?.preferredTheme && state.userProfile.preferredTheme !== state.theme) {
      state.theme = state.userProfile.preferredTheme;
      localStorage.setItem("pref_theme", state.theme);
    }
    applyLocaleAndTheme();
    if (state.isAdmin && !state._adminSubActive) {
      subscribeAdminOrders();
    }
    renderAll();
  });
  state.unsubs.push(profileUnsub);

  const chatsQ = query(collection(state.db, "users", user.uid, "chats"), orderBy("updatedAt", "desc"), limit(50));
  state.unsubs.push(
    onSnapshot(chatsQ, (snap) => {
      state.chats = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      renderSidebar();
    })
  );

  const creationsQ = query(collection(state.db, "users", user.uid, "creations"), orderBy("createdAt", "desc"), limit(50));
  state.unsubs.push(
    onSnapshot(creationsQ, (snap) => {
      state.creations = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (state.section === "LIBRARY") renderScreenBody();
    })
  );

  const webProjectsQ = query(collection(state.db, "users", user.uid, "websiteProjects"), orderBy("updatedAt", "desc"), limit(40));
  state.unsubs.push(
    onSnapshot(webProjectsQ, (snap) => {
      state.websiteProjects = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (
        !state.webState.loading &&
        !state.webState.userStartedNew &&
        !state.webState.projectId &&
        !state.webState.html &&
        state.webState.messages.length === 0 &&
        state.websiteProjects.length > 0
      ) {
        const lastId = localStorage.getItem(`last_web_project_${user.uid}`);
        const target = state.websiteProjects.find((p) => p.id === lastId) || state.websiteProjects[0];
        if (target) loadWebsiteProject(target, { switchSection: false });
      }
      if (state.section === "WEBSITE") renderScreenBody();
    })
  );

  const ordersQ = query(collection(state.db, "paymentOrders"), where("userId", "==", user.uid));
  state.unsubs.push(
    onSnapshot(ordersQ, (snap) => {
      state.userOrders = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (state.section === "UPGRADE") renderScreenBody();
    })
  );
}

let msgUnsub = null;
function selectChatSession(chatId) {
  state.selectedChatId = chatId;
  state.section = "ASK";
  if (msgUnsub) {
    msgUnsub();
    msgUnsub = null;
  }
  state.messages = [];
  if (chatId && state.user && state.db) {
    const q = query(collection(state.db, "users", state.user.uid, "chats", chatId, "messages"), orderBy("createdAt", "asc"));
    msgUnsub = onSnapshot(q, (snap) => {
      state.messages = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (state.optimisticPrompt && state.messages.some((m) => m.role === "user" && m.content === state.optimisticPrompt)) {
        state.optimisticPrompt = null;
      }
      renderScreenBody();
    });
  }
  closeMobileDrawer();
  renderAll();
}

function subscribeAdminOrders() {
  if (!state.db || !state.isAdmin) return;
  state._adminSubActive = true;
  const unsub = onSnapshot(collection(state.db, "paymentOrders"), (snap) => {
    state.adminOrders = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
    if (state.section === "ADMIN") renderScreenBody();
  });
  state.unsubs.push(() => {
    state._adminSubActive = false;
    unsub();
  });
}

async function consumeCredit(kind, amount = 1) {
  const userRef = doc(state.db, "users", state.user.uid);
  const today = todayIso();
  await runTransaction(state.db, async (tx) => {
    const snap = await tx.get(userRef);
    const data = snap.exists() ? snap.data() : {};
    const spec = planSpec(data.plan);
    const isSameDay = data.dailyDate === today;
    const cUsed = isSameDay ? Number(data.chatUsedToday || 0) : 0;
    const iUsed = isSameDay ? Number(data.imageUsedToday || 0) : 0;
    const vUsed = isSameDay ? Number(data.videoUsedToday || 0) : 0;

    let nextC = cUsed;
    let nextI = iUsed;
    let nextV = vUsed;
    if (kind === "chat") {
      if (cUsed + amount > spec.chatLimit) throw new Error(t().dailyLimitReached);
      nextC += amount;
    } else if (kind === "image") {
      if (iUsed + amount > spec.imageLimit) throw new Error(t().dailyLimitReached);
      nextI += amount;
    } else if (kind === "video") {
      if (vUsed + amount > spec.videoLimit) throw new Error(t().dailyLimitReached);
      nextV += amount;
    }
    tx.update(userRef, {
      dailyDate: today,
      chatUsedToday: nextC,
      imageUsedToday: nextI,
      videoUsedToday: nextV,
      updatedAt: serverTimestamp(),
    });
  });
}

function requireSignedIn(action) {
  if (!state.firebaseReady) {
    openFirebaseSetupModal();
    return;
  }
  if (state.user) {
    action();
  } else {
    state.pendingAuthAction = action;
    openSignInModal();
  }
}

async function generateAutoChatTitle(chatId, prompt, reply) {
  if (!state.ai || !state.aiMod || !state.user || !chatId) return;
  try {
    const model = state.aiMod.getGenerativeModel(state.ai, {
      model: "gemini-3.5-flash-lite",
    });
    const res = await model.generateContent(
      `Summarize the topic of this conversation in 2 to 5 concise words matching the user's language (English, Kurdish, or Arabic). Return ONLY the title.\nUser: ${prompt.slice(0, 260)}\nAssistant: ${reply.slice(0, 260)}`
    );
    const title = res?.response?.text?.()?.trim()?.replace(/^["']|["']$/g, "")?.slice(0, 80);
    if (title) {
      await updateDoc(doc(state.db, "users", state.user.uid, "chats", chatId), {
        title,
        updatedAt: serverTimestamp(),
      });
    }
  } catch (e) {
    console.warn("Auto title skipped:", e?.message || e);
  }
}

function buildAskSystemInstruction() {
  const usage = usageForToday();
  const bs = effectiveBillingSettings();
  const userName = state.userProfile?.name || state.user?.displayName || "Guest";
  const userEmail = state.user?.email || state.userProfile?.email || "Not signed in";
  const langLabel = APP_LANGUAGES.find((l) => l.code === state.lang)?.label || state.lang;
  const chatRem = Math.max(0, usage.chatLimit - usage.chatUsed);
  const imgRem = Math.max(0, usage.imageLimit - usage.imageUsed);
  const vidRem = Math.max(0, usage.videoLimit - usage.videoUsed);
  return [
    "You are Rayanexo AI, a helpful multilingual assistant supporting English, Kurdish (Badini & Sorani), and Arabic. Always respond naturally in the user's language in clean Markdown and refer to the platform as Rayanexo.",
    "",
    "CURRENT USER CONTEXT (use this accurately whenever the user asks about their account, name, plan, or credits):",
    `- User Name: ${userName}`,
    `- User Email: ${userEmail}`,
    `- Active App Language: ${langLabel} (${state.lang})`,
    `- Active Subscription Plan: ${usage.plan.toUpperCase()}`,
    `- Remaining Daily Credits Today: Chat Prompts = ${chatRem}/${usage.chatLimit}, Images = ${imgRem}/${usage.imageLimit}, Video Credits = ${vidRem}/${usage.videoLimit}`,
    "",
    "RAYANEXO APP FEATURES & PLANS:",
    "- Sections: Ask Anything (AI Chat with file & image attachments), Images (AI image generation), Videos (720p HD multi-scene AI video rendering & export with 50 free daily credits), Website Studio (step-by-step interactive website builder with live fullscreen zoom preview, optional Firebase Database persistence, and one-click public Safari/browser Publish link), Library, and Plans & Upgrade.",
    `- Daily Credits per Plan: Free ($0: 30 chat, 5 images, 50 video), Starter ($${bs.starterPriceUsd}: 500 chat, 80 images, 1000 video), Pro ($${bs.proPriceUsd}: 1500 chat, 250 images, 3000 video), Ultra ($${bs.ultraPriceUsd}: 4000 chat, 600 images, 7500 video), Business ($${bs.businessPriceUsd}: 10000 chat, 1500 images, 20000 video), and Custom (custom pricing & limits via Telegram support: ${bs.telegramUrl}).`,
  ].join("\n");
}

async function sendChatPrompt(text) {
  const prompt = text.trim();
  if (!prompt || state.isSending) return;
  if (!state.ai || !state.aiMod) {
    showToast(t().aiUnavailableWebNote);
    return;
  }

  // Capture sanitized history BEFORE writing the new user turn to Firestore!
  const priorHistory = buildSanitizedGeminiHistory(state.messages);
  const priorCount = state.messages.length;

  const attachedImg = state.attachedImage;
  const attachedFile = state.attachedFile;
  state.attachedImage = null;
  state.attachedFile = null;
  state.isSending = true;
  state.optimisticPrompt = prompt;
  state.streamingText = "";
  renderScreenBody();

  try {
    await consumeCredit("chat", 1);
    let chatId = state.selectedChatId;
    const isFirstTurn = !chatId;
    if (!chatId) {
      const ref = await addDoc(collection(state.db, "users", state.user.uid, "chats"), {
        userId: state.user.uid,
        title: prompt.slice(0, 48),
        modelName: state.selectedModel,
        lastMessagePreview: prompt.slice(0, 140),
        messageCount: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      chatId = ref.id;
      selectChatSession(chatId);
    }

    const combinedText = attachedFile
      ? `${prompt}\n\n[Attached File: ${attachedFile.name}]\n${attachedFile.text.slice(0, 12000)}`
      : prompt;

    await addDoc(collection(state.db, "users", state.user.uid, "chats", chatId, "messages"), {
      userId: state.user.uid,
      role: "user",
      content: prompt,
      hasAttachment: Boolean(attachedImg || attachedFile),
      modelName: state.selectedModel,
      createdAt: serverTimestamp(),
    });

    const parts = [];
    if (attachedImg) {
      parts.push({ inlineData: { data: attachedImg.base64, mimeType: "image/jpeg" } });
    }
    parts.push({ text: combinedText });

    const sysPrompt = buildAskSystemInstruction();
    const runStream = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        systemInstruction: sysPrompt,
      });
      const chat = model.startChat({ history: priorHistory });
      const stream = await chat.sendMessageStream(parts);
      let reply = "";
      for await (const chunk of stream.stream) {
        reply += chunk.text();
        state.streamingText = reply;
        renderScreenBody();
      }
      if (!reply.trim()) throw new Error("Empty chat stream");
      return reply;
    };
    const runUnary = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        systemInstruction: sysPrompt,
      });
      const chat = model.startChat({ history: priorHistory });
      const res = await chat.sendMessage(parts);
      const reply = res?.response?.text?.() || "";
      if (!reply.trim()) throw new Error("Empty chat response");
      return reply;
    };

    let reply = "";
    try {
      reply = await runStream(state.selectedModel);
    } catch (primaryErr) {
      if (isNonTransientAiError(primaryErr)) throw primaryErr;
      try {
        reply = await runUnary(state.selectedModel);
      } catch (unaryErr) {
        if (isNonTransientAiError(unaryErr)) throw unaryErr;
        try {
          reply = await runStream("gemini-3.5-flash-lite");
        } catch (liteErr) {
          if (isNonTransientAiError(liteErr)) throw liteErr;
          reply = await runUnary("gemini-3.5-flash-lite");
        }
      }
    }

    if (reply.trim()) {
      await addDoc(collection(state.db, "users", state.user.uid, "chats", chatId, "messages"), {
        userId: state.user.uid,
        role: "model",
        content: reply,
        hasAttachment: false,
        modelName: state.selectedModel,
        createdAt: serverTimestamp(),
      });
      await updateDoc(doc(state.db, "users", state.user.uid, "chats", chatId), {
        lastMessagePreview: reply.slice(0, 140),
        messageCount: priorCount + 2,
        updatedAt: serverTimestamp(),
      });
      if (isFirstTurn) {
        generateAutoChatTitle(chatId, prompt, reply);
      }
    }
  } catch (err) {
    handleAiFailure(err, "Failed to send message");
  } finally {
    state.optimisticPrompt = null;
    state.streamingText = null;
    state.isSending = false;
    renderScreenBody();
  }
}

async function compressThumbnailBase64(dataUrl, maxDim = 560, quality = 0.72) {
  try {
    const img = await loadHtmlImage(dataUrl);
    const scale = Math.min(maxDim / (img.width || maxDim), maxDim / (img.height || maxDim), 1);
    const w = Math.max(1, Math.round((img.width || maxDim) * scale));
    const h = Math.max(1, Math.round((img.height || maxDim) * scale));
    const canvas = document.createElement("canvas");
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(img, 0, 0, w, h);
    const jpegUrl = canvas.toDataURL("image/jpeg", quality);
    const commaIdx = jpegUrl.indexOf(",");
    const raw = commaIdx >= 0 ? jpegUrl.slice(commaIdx + 1) : jpegUrl;
    return raw.slice(0, 340000);
  } catch {
    return null;
  }
}

async function generateImageWeb(prompt) {
  const clean = prompt.trim();
  if (!clean || state.imageState.loading) return;
  if (!state.ai || !state.aiMod) {
    showToast(t().aiUnavailableWebNote);
    return;
  }
  state.imageState.loading = true;
  state.imageState.pending = clean;
  renderScreenBody();
  try {
    await consumeCredit("image", 1);
    const model = state.aiMod.getGenerativeModel(state.ai, {
      model: "gemini-nano-banana-2.1",
      generationConfig: {
        responseModalities: ["IMAGE"],
      },
    });
    const fullPrompt = `${clean}, ${state.imageState.style} style, aspect ratio ${state.imageState.ratio}, high detail`;
    const res = await model.generateContent(fullPrompt);
    const parts = res?.response?.candidates?.[0]?.content?.parts || [];
    const imgPart = parts.find((p) => p.inlineData?.data);
    if (!imgPart) throw new Error("No image returned by model");

    const mime = imgPart.inlineData.mimeType || "image/png";
    const dataUrl = `data:${mime};base64,${imgPart.inlineData.data}`;
    state.imageState.items.push({
      id: Date.now().toString(36),
      prompt: clean,
      style: state.imageState.style,
      ratio: state.imageState.ratio,
      dataUrl,
    });

    const thumbB64 = await compressThumbnailBase64(dataUrl);
    const creationPayload = {
      userId: state.user.uid,
      kind: "image",
      title: clean.slice(0, 60),
      prompt: clean,
      style: state.imageState.style,
      aspectRatio: state.imageState.ratio,
      content: `${state.imageState.style} • ${state.imageState.ratio}`,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (thumbB64) creationPayload.thumbnailBase64 = thumbB64;
    await addDoc(collection(state.db, "users", state.user.uid, "creations"), creationPayload);
    showToast(t().savedToLibrary);
  } catch (e) {
    handleAiFailure(e, "Image generation failed");
  } finally {
    state.imageState.pending = null;
    state.imageState.loading = false;
    renderScreenBody();
  }
}

function loadHtmlImage(src) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = reject;
    img.src = src;
  });
}

function drawCoverImage(ctx, img, w, h, zoom, panX, panY, alpha = 1) {
  ctx.save();
  ctx.globalAlpha = alpha;
  const baseScale = Math.max(w / img.width, h / img.height);
  const drawW = img.width * baseScale * zoom;
  const drawH = img.height * baseScale * zoom;
  const x = (w - drawW) * 0.5 + panX * (drawW - w) * 0.4;
  const y = (h - drawH) * 0.5 + panY * (drawH - h) * 0.4;
  ctx.drawImage(img, x, y, drawW, drawH);
  ctx.restore();
}

function drawVideoFrameOnCanvas(ctx, imgs, w, h, progress) {
  if (!imgs.length) return;
  ctx.fillStyle = "#05070d";
  ctx.fillRect(0, 0, w, h);
  const count = imgs.length;
  const exact = Math.min(count - 0.0001, Math.max(0, progress) * count);
  const idx = Math.floor(exact);
  const local = exact - idx;
  const nextIdx = (idx + 1) % count;

  const dirX = idx % 2 === 0 ? 1 : -1;
  const zoomA = 1.06 + local * 0.14;
  const panXA = dirX * (local - 0.5);
  const panYA = (idx % 3 === 0 ? 0.35 : -0.35) * (local - 0.5);
  drawCoverImage(ctx, imgs[idx], w, h, zoomA, panXA, panYA, 1);

  if (count > 1 && local > 0.78) {
    const fade = (local - 0.78) / 0.22;
    drawCoverImage(ctx, imgs[nextIdx], w, h, 1.06, -dirX * 0.5, 0, fade);
  }

  const vig = ctx.createRadialGradient(w * 0.5, h * 0.5, w * 0.25, w * 0.5, h * 0.5, Math.max(w, h) * 0.75);
  vig.addColorStop(0, "rgba(0,0,0,0)");
  vig.addColorStop(1, "rgba(0,0,0,0.34)");
  ctx.fillStyle = vig;
  ctx.fillRect(0, 0, w, h);
}

function mp4U32(n) {
  return [(n >>> 24) & 255, (n >>> 16) & 255, (n >>> 8) & 255, n & 255];
}
function mp4U16(n) {
  return [(n >>> 8) & 255, n & 255];
}
function mp4Str(s) {
  return Array.from(s, (c) => c.charCodeAt(0) & 255);
}
function mp4Concat(parts) {
  let total = 0;
  for (const p of parts) total += p.length;
  const out = new Uint8Array(total);
  let off = 0;
  for (const p of parts) {
    out.set(p, off);
    off += p.length;
  }
  return out;
}
function mp4Box(type, ...chunks) {
  const norm = chunks.map((c) => (c instanceof Uint8Array ? c : new Uint8Array(c)));
  let size = 8;
  for (const c of norm) size += c.length;
  return mp4Concat([new Uint8Array(mp4U32(size)), new Uint8Array(mp4Str(type)), ...norm]);
}
function mp4FullBox(type, version, flags, ...chunks) {
  return mp4Box(type, [version & 255, (flags >>> 16) & 255, (flags >>> 8) & 255, flags & 255], ...chunks);
}

function splitAnnexBNalus(buf) {
  const nalus = [];
  let i = 0;
  const n = buf.length;
  const findStart = (from) => {
    for (let j = from; j <= n - 3; j++) {
      if (buf[j] === 0 && buf[j + 1] === 0) {
        if (buf[j + 2] === 1) return { idx: j, len: 3 };
        if (j <= n - 4 && buf[j + 2] === 0 && buf[j + 3] === 1) return { idx: j, len: 4 };
      }
    }
    return null;
  };
  let cur = findStart(0);
  while (cur) {
    const start = cur.idx + cur.len;
    const next = findStart(start);
    const end = next ? next.idx : n;
    if (end > start) nalus.push(buf.subarray(start, end));
    cur = next;
    i = end;
  }
  if (nalus.length === 0 && i === 0) return [buf];
  return nalus;
}

function buildAvcCFromSpsPps(sps, pps) {
  return new Uint8Array([
    1,
    sps[1] || 0x42,
    sps[2] || 0x00,
    sps[3] || 0x1f,
    0xff,
    0xe1,
    ...mp4U16(sps.length),
    ...sps,
    1,
    ...mp4U16(pps.length),
    ...pps,
  ]);
}

function buildMp4FromH264Samples(rawSamples, initialAvcC, width, height, fps) {
  if (!rawSamples.length) return null;
  let avcCBytes = initialAvcC ? new Uint8Array(initialAvcC) : null;
  let spsNalu = null;
  let ppsNalu = null;

  const samples = rawSamples.map((s) => {
    const d = s.data;
    const isAnnexB =
      d.length >= 4 &&
      d[0] === 0 &&
      d[1] === 0 &&
      (d[2] === 1 || (d[2] === 0 && d[3] === 1));
    if (!isAnnexB) return s;

    const nalus = splitAnnexBNalus(d);
    const avccParts = [];
    for (const nalu of nalus) {
      const naluType = nalu[0] & 0x1f;
      if (naluType === 7) {
        if (!spsNalu) spsNalu = new Uint8Array(nalu);
        continue;
      }
      if (naluType === 8) {
        if (!ppsNalu) ppsNalu = new Uint8Array(nalu);
        continue;
      }
      avccParts.push(new Uint8Array(mp4U32(nalu.length)), nalu);
    }
    return { data: avccParts.length ? mp4Concat(avccParts) : d, isKey: s.isKey };
  });

  if (!avcCBytes && spsNalu && ppsNalu) {
    avcCBytes = buildAvcCFromSpsPps(spsNalu, ppsNalu);
  }
  if (!avcCBytes || avcCBytes.length < 7) return null;

  const timescale = 90000;
  const sampleDelta = Math.round(timescale / fps);
  const totalDuration = samples.length * sampleDelta;
  const keyIndices = [];
  for (let i = 0; i < samples.length; i++) {
    if (samples[i].isKey) keyIndices.push(i + 1);
  }
  if (keyIndices.length === 0) keyIndices.push(1);

  const ftyp = mp4Box(
    "ftyp",
    mp4Str("isom"),
    mp4U32(0x200),
    mp4Str("isom"),
    mp4Str("iso2"),
    mp4Str("avc1"),
    mp4Str("mp41")
  );

  const identityMatrix = [
    ...mp4U32(0x00010000),
    ...mp4U32(0),
    ...mp4U32(0),
    ...mp4U32(0),
    ...mp4U32(0x00010000),
    ...mp4U32(0),
    ...mp4U32(0),
    ...mp4U32(0),
    ...mp4U32(0x40000000),
  ];

  const makeMoov = (chunkOffset) => {
    const mvhd = mp4FullBox(
      "mvhd",
      0,
      0,
      mp4U32(0),
      mp4U32(0),
      mp4U32(timescale),
      mp4U32(totalDuration),
      mp4U32(0x00010000),
      mp4U16(0x0100),
      new Uint8Array(10),
      identityMatrix,
      new Uint8Array(24),
      mp4U32(2)
    );
    const tkhd = mp4FullBox(
      "tkhd",
      0,
      3,
      mp4U32(0),
      mp4U32(0),
      mp4U32(1),
      mp4U32(0),
      mp4U32(totalDuration),
      new Uint8Array(8),
      mp4U16(0),
      mp4U16(0),
      mp4U16(0),
      mp4U16(0),
      identityMatrix,
      mp4U32(width << 16),
      mp4U32(height << 16)
    );
    const mdhd = mp4FullBox(
      "mdhd",
      0,
      0,
      mp4U32(0),
      mp4U32(0),
      mp4U32(timescale),
      mp4U32(totalDuration),
      mp4U16(0x55c4),
      mp4U16(0)
    );
    const hdlr = mp4FullBox(
      "hdlr",
      0,
      0,
      mp4U32(0),
      mp4Str("vide"),
      new Uint8Array(12),
      mp4Str("VideoHandler\0")
    );
    const vmhd = mp4FullBox("vmhd", 0, 1, new Uint8Array(8));
    const dinf = mp4Box("dinf", mp4FullBox("dref", 0, 0, mp4U32(1), mp4FullBox("url ", 0, 1)));
    const avc1 = mp4Box(
      "avc1",
      new Uint8Array(6),
      mp4U16(1),
      new Uint8Array(16),
      mp4U16(width),
      mp4U16(height),
      mp4U32(0x00480000),
      mp4U32(0x00480000),
      mp4U32(0),
      mp4U16(1),
      new Uint8Array(32),
      mp4U16(0x0018),
      mp4U16(0xffff),
      mp4Box("avcC", avcCBytes)
    );
    const stsd = mp4FullBox("stsd", 0, 0, mp4U32(1), avc1);
    const stts = mp4FullBox("stts", 0, 0, mp4U32(1), mp4U32(samples.length), mp4U32(sampleDelta));
    const stss = mp4FullBox(
      "stss",
      0,
      0,
      mp4U32(keyIndices.length),
      ...keyIndices.map((k) => new Uint8Array(mp4U32(k)))
    );
    const stsc = mp4FullBox("stsc", 0, 0, mp4U32(1), mp4U32(1), mp4U32(samples.length), mp4U32(1));
    const stsz = mp4FullBox(
      "stsz",
      0,
      0,
      mp4U32(0),
      mp4U32(samples.length),
      ...samples.map((s) => new Uint8Array(mp4U32(s.data.length)))
    );
    const stco = mp4FullBox("stco", 0, 0, mp4U32(1), mp4U32(chunkOffset));
    const stbl = mp4Box("stbl", stsd, stts, stss, stsc, stsz, stco);
    const minf = mp4Box("minf", vmhd, dinf, stbl);
    const mdia = mp4Box("mdia", mdhd, hdlr, minf);
    const trak = mp4Box("trak", tkhd, mdia);
    return mp4Box("moov", mvhd, trak);
  };

  const dummyMoov = makeMoov(0);
  const mdatOffset = ftyp.length + dummyMoov.length + 8;
  const moov = makeMoov(mdatOffset);
  const mdatPayload = mp4Concat(samples.map((s) => s.data));
  const mdat = mp4Box("mdat", mdatPayload);
  const fullBytes = mp4Concat([ftyp, moov, mdat]);
  return new Blob([fullBytes], { type: "video/mp4" });
}

async function synthesizeMp4WithWebCodecs(imgs, width, height, totalSec) {
  if (typeof VideoEncoder === "undefined" || typeof VideoFrame === "undefined") return null;
  const fps = 15;
  const codecCandidates = ["avc1.42001f", "avc1.42E01E", "avc1.4d001f"];
  let chosenCfg = null;
  for (const codec of codecCandidates) {
    const cfg = {
      codec,
      width,
      height,
      bitrate: 2_400_000,
      framerate: fps,
      avc: { format: "avc" },
    };
    try {
      const sup = await VideoEncoder.isConfigSupported(cfg);
      if (sup?.supported) {
        chosenCfg = sup.config || cfg;
        break;
      }
    } catch {}
    try {
      const plainCfg = { codec, width, height, bitrate: 2_400_000, framerate: fps };
      const sup2 = await VideoEncoder.isConfigSupported(plainCfg);
      if (sup2?.supported) {
        chosenCfg = sup2.config || plainCfg;
        break;
      }
    } catch {}
  }
  if (!chosenCfg) return null;

  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext("2d");

  const samples = [];
  let avcCBytes = null;
  let encodeError = null;
  const encoder = new VideoEncoder({
    output: (chunk, meta) => {
      if (meta?.decoderConfig?.description && !avcCBytes) {
        const desc = meta.decoderConfig.description;
        avcCBytes = desc instanceof Uint8Array ? new Uint8Array(desc) : new Uint8Array(desc);
      }
      const bytes = new Uint8Array(chunk.byteLength);
      chunk.copyTo(bytes);
      samples.push({ data: bytes, isKey: chunk.type === "key" });
    },
    error: (err) => {
      encodeError = err;
    },
  });

  try {
    encoder.configure(chosenCfg);
    const totalFrames = Math.max(30, totalSec * fps);
    const frameDurUs = Math.round(1_000_000 / fps);
    for (let i = 0; i < totalFrames; i++) {
      if (encodeError) throw encodeError;
      drawVideoFrameOnCanvas(ctx, imgs, width, height, i / totalFrames);
      const vf = new VideoFrame(canvas, { timestamp: i * frameDurUs, duration: frameDurUs });
      encoder.encode(vf, { keyFrame: i % (fps * 2) === 0 });
      vf.close();
      if (encoder.encodeQueueSize > 8 || i % 10 === 9) {
        await new Promise((r) => setTimeout(r, 8));
      }
    }
    await encoder.flush();
    encoder.close();
    if (encodeError || !samples.length) return null;
    const blob = buildMp4FromH264Samples(samples, avcCBytes, width, height, fps);
    if (!blob || blob.size < 1024) return null;
    return {
      blob,
      url: URL.createObjectURL(blob),
      ext: "mp4",
      mime: "video/mp4",
    };
  } catch {
    try {
      encoder.close();
    } catch {}
    return null;
  }
}

async function synthesizeVideoBlob(frameUrls, durationStr, ratio) {
  if (!frameUrls.length) return null;
  const width = ratio === "9:16" ? 720 : ratio === "1:1" ? 720 : 1280;
  const height = ratio === "9:16" ? 1280 : ratio === "1:1" ? 720 : 720;
  const totalSec = Math.min(Math.max(parseInt(durationStr, 10) || 10, 4), 15);
  const imgs = await Promise.all(frameUrls.map(loadHtmlImage));

  const mp4Res = await synthesizeMp4WithWebCodecs(imgs, width, height, totalSec);
  if (mp4Res) return mp4Res;

  if (typeof MediaRecorder === "undefined") return null;
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const stream = canvas.captureStream?.(24);
  if (!stream) return null;

  const mimeCandidates = [
    "video/mp4;codecs=avc1.42E01E",
    "video/mp4",
    "video/webm;codecs=vp9",
    "video/webm;codecs=vp8",
    "video/webm",
  ];
  const mimeType = mimeCandidates.find((m) => {
    try {
      return MediaRecorder.isTypeSupported(m);
    } catch {
      return false;
    }
  });
  if (!mimeType) return null;

  const ctx = canvas.getContext("2d");
  const totalMs = totalSec * 1000;

  return new Promise((resolve) => {
    try {
      const chunks = [];
      const rec = new MediaRecorder(stream, {
        mimeType,
        videoBitsPerSecond: 2_600_000,
      });
      rec.ondataavailable = (ev) => {
        if (ev.data && ev.data.size > 0) chunks.push(ev.data);
      };
      rec.onstop = () => {
        if (!chunks.length) {
          resolve(null);
          return;
        }
        const cleanMime = mimeType.split(";")[0];
        const blob = new Blob(chunks, { type: cleanMime });
        if (blob.size < 1024) {
          resolve(null);
          return;
        }
        resolve({
          blob,
          url: URL.createObjectURL(blob),
          ext: mimeType.includes("mp4") ? "mp4" : "webm",
          mime: cleanMime,
        });
      };
      rec.onerror = () => resolve(null);

      drawVideoFrameOnCanvas(ctx, imgs, canvas.width, canvas.height, 0);
      rec.start(250);
      const startTs = performance.now();
      const step = () => {
        const elapsed = performance.now() - startTs;
        const p = Math.min(1, elapsed / totalMs);
        drawVideoFrameOnCanvas(ctx, imgs, canvas.width, canvas.height, p);
        if (elapsed < totalMs) {
          requestAnimationFrame(step);
        } else {
          setTimeout(() => {
            try {
              rec.stop();
            } catch {
              resolve(null);
            }
          }, 120);
        }
      };
      requestAnimationFrame(step);
    } catch {
      resolve(null);
    }
  });
}

async function saveVideoItemToDevice(item, forceShareSheet = false) {
  const filename = `rayanexo-video-${item.id}.${item.videoExt || "mp4"}`;
  const isAppleTouch =
    /iPad|iPhone|iPod/i.test(navigator.userAgent || "") ||
    (navigator.maxTouchPoints > 1 && /Mac/i.test(navigator.platform || ""));

  if ((forceShareSheet || isAppleTouch) && item.videoBlob && navigator.share && navigator.canShare) {
    try {
      const file = new File([item.videoBlob], filename, { type: item.videoMime || "video/mp4" });
      if (navigator.canShare({ files: [file] })) {
        await navigator.share({ files: [file], title: item.plan?.title || "Rayanexo Video" });
        return;
      }
    } catch (err) {
      if (err?.name === "AbortError") return;
    }
  }

  if (item.videoBlobUrl) {
    const a = document.createElement("a");
    a.href = item.videoBlobUrl;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    return;
  }

  if (item.keyframeUrl) {
    const a = document.createElement("a");
    a.href = item.keyframeUrl;
    a.download = `rayanexo-frame-${item.id}.png`;
    document.body.appendChild(a);
    a.click();
    a.remove();
  }
}

async function generateVideoWeb(prompt) {
  const clean = prompt.trim();
  if (!clean || state.videoState.loading) return;
  if (!state.ai || !state.aiMod) {
    showToast(t().aiUnavailableWebNote);
    return;
  }
  state.videoState.loading = true;
  state.videoState.pending = clean;
  state.videoState.stageText = t().videoStagePlan;
  renderScreenBody();
  try {
    const cost = videoCostFor(state.videoState.duration);
    await consumeCredit("video", cost);

    const runPlan = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        generationConfig: { responseMimeType: "application/json", maxOutputTokens: 2048 },
      });
      const res = await model.generateContent(
        `Create a JSON visual sequence plan for a ${state.videoState.duration} ${state.videoState.ratio} ${state.videoState.style} scene about: ${clean}. Return 3 concise sequential still-frame descriptions (in English, vivid photography/cinema imagery, avoid words like "video" or "MP4"). JSON shape: {"title":"...","veoPrompt":"...","visualMood":"...","scenes":[{"timeRange":"0s-3s","visualDescription":"...","cameraMovement":"...","audioCue":"..."}]}`
      );
      return JSON.parse(res.response.text());
    };

    let plan;
    try {
      plan = await runPlan("gemini-4-hydrogen");
    } catch (primaryErr) {
      if (isNonTransientAiError(primaryErr)) throw primaryErr;
      try {
        plan = await runPlan("gemini-3.5-flash-lite");
      } catch {
        plan = {
          title: clean.slice(0, 60),
          veoPrompt: clean,
          visualMood: state.videoState.style,
          scenes: [],
        };
      }
    }

    state.videoState.stageText = t().videoStageFrames;
    renderScreenBody();

    const scenes = Array.isArray(plan.scenes) ? plan.scenes.slice(0, 3) : [];
    const scenePrompts = scenes.length
      ? scenes.map(
          (sc, idx) =>
            `${sc.visualDescription || plan.veoPrompt || clean}, ${sc.cameraMovement || "wide cinema angle"}, ${state.videoState.style} style, aspect ratio ${state.videoState.ratio}, crisp 720p photograph, shot ${idx + 1}`
        )
      : [
          `${clean}, opening wide establishing shot, ${state.videoState.style} style, aspect ratio ${state.videoState.ratio}, high detail`,
          `${clean}, dramatic close-up lighting shot, ${state.videoState.style} style, aspect ratio ${state.videoState.ratio}, high detail`,
          `${clean}, golden hour atmospheric finale shot, ${state.videoState.style} style, aspect ratio ${state.videoState.ratio}, high detail`,
        ];

    const imgModels = ["gemini-nano-banana-2.1", "gemini-3.1-flash-lite-image"];
    const generateSingleFrame = async (shotPrompt) => {
      let lastErr = null;
      for (const mName of imgModels) {
        try {
          const imgModel = state.aiMod.getGenerativeModel(state.ai, {
            model: mName,
            generationConfig: { responseModalities: ["IMAGE"] },
          });
          const kRes = await imgModel.generateContent(shotPrompt);
          const kPart = (kRes?.response?.candidates?.[0]?.content?.parts || []).find((pt) => pt.inlineData?.data);
          if (kPart) {
            return `data:${kPart.inlineData.mimeType || "image/png"};base64,${kPart.inlineData.data}`;
          }
        } catch (err) {
          lastErr = err;
          if (isNonTransientAiError(err)) throw err;
        }
      }
      if (lastErr) throw lastErr;
      return null;
    };

    const frameUrls = [];
    let lastFrameErr = null;
    for (const sp of scenePrompts) {
      try {
        const url = await generateSingleFrame(sp);
        if (url) frameUrls.push(url);
      } catch (err) {
        lastFrameErr = err;
        if (isNonTransientAiError(err)) throw err;
      }
    }
    if (frameUrls.length === 0) {
      throw lastFrameErr || new Error("Could not generate video frames. Please try again.");
    }

    state.videoState.stageText = t().videoStageRender;
    renderScreenBody();

    let synthesized = null;
    try {
      synthesized = await synthesizeVideoBlob(frameUrls, state.videoState.duration, state.videoState.ratio);
    } catch {}

    state.videoState.items.push({
      id: Date.now().toString(36),
      prompt: clean,
      duration: state.videoState.duration,
      ratio: state.videoState.ratio,
      style: state.videoState.style,
      plan,
      frameUrls,
      keyframeUrl: frameUrls[0] || null,
      videoBlob: synthesized?.blob || null,
      videoBlobUrl: synthesized?.url || null,
      videoExt: synthesized?.ext || "mp4",
      videoMime: synthesized?.mime || "video/mp4",
    });

    const thumbB64 = await compressThumbnailBase64(frameUrls[0]);
    const creationPayload = {
      userId: state.user.uid,
      kind: "video",
      title: (plan.title || clean).slice(0, 80),
      prompt: clean,
      duration: state.videoState.duration,
      aspectRatio: state.videoState.ratio,
      style: state.videoState.style,
      content: `${state.videoState.duration} • ${state.videoState.ratio} • ${state.videoState.style}`,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (thumbB64) creationPayload.thumbnailBase64 = thumbB64;
    await addDoc(collection(state.db, "users", state.user.uid, "creations"), creationPayload);
    showToast(t().savedToLibrary);
  } catch (e) {
    handleAiFailure(e, "Video generation failed");
  } finally {
    state.videoState.pending = null;
    state.videoState.stageText = "";
    state.videoState.loading = false;
    renderScreenBody();
  }
}

function stepLabelForKey(key) {
  const s = t();
  if (key === "understand") return s.stepUnderstand;
  if (key === "design") return s.stepDesign;
  if (key === "build") return s.stepBuild;
  if (key === "db") return s.stepDb;
  return s.stepReady;
}

function createBuildSteps(useDb) {
  const list = [
    { key: "understand", status: "active" },
    { key: "design", status: "pending" },
    { key: "build", status: "pending" },
  ];
  if (useDb) list.push({ key: "db", status: "pending" });
  list.push({ key: "ready", status: "pending" });
  return list;
}

function advanceStepsByLength(steps, charCount) {
  const hasDb = steps.some((x) => x.key === "db");
  const activeIdx =
    charCount < 250 ? 0 : charCount < 1400 ? 1 : charCount < 4200 ? 2 : hasDb ? 3 : 2;
  steps.forEach((st, idx) => {
    st.status = idx < activeIdx ? "done" : idx === activeIdx ? "active" : "pending";
  });
}

function cleanGeneratedHtml(raw) {
  let s = String(raw || "");
  s = s.replace(/```html?/gi, "").replace(/```/g, "").trim();
  const docStart = s.search(/<!doctype\s+html|<html\b|<head\b|<body\b/i);
  if (docStart > 0) {
    s = s.slice(docStart);
  }
  const htmlEnd = s.toLowerCase().lastIndexOf("</html>");
  if (htmlEnd !== -1) {
    s = s.slice(0, htmlEnd + 7);
  }
  // Auto-close truncated <style> or <script> tags so rendering never swallows the body
  const openStyles = (s.match(/<style\b/gi) || []).length;
  const closeStyles = (s.match(/<\/style>/gi) || []).length;
  if (openStyles > closeStyles) s += "\n</style>";
  const openScripts = (s.match(/<script\b/gi) || []).length;
  const closeScripts = (s.match(/<\/script>/gi) || []).length;
  if (openScripts > closeScripts) s += "\n</script>";
  if (!/<body\b/i.test(s) && /<\/head>/i.test(s)) {
    s = s.replace(/<\/head>/i, "</head><body>");
  }
  if (/<body\b/i.test(s) && !/<\/body>/i.test(s)) s += "\n</body>";
  if (/<html\b/i.test(s) && !/<\/html>/i.test(s)) s += "\n</html>";
  return s.trim();
}

function hasRenderableHtmlBody(html) {
  const txt = String(html || "");
  if (!txt || txt.length < 60) return false;
  if (!/<[a-z][\s\S]*>/i.test(txt)) return false;
  const bodyMatch = txt.match(/<body[^>]*>([\s\S]*?)<\/body>/i);
  const inner = (bodyMatch ? bodyMatch[1] : txt)
    .replace(/<script[\s\S]*?<\/script>/gi, "")
    .replace(/<style[\s\S]*?<\/style>/gi, "")
    .replace(/<[^>]+>/g, " ")
    .trim();
  const tagCount = (bodyMatch ? bodyMatch[1] : txt).match(/<(div|section|header|main|h1|h2|p|nav|button|a|ul|li|canvas|svg|form)/gi)?.length || 0;
  return inner.length > 0 || tagCount >= 2;
}

function serializeStudioMessages(messages) {
  const compact = (messages || []).slice(-36).map((m) => ({
    role: m.role === "model" ? "model" : "user",
    content: m.content ? String(m.content).slice(0, 2000) : "",
    usesDatabase: Boolean(m.usesDatabase || m.useDb),
    isEdit: Boolean(m.isEdit),
    siteTitle: m.siteTitle ? String(m.siteTitle).slice(0, 100) : "",
    rawPrompt: m.rawPrompt ? String(m.rawPrompt).slice(0, 1200) : "",
    hasSite: Boolean(m.hasSite),
    ts: Number(m.ts || Date.now()),
  }));
  let json = JSON.stringify(compact);
  while (json.length > 98000 && compact.length > 2) {
    compact.shift();
    json = JSON.stringify(compact);
  }
  return json.slice(0, 100000);
}

async function persistActiveWebsiteProject() {
  if (!state.user || !state.db || !state.webState.html) return null;
  const ws = state.webState;
  const title = (ws.title || "Rayanexo Site").trim().slice(0, 140) || "Rayanexo Site";
  const lastUserMsg = [...ws.messages].reverse().find((m) => m.role === "user");
  const promptText = (lastUserMsg?.content || title).trim().slice(0, 4000);
  const htmlSafe = String(ws.html).slice(0, 350000);
  const messagesJson = serializeStudioMessages(ws.messages);
  const usesDatabase = Boolean(ws.useDb);

  const payload = {
    userId: state.user.uid,
    title,
    prompt: promptText,
    html: htmlSafe,
    messagesJson,
    usesDatabase,
    updatedAt: serverTimestamp(),
  };
  if (ws.publishedSiteId) payload.publishedSiteId = String(ws.publishedSiteId).slice(0, 128);
  if (ws.publishedUrl) payload.publishedUrl = String(ws.publishedUrl).slice(0, 400);

  if (ws.projectId) {
    const ref = doc(state.db, "users", state.user.uid, "websiteProjects", ws.projectId);
    try {
      const updatePayload = {
        title,
        prompt: promptText,
        html: htmlSafe,
        messagesJson,
        usesDatabase,
        updatedAt: serverTimestamp(),
      };
      if (ws.publishedSiteId) updatePayload.publishedSiteId = String(ws.publishedSiteId).slice(0, 128);
      if (ws.publishedUrl) updatePayload.publishedUrl = String(ws.publishedUrl).slice(0, 400);
      await updateDoc(ref, updatePayload);
      localStorage.setItem(`last_web_project_${state.user.uid}`, ws.projectId);
      return ws.projectId;
    } catch {
      await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
      localStorage.setItem(`last_web_project_${state.user.uid}`, ws.projectId);
      return ws.projectId;
    }
  } else {
    const ref = doc(collection(state.db, "users", state.user.uid, "websiteProjects"));
    await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
    ws.projectId = ref.id;
    localStorage.setItem(`last_web_project_${state.user.uid}`, ref.id);
    return ref.id;
  }
}

function loadWebsiteProject(project, opts = { switchSection: true }) {
  if (!project) return;
  let parsedMsgs = [];
  try {
    const arr = JSON.parse(project.messagesJson || "[]");
    if (Array.isArray(arr)) parsedMsgs = arr;
  } catch {}
  if (parsedMsgs.length === 0) {
    parsedMsgs = [
      { role: "user", content: project.prompt || project.title || "Website", usesDatabase: Boolean(project.usesDatabase), ts: Date.now() },
      { role: "model", isEdit: false, siteTitle: project.title || "Website", rawPrompt: "", hasSite: true, useDb: Boolean(project.usesDatabase), ts: Date.now() },
    ];
  }
  const pubId = project.publishedSiteId || null;
  const pubUrl = project.publishedUrl || (pubId ? buildPublicSiteUrl(pubId) : "");
  state.webState = {
    projectId: project.id,
    html: project.html || "",
    title: project.title || "Website",
    mode: "preview",
    viewport: "mobile",
    loading: false,
    useDb: Boolean(project.usesDatabase),
    messages: parsedMsgs,
    steps: [],
    fullscreenOpen: false,
    zoom: 1,
    publishedSiteId: pubId,
    publishedUrl: pubUrl,
    publishing: false,
    userStartedNew: false,
  };
  if (state.user) {
    localStorage.setItem(`last_web_project_${state.user.uid}`, project.id);
  }
  if (opts.switchSection) {
    state.section = "WEBSITE";
    renderAll();
  }
}

async function generateWebsite(prompt, isEdit) {
  const clean = prompt.trim();
  if (!clean || state.webState.loading) return;
  if (!state.ai || !state.aiMod) {
    showToast(t().aiUnavailableWebNote);
    return;
  }

  const useDb = Boolean(state.webState.useDb);
  state.webState.userStartedNew = false;
  state.webState.loading = true;
  state.webState.messages.push({ role: "user", content: clean, usesDatabase: useDb, ts: Date.now() });
  state.webState.steps = createBuildSteps(useDb);
  if (!state.webState.title) state.webState.title = clean.slice(0, 50);
  renderScreenBody();

  try {
    await consumeCredit("chat", 1);
    const dbInstruction = useDb
      ? "\n- FIREBASE DATABASE SUPPORT IS ENABLED: Persist user data using the pre-injected async `window.RayanexoDB` API (`await window.RayanexoDB.getAll(collection)`, `await window.RayanexoDB.add(collection, obj)`, `await window.RayanexoDB.update(collection, id, obj)`, `await window.RayanexoDB.remove(collection, id)`). Always guard with `if (window.RayanexoDB)` and show live saved items cleanly in the UI."
      : "";

    const historyContext = state.webState.messages
      .slice(-6, -1)
      .map((m) => `${m.role === "user" ? "User request" : "Changes made"}: ${m.rawPrompt || m.siteTitle || m.content || ""}`)
      .join("\n");

    const fullPrompt =
      isEdit && state.webState.html
        ? `Previous studio conversation:\n${historyContext}\n\nModify the existing HTML5 website according to this new request: ${clean}\n\nCurrent HTML:\n${state.webState.html}`
        : `Create a polished, responsive single-file HTML5 website/web-app with complete visible HTML UI (sections, cards, buttons, typography) and all CSS/JS inline for: ${clean}`;

    const sysInstruction =
      "You are Rayanexo Website Studio. Output ONLY a valid, complete, self-contained single-file HTML5 document (<!DOCTYPE html>...</html>) without any markdown fences or explanation.\n" +
      "- CRITICAL: Write ALL CSS inside <style>...</style> and ALL JavaScript inside <script>...</script>. NEVER use external script/framework CDNs (no cdn.tailwindcss.com, no unpkg, no React/Babel CDN) and NEVER leave an empty root container or opacity:0 body — all UI sections and text must render visibly in pure HTML+CSS immediately.\n" +
      "- Design must look modern, world-class, mobile-first, and responsive across phone & desktop viewports with high text-to-background contrast.\n" +
      "- Ensure zero horizontal overflow (`html, body { max-width: 100%; overflow-x: hidden; box-sizing: border-box; }`).\n" +
      "- Support RTL cleanly if prompt is Kurdish or Arabic." +
      dbInstruction;

    const streamSite = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        systemInstruction: sysInstruction,
        generationConfig: { maxOutputTokens: 16384 },
      });
      const res = await model.generateContentStream(fullPrompt);
      let raw = "";
      for await (const ch of res.stream) {
        raw += ch.text();
        state.webState.html = cleanGeneratedHtml(raw);
        advanceStepsByLength(state.webState.steps, state.webState.html.length);
        renderScreenBody();
      }
      const cleaned = cleanGeneratedHtml(raw);
      if (!hasRenderableHtmlBody(cleaned)) throw new Error("Empty or incomplete website HTML");
      state.webState.html = cleaned;
    };

    const unarySite = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        systemInstruction: sysInstruction,
        generationConfig: { maxOutputTokens: 16384 },
      });
      const res = await model.generateContent(fullPrompt);
      const html = cleanGeneratedHtml(res?.response?.text?.() || "");
      if (!hasRenderableHtmlBody(html)) throw new Error("Empty or incomplete website HTML");
      state.webState.html = html;
    };

    try {
      await streamSite("gemini-4-hydrogen");
    } catch (primaryErr) {
      if (isNonTransientAiError(primaryErr)) throw primaryErr;
      try {
        await unarySite("gemini-4-hydrogen");
      } catch (unaryErr) {
        if (isNonTransientAiError(unaryErr)) throw unaryErr;
        try {
          await streamSite("gemini-3.5-flash-lite");
        } catch (liteErr) {
          if (isNonTransientAiError(liteErr)) throw liteErr;
          await unarySite("gemini-3.5-flash-lite");
        }
      }
    }

    state.webState.steps.forEach((st) => (st.status = "done"));
    const titleMatch = state.webState.html.match(/<title[^>]*>([^<]+)<\/title>/i);
    if (titleMatch?.[1]?.trim()) {
      state.webState.title = titleMatch[1].trim().slice(0, 60);
    }
    state.webState.messages.push({
      role: "model",
      isEdit: Boolean(isEdit),
      siteTitle: state.webState.title || "Website",
      rawPrompt: clean,
      hasSite: true,
      useDb,
      ts: Date.now(),
    });
    state.webState.mode = "preview";
    await persistActiveWebsiteProject().catch((err) => console.warn("Auto-save website skipped:", err));
  } catch (e) {
    state.webState.steps = [];
    handleAiFailure(e, "Website build failed");
  } finally {
    state.webState.loading = false;
    renderScreenBody();
  }
}

function openMobileDrawer() {
  document.getElementById("sidebar")?.classList.add("open");
  document.getElementById("drawerBackdrop")?.classList.add("open");
}

function closeMobileDrawer() {
  document.getElementById("sidebar")?.classList.remove("open");
  document.getElementById("drawerBackdrop")?.classList.remove("open");
}

function renderSidebar() {
  const s = t();
  const navEl = document.getElementById("drawerNav");
  if (!navEl) return;

  const navItems = [
    { id: "NEW_CHAT", icon: ICONS.sparkle, label: s.newChat, active: state.section === "ASK" && !state.selectedChatId },
    { id: "LIBRARY", icon: ICONS.library, label: s.tabLibrary, active: state.section === "LIBRARY" },
    { id: "IMAGES", icon: ICONS.image, label: s.tabImage, active: state.section === "IMAGES" },
    { id: "VIDEOS", icon: ICONS.video, label: s.tabVideo, active: state.section === "VIDEOS" },
    { id: "WEBSITE", icon: ICONS.globe, label: s.tabWeb, active: state.section === "WEBSITE" },
    { id: "UPGRADE", icon: ICONS.crown, label: s.upgradePageTitle, active: state.section === "UPGRADE" },
  ];
  if (state.isAdmin) {
    navItems.push({ id: "ADMIN", icon: ICONS.shield, label: s.adminPanelTitle, active: state.section === "ADMIN" });
  }

  navEl.innerHTML = navItems
    .map(
      (item) => `<button class="nav-row ${item.active ? "active" : ""}" data-nav="${item.id}">${item.icon}<span>${escapeHtml(item.label)}</span></button>`
    )
    .join("");

  navEl.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.onclick = () => {
      const target = btn.getAttribute("data-nav");
      if (target === "NEW_CHAT") {
        selectChatSession(null);
      } else {
        state.section = target;
        closeMobileDrawer();
        renderAll();
      }
    };
  });

  document.getElementById("allChatsLabel").textContent = s.allChatsLabel;
  document.getElementById("drawerSearchInput").placeholder = s.searchChatsHint;
  document.getElementById("drawerUpgradeBtn").textContent = s.upgradeBadge;

  const listEl = document.getElementById("chatHistoryList");
  const q = state.searchQuery.trim().toLowerCase();
  const filtered = q ? state.chats.filter((c) => (c.title || "").toLowerCase().includes(q)) : state.chats;
  listEl.innerHTML = filtered
    .map(
      (c) => `
      <div class="chat-item ${state.section === "ASK" && state.selectedChatId === c.id ? "active" : ""}" data-chat="${c.id}">
        <span class="chat-item-title">${escapeHtml(c.title || "Chat")}</span>
        <div class="chat-item-actions">
          <button class="icon-btn" data-ren-chat="${c.id}" title="${escapeHtml(s.renameChat)}" style="width:28px;height:28px">${ICONS.edit}</button>
          <button class="icon-btn" data-del-chat="${c.id}" title="${escapeHtml(s.deleteChat)}" style="width:28px;height:28px">${ICONS.trash}</button>
        </div>
      </div>`
    )
    .join("");

  listEl.querySelectorAll("[data-chat]").forEach((row) => {
    row.onclick = (e) => {
      if (e.target.closest("[data-del-chat]") || e.target.closest("[data-ren-chat]")) return;
      selectChatSession(row.getAttribute("data-chat"));
    };
  });
  listEl.querySelectorAll("[data-ren-chat]").forEach((btn) => {
    btn.onclick = async (e) => {
      e.stopPropagation();
      const cid = btn.getAttribute("data-ren-chat");
      const current = state.chats.find((c) => c.id === cid);
      const next = window.prompt(s.renameChat, current?.title || "");
      if (next && next.trim() && state.user) {
        await updateDoc(doc(state.db, "users", state.user.uid, "chats", cid), {
          title: next.trim().slice(0, 80),
          updatedAt: serverTimestamp(),
        });
      }
    };
  });
  listEl.querySelectorAll("[data-del-chat]").forEach((btn) => {
    btn.onclick = async (e) => {
      e.stopPropagation();
      const cid = btn.getAttribute("data-del-chat");
      if (!state.user || !cid) return;
      await deleteDoc(doc(state.db, "users", state.user.uid, "chats", cid));
      if (state.selectedChatId === cid) selectChatSession(null);
    };
  });

  const avatarEl = document.getElementById("drawerAvatar");
  const nameEl = document.getElementById("drawerUserName");
  if (state.user) {
    const nm = state.userProfile?.name || state.user.displayName || "Creator";
    nameEl.textContent = nm;
    avatarEl.innerHTML = state.user.photoURL
      ? `<img src="${escapeHtml(state.user.photoURL)}" alt="${escapeHtml(nm)}"/>`
      : escapeHtml(nm[0]?.toUpperCase() || "R");
  } else {
    nameEl.textContent = s.guestUserLabel;
    avatarEl.textContent = "R";
  }
}

function renderTopbar() {
  const s = t();
  const topbar = document.getElementById("topbar");
  const isAsk = state.section === "ASK";
  const usage = usageForToday();
  const activeModel = MODEL_OPTIONS.find((m) => m.id === state.selectedModel) || MODEL_OPTIONS[0];
  const pageTitles = {
    IMAGES: s.tabImage,
    VIDEOS: s.tabVideo,
    WEBSITE: s.tabWeb,
    LIBRARY: s.tabLibrary,
    UPGRADE: s.upgradePageTitle,
    ADMIN: s.adminPanelTitle,
  };

  let creditChip = "";
  if (state.section === "IMAGES") {
    creditChip = `<span class="pill-chip" style="color:var(--primary)">${Math.max(0, usage.imageLimit - usage.imageUsed)}/${usage.imageLimit}</span>`;
  } else if (state.section === "VIDEOS") {
    creditChip = `<span class="pill-chip" style="color:var(--primary)">${Math.max(0, usage.videoLimit - usage.videoUsed)}/${usage.videoLimit}</span>`;
  }

  topbar.innerHTML = `
    <div class="topbar-left">
      <button id="topMenuBtn" class="circle-surface-btn mobile-menu-btn" aria-label="Menu">${ICONS.menu}</button>
      ${
        isAsk
          ? `<div class="model-picker-wrap">
              <button id="modelPickerBtn" class="mode-select-btn" aria-expanded="${state.modelMenuOpen}">
                <span>${escapeHtml(activeModel.label)}</span>
                ${ICONS.chevronDown}
              </button>
              ${
                state.modelMenuOpen
                  ? `<div class="model-dropdown" id="modelDropdownMenu">
                      ${MODEL_OPTIONS.map(
                        (m) => `
                        <button class="model-option-btn ${m.id === state.selectedModel ? "selected" : ""}" data-pick-model="${m.id}">
                          <div>
                            <div class="model-option-title">${escapeHtml(m.label)}</div>
                            <div class="model-option-sub">${escapeHtml(m.tag)}</div>
                          </div>
                          ${m.id === state.selectedModel ? `<span style="color:var(--primary)">${ICONS.check}</span>` : ""}
                        </button>`
                      ).join("")}
                    </div>`
                  : ""
              }
            </div>`
          : `<strong style="font-size:1.1rem;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${escapeHtml(pageTitles[state.section] || s.brandName)}</strong>`
      }
    </div>
    <div class="topbar-right">
      ${!state.firebaseReady ? `<button id="topFirebaseSetupBtn" class="tinted-btn">Firebase</button>` : ""}
      ${creditChip}
      ${isAsk ? `<button id="topNewChatBtn" class="circle-surface-btn" title="${escapeHtml(s.newChat)}" aria-label="${escapeHtml(s.newChat)}">${ICONS.plus}</button>` : ""}
      <button id="topUpgradeBtn" class="upgrade-pill">${escapeHtml(s.upgradeBadge)}</button>
      <button id="topAvatarBtn" class="circle-surface-btn" title="${escapeHtml(s.settingsTitle)}" aria-label="${escapeHtml(s.settingsTitle)}">
        ${
          state.user?.photoURL
            ? `<img src="${escapeHtml(state.user.photoURL)}" style="width:100%;height:100%;object-fit:cover" alt="Profile"/>`
            : state.userProfile?.name
              ? `<span style="font-weight:700">${escapeHtml(state.userProfile.name[0].toUpperCase())}</span>`
              : ICONS.user
        }
      </button>
    </div>
  `;

  document.getElementById("topMenuBtn").onclick = openMobileDrawer;
  document.getElementById("topUpgradeBtn").onclick = () => {
    state.section = "UPGRADE";
    renderAll();
  };
  document.getElementById("topAvatarBtn").onclick = () => {
    if (state.user) openSettingsModal();
    else requireSignedIn(() => openSettingsModal());
  };
  document.getElementById("topNewChatBtn")?.addEventListener("click", () => selectChatSession(null));
  document.getElementById("topFirebaseSetupBtn")?.addEventListener("click", openFirebaseSetupModal);

  const pickerBtn = document.getElementById("modelPickerBtn");
  if (pickerBtn) {
    pickerBtn.onclick = (e) => {
      e.stopPropagation();
      state.modelMenuOpen = !state.modelMenuOpen;
      renderTopbar();
    };
  }
  document.querySelectorAll("[data-pick-model]").forEach((btn) => {
    btn.onclick = (e) => {
      e.stopPropagation();
      state.selectedModel = btn.getAttribute("data-pick-model");
      state.modelMenuOpen = false;
      renderTopbar();
    };
  });
}

document.addEventListener("click", () => {
  if (state.modelMenuOpen) {
    state.modelMenuOpen = false;
    renderTopbar();
  }
});

let activeCanvasVideoCleanups = [];
function cleanupVideoCanvasLoops() {
  activeCanvasVideoCleanups.forEach((fn) => {
    try {
      fn();
    } catch {}
  });
  activeCanvasVideoCleanups = [];
}

function renderScreenBody() {
  cleanupVideoCanvasLoops();
  const s = t();
  const body = document.getElementById("screenBody");
  const composer = document.getElementById("composerContainer");
  composer.classList.add("hidden");

  if (state.section === "ASK") {
    composer.classList.remove("hidden");
    renderAskComposer();
    const hasMessages = state.messages.length > 0 || state.optimisticPrompt || state.streamingText !== null;
    if (!hasMessages) {
      const first = (state.userProfile?.name || state.user?.displayName || "").split(" ")[0];
      const greeting = state.user && first ? s.greetingWithName.replace("%s", first) : s.greetingGuest;
      body.innerHTML = `
        <div class="ask-home-empty">
          <div class="ask-hero-center">
            <div class="logo-box"><img src="./logo.svg" alt="${escapeHtml(s.brandName)}"/></div>
            <h1 class="greeting-title">${escapeHtml(greeting)}</h1>
          </div>
          <div class="suggestion-list">
            ${[s.samplePrompt1, s.samplePrompt2, s.samplePrompt3]
              .map(
                (p) =>
                  `<button class="suggestion-row" data-suggest="${escapeHtml(p)}"><span class="suggestion-icon">${ICONS.sparkle}</span><span>${escapeHtml(p)}</span></button>`
              )
              .join("")}
          </div>
        </div>
      `;
      body.querySelectorAll("[data-suggest]").forEach((btn) => {
        btn.onclick = () => {
          const inp = document.getElementById("askPromptInput");
          if (inp) {
            inp.value = btn.getAttribute("data-suggest");
            inp.focus();
            inp.dispatchEvent(new Event("input"));
          }
        };
      });
    } else {
      const showOpt =
        state.optimisticPrompt &&
        !state.messages.some((m) => m.role === "user" && m.content === state.optimisticPrompt);

      body.innerHTML = `
        <div class="chat-messages" id="chatMessagesScroll">
          ${state.messages
            .map((m, idx) =>
              m.role === "user"
                ? `<div class="bubble-user-row"><div class="bubble-user">${escapeHtml(m.content)}</div></div>`
                : `<div class="bubble-model-wrap">
                    <div class="model-avatar-badge"><img src="./logo.svg" alt="Rayanexo"/></div>
                    <div class="bubble-model-col">
                      <div class="bubble-model">${renderMarkdown(m.content)}</div>
                      <div class="bubble-actions">
                        <button class="mini-action-btn" data-copy-msg="${idx}">${ICONS.copy}<span>${escapeHtml(s.copyCode)}</span></button>
                      </div>
                    </div>
                  </div>`
            )
            .join("")}
          ${showOpt ? `<div class="bubble-user-row"><div class="bubble-user">${escapeHtml(state.optimisticPrompt)}</div></div>` : ""}
          ${
            state.streamingText !== null
              ? `<div class="bubble-model-wrap">
                  <div class="model-avatar-badge"><img src="./logo.svg" alt="Rayanexo"/></div>
                  <div class="bubble-model-col">
                    <div class="bubble-model">${
                      state.streamingText
                        ? renderMarkdown(state.streamingText)
                        : `<div class="typing-dots"><span></span><span></span><span></span></div>`
                    }</div>
                  </div>
                </div>`
              : ""
          }
        </div>
      `;
      body.querySelectorAll("[data-copy-msg]").forEach((btn) => {
        btn.onclick = () => {
          const idx = Number(btn.getAttribute("data-copy-msg"));
          const msg = state.messages[idx];
          if (msg) {
            navigator.clipboard?.writeText(msg.content || "");
            showToast(s.copied);
          }
        };
      });
      const scroller = document.getElementById("chatMessagesScroll");
      if (scroller) scroller.scrollTop = scroller.scrollHeight;
    }
    return;
  }

  if (state.section === "UPGRADE") {
    renderUpgradeSection(body);
    return;
  }
  if (state.section === "ADMIN") {
    renderAdminSection(body);
    return;
  }
  if (state.section === "WEBSITE") {
    renderWebsiteSection(body);
    return;
  }
  if (state.section === "LIBRARY") {
    renderLibrarySection(body);
    return;
  }
  if (state.section === "IMAGES") {
    renderImagesSection(body);
    return;
  }
  if (state.section === "VIDEOS") {
    renderVideosSection(body);
  }
}

function renderAskComposer() {
  const s = t();
  const c = document.getElementById("composerContainer");
  const chipHtml = `
    <div class="chips-strip">
      ${state.attachedImage ? `<span class="pill-chip selected">${ICONS.image}<span>${escapeHtml(s.attachPhoto)}</span><button id="clearImgAtt" style="display:inline-flex">${ICONS.close}</button></span>` : ""}
      ${state.attachedFile ? `<span class="pill-chip selected">${ICONS.paperclip}<span>${escapeHtml(state.attachedFile.name)}</span><button id="clearFileAtt" style="display:inline-flex">${ICONS.close}</button></span>` : ""}
    </div>
  `;
  c.innerHTML = `
    ${state.attachedImage || state.attachedFile ? chipHtml : ""}
    <div class="composer-pill">
      <label class="icon-btn" title="${escapeHtml(s.attachPhoto)}" style="cursor:pointer">
        ${ICONS.image}
        <input type="file" accept="image/*" id="askAttachImg" class="hidden"/>
      </label>
      <label class="icon-btn" title="${escapeHtml(s.attachFile)}" style="cursor:pointer">
        ${ICONS.paperclip}
        <input type="file" accept=".txt,.md,.json,.csv,.html,.kt,.js,.py" id="askAttachFile" class="hidden"/>
      </label>
      <input id="askPromptInput" class="composer-input" type="text" placeholder="${escapeHtml(s.askPlaceholder)}" />
      <button id="askSendBtn" class="send-circle" aria-label="Send">${ICONS.arrowUp}</button>
    </div>
  `;
  document.getElementById("clearImgAtt")?.addEventListener("click", () => {
    state.attachedImage = null;
    renderAskComposer();
  });
  document.getElementById("clearFileAtt")?.addEventListener("click", () => {
    state.attachedFile = null;
    renderAskComposer();
  });
  document.getElementById("askAttachImg").onchange = async (e) => {
    const f = e.target.files?.[0];
    if (!f) return;
    const base64 = await compressImageFileToBase64(f);
    state.attachedImage = { name: f.name, base64 };
    renderAskComposer();
  };
  document.getElementById("askAttachFile").onchange = async (e) => {
    const f = e.target.files?.[0];
    if (!f) return;
    const text = await f.text();
    state.attachedFile = { name: f.name, text };
    renderAskComposer();
  };

  const inp = document.getElementById("askPromptInput");
  const btn = document.getElementById("askSendBtn");
  inp.oninput = () => {
    btn.classList.toggle("ready", inp.value.trim().length > 0 && !state.isSending);
  };
  const submit = () => {
    const txt = inp.value.trim();
    if (!txt || state.isSending) return;
    requireSignedIn(() => {
      inp.value = "";
      btn.classList.remove("ready");
      sendChatPrompt(txt);
    });
  };
  btn.onclick = submit;
  inp.onkeydown = (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      submit();
    }
  };
}

function renderImagesSection(body) {
  const s = t();
  const ratios = ["1:1", "16:9", "9:16", "4:3", "3:4"];
  const styles = ["Photorealistic", "Digital Art", "Minimal 3D", "Anime", "Oil Painting", "Cyberpunk"];

  body.innerHTML = `
    <div style="flex:1;display:flex;flex-direction:column;min-height:0">
      <div class="screen-body">
        <div class="center-column">
          ${
            state.imageState.items.length === 0 && !state.imageState.pending
              ? `<div class="apple-card" style="text-align:center;padding:24px 18px">
                  <div style="color:var(--primary);display:inline-flex;justify-content:center">${ICONS.image}</div>
                  <h3>${escapeHtml(s.tabImage)}</h3>
                  <p style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(s.imagePromptHint)}</p>
                </div>`
              : state.imageState.items
                  .map(
                    (item) => `
                    <div class="bubble-user-row"><div class="bubble-user">${escapeHtml(item.prompt)}</div></div>
                    <div class="apple-card">
                      <div class="row-between">
                        <span class="pill-chip">${escapeHtml(item.ratio)} • ${escapeHtml(item.style)}</span>
                        <a class="tinted-btn" href="${item.dataUrl}" download="rayanexo-${item.id}.png">${ICONS.download}<span>${escapeHtml(s.downloadPng)}</span></a>
                      </div>
                      <img class="media-preview" src="${item.dataUrl}" alt="${escapeHtml(item.prompt)}" style="max-height:480px;object-fit:contain"/>
                    </div>`
                  )
                  .join("")
          }
          ${
            state.imageState.pending
              ? `<div class="bubble-user-row"><div class="bubble-user">${escapeHtml(state.imageState.pending)}</div></div>
                 <div class="apple-card"><div class="typing-dots"><span></span><span></span><span></span></div></div>`
              : ""
          }
        </div>
      </div>
      <div class="composer-wrap">
        <div class="chips-strip">
          ${ratios.map((r) => `<button class="pill-chip ${state.imageState.ratio === r ? "selected" : ""}" data-iratio="${r}">${r}</button>`).join("")}
          ${styles.map((st) => `<button class="pill-chip ${state.imageState.style === st ? "selected" : ""}" data-istyle="${escapeHtml(st)}">${escapeHtml(st)}</button>`).join("")}
        </div>
        <div class="composer-pill">
          <input id="imgPromptInput" class="composer-input" type="text" placeholder="${escapeHtml(s.imagePromptHint)}" />
          <button id="imgGenBtn" class="send-circle" ${state.imageState.loading ? "disabled" : ""}>${ICONS.arrowUp}</button>
        </div>
      </div>
    </div>
  `;

  body.querySelectorAll("[data-iratio]").forEach((b) => {
    b.onclick = () => {
      state.imageState.ratio = b.getAttribute("data-iratio");
      renderScreenBody();
    };
  });
  body.querySelectorAll("[data-istyle]").forEach((b) => {
    b.onclick = () => {
      state.imageState.style = b.getAttribute("data-istyle");
      renderScreenBody();
    };
  });
  const inp = document.getElementById("imgPromptInput");
  const btn = document.getElementById("imgGenBtn");
  inp.oninput = () => btn.classList.toggle("ready", inp.value.trim().length > 0 && !state.imageState.loading);
  const submit = () => {
    const val = inp.value.trim();
    if (!val || state.imageState.loading) return;
    requireSignedIn(() => generateImageWeb(val));
  };
  btn.onclick = submit;
  inp.onkeydown = (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      submit();
    }
  };
}

function renderVideosSection(body) {
  cleanupVideoCanvasLoops();

  const s = t();
  const durations = ["5s", "10s", "15s"];
  const ratios = ["16:9", "9:16", "1:1"];
  const styles = ["Cinematic", "Anime", "3D Render", "Documentary"];

  body.innerHTML = `
    <div style="flex:1;display:flex;flex-direction:column;min-height:0">
      <div class="screen-body">
        <div class="center-column">
          <div class="apple-card" style="background:var(--secondary-container);padding:12px 15px">
            <strong style="font-size:0.86rem">${escapeHtml(s.storyboardCostNote)}</strong>
          </div>
          ${
            state.videoState.items.length === 0 && !state.videoState.pending
              ? `<div class="apple-card" style="text-align:center;padding:24px 18px">
                  <div style="color:var(--primary);display:inline-flex;justify-content:center">${ICONS.video}</div>
                  <h3>${escapeHtml(s.tabVideo)}</h3>
                  <p style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(s.videoPromptHint)}</p>
                </div>`
              : state.videoState.items
                  .map((item) => {
                    const aspectCss =
                      item.ratio === "9:16" ? "9/16" : item.ratio === "1:1" ? "1/1" : "16/9";
                    return `
                    <div class="bubble-user-row"><div class="bubble-user">${escapeHtml(item.prompt)}</div></div>
                    <div class="apple-card">
                      <strong>${escapeHtml(item.plan.title || item.prompt)}</strong>
                      <div style="color:var(--primary);font-size:0.84rem">720p HD • ${escapeHtml(item.duration)} • ${escapeHtml(item.ratio)} • ${escapeHtml(item.plan.visualMood || item.style)}</div>
                      ${
                        item.videoBlobUrl
                          ? `<video class="media-preview" src="${item.videoBlobUrl}" ${item.keyframeUrl ? `poster="${item.keyframeUrl}"` : ""} controls playsinline autoplay muted loop style="aspect-ratio:${aspectCss};background:#05070d;max-height:460px"></video>`
                          : item.frameUrls?.length
                            ? `<canvas class="media-preview" data-vid-canvas="${item.id}" style="aspect-ratio:${aspectCss};background:#05070d;max-height:460px;width:100%;display:block"></canvas>`
                            : ""
                      }
                      <div class="row-gap" style="flex-wrap:wrap">
                        <button class="primary-btn" style="width:auto;min-height:42px;padding:8px 18px" data-save-vid="${item.id}">${ICONS.download}<span>${escapeHtml(s.downloadVideoLabel)}</span></button>
                        ${
                          navigator.share
                            ? `<button class="tinted-btn" data-share-vid="${item.id}">${ICONS.external}<span>${escapeHtml(s.shareVideoLabel)}</span></button>`
                            : ""
                        }
                      </div>
                    </div>`;
                  })
                  .join("")
          }
          ${
            state.videoState.pending
              ? `<div class="bubble-user-row"><div class="bubble-user">${escapeHtml(state.videoState.pending)}</div></div>
                 <div class="apple-card">
                   <div class="row-gap"><div class="typing-dots"><span></span><span></span><span></span></div><span style="font-size:0.88rem;color:var(--text-muted)">${escapeHtml(state.videoState.stageText || s.generatingLabel)}</span></div>
                 </div>`
              : ""
          }
        </div>
      </div>
      <div class="composer-wrap">
        <div class="chips-strip">
          ${durations.map((d) => `<button class="pill-chip ${state.videoState.duration === d ? "selected" : ""}" data-vdur="${d}">${d} • ${videoCostFor(d)}cr</button>`).join("")}
          ${ratios.map((r) => `<button class="pill-chip ${state.videoState.ratio === r ? "selected" : ""}" data-vratio="${r}">${r}</button>`).join("")}
          ${styles.map((st) => `<button class="pill-chip ${state.videoState.style === st ? "selected" : ""}" data-vstyle="${escapeHtml(st)}">${escapeHtml(st)}</button>`).join("")}
        </div>
        <div class="composer-pill">
          <input id="vidPromptInput" class="composer-input" type="text" placeholder="${escapeHtml(s.videoPromptHint)}" />
          <button id="vidGenBtn" class="send-circle" ${state.videoState.loading ? "disabled" : ""}>${ICONS.arrowUp}</button>
        </div>
      </div>
    </div>
  `;

  body.querySelectorAll("[data-vid-canvas]").forEach((canvas) => {
    const vidId = canvas.getAttribute("data-vid-canvas");
    const item = state.videoState.items.find((x) => x.id === vidId);
    if (!item || !item.frameUrls?.length) return;
    canvas.width = item.ratio === "9:16" ? 540 : 960;
    canvas.height = item.ratio === "9:16" ? 960 : item.ratio === "1:1" ? 540 : 540;
    if (item.ratio === "1:1") canvas.width = 540;
    let alive = true;
    let rafId = 0;
    Promise.all(item.frameUrls.map(loadHtmlImage))
      .then((imgs) => {
        if (!alive) return;
        const ctx = canvas.getContext("2d");
        const durMs = (parseInt(item.duration, 10) || 10) * 1000;
        const start = performance.now();
        const tick = () => {
          if (!alive) return;
          const p = ((performance.now() - start) % durMs) / durMs;
          drawVideoFrameOnCanvas(ctx, imgs, canvas.width, canvas.height, p);
          rafId = requestAnimationFrame(tick);
        };
        tick();
      })
      .catch(() => {});
    activeCanvasVideoCleanups.push(() => {
      alive = false;
      cancelAnimationFrame(rafId);
    });
  });

  body.querySelectorAll("[data-vdur]").forEach((b) => {
    b.onclick = () => {
      state.videoState.duration = b.getAttribute("data-vdur");
      renderScreenBody();
    };
  });
  body.querySelectorAll("[data-vratio]").forEach((b) => {
    b.onclick = () => {
      state.videoState.ratio = b.getAttribute("data-vratio");
      renderScreenBody();
    };
  });
  body.querySelectorAll("[data-vstyle]").forEach((b) => {
    b.onclick = () => {
      state.videoState.style = b.getAttribute("data-vstyle");
      renderScreenBody();
    };
  });
  body.querySelectorAll("[data-save-vid]").forEach((b) => {
    b.onclick = () => {
      const found = state.videoState.items.find((x) => x.id === b.getAttribute("data-save-vid"));
      if (found) saveVideoItemToDevice(found, false);
    };
  });
  body.querySelectorAll("[data-share-vid]").forEach((b) => {
    b.onclick = () => {
      const found = state.videoState.items.find((x) => x.id === b.getAttribute("data-share-vid"));
      if (found) saveVideoItemToDevice(found, true);
    };
  });
  const inp = document.getElementById("vidPromptInput");
  const btn = document.getElementById("vidGenBtn");
  inp.oninput = () => btn.classList.toggle("ready", inp.value.trim().length > 0 && !state.videoState.loading);
  const submit = () => {
    const val = inp.value.trim();
    if (!val || state.videoState.loading) return;
    requireSignedIn(() => generateVideoWeb(val));
  };
  btn.onclick = submit;
  inp.onkeydown = (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      submit();
    }
  };
}

function openFullscreenPreviewOverlay() {
  if (!state.webState.html) return;
  state.webState.fullscreenOpen = true;
  renderFullscreenPreviewOverlay();
}

function closeFullscreenPreviewOverlay() {
  state.webState.fullscreenOpen = false;
  const el = document.getElementById("webPreviewOverlay");
  if (el) {
    el.classList.add("hidden");
    el.innerHTML = "";
  }
}

function openSavedWebsitesModal() {
  const s = t();
  const modal = document.getElementById("checkoutModal");
  modal.classList.remove("hidden");

  function draw() {
    const list = state.websiteProjects || [];
    modal.innerHTML = `
      <div class="modal-sheet">
        <div class="row-between">
          <h3>${escapeHtml(s.savedSitesTitle)} (${list.length})</h3>
          <button class="circle-surface-btn" id="savedSitesCloseBtn" aria-label="Close">${ICONS.close}</button>
        </div>
        ${
          list.length === 0
            ? `<div class="apple-card"><p style="color:var(--text-muted)">${escapeHtml(s.noSavedSites)}</p></div>`
            : list
                .map((p) => {
                  const isCurrent = state.webState.projectId === p.id;
                  let msgCount = 0;
                  try {
                    const arr = JSON.parse(p.messagesJson || "[]");
                    if (Array.isArray(arr)) msgCount = arr.length;
                  } catch {}
                  return `
                  <div class="apple-card ${isCurrent ? "highlight" : ""}" style="gap:8px">
                    <div class="row-between">
                      <strong style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${escapeHtml(p.title || "Website")}</strong>
                      <div class="row-gap">
                        ${isCurrent ? `<span class="upgrade-pill">${escapeHtml(s.currentPlanBadge)}</span>` : ""}
                        <button class="icon-btn" data-del-webproj="${p.id}" style="color:var(--error);width:32px;height:32px" title="${escapeHtml(s.deleteChat)}">${ICONS.trash}</button>
                      </div>
                    </div>
                    <p style="color:var(--text-muted);font-size:0.86rem">${escapeHtml((p.prompt || "").slice(0, 120))}</p>
                    <div class="row-between">
                      <span style="font-size:0.78rem;color:var(--text-muted)">${msgCount} msgs${p.usesDatabase ? " • Firebase DB" : ""}${p.publishedUrl ? " • Live" : ""}</span>
                      <button class="tinted-btn" data-load-webproj="${p.id}">${ICONS.expand}<span>${escapeHtml(s.previewMode)}</span></button>
                    </div>
                  </div>`;
                })
                .join("")
        }
      </div>
    `;

    document.getElementById("savedSitesCloseBtn").onclick = () => modal.classList.add("hidden");
    modal.querySelectorAll("[data-load-webproj]").forEach((btn) => {
      btn.onclick = () => {
        const pid = btn.getAttribute("data-load-webproj");
        const found = state.websiteProjects.find((x) => x.id === pid);
        modal.classList.add("hidden");
        if (found) loadWebsiteProject(found, { switchSection: true });
      };
    });
    modal.querySelectorAll("[data-del-webproj]").forEach((btn) => {
      btn.onclick = async () => {
        const pid = btn.getAttribute("data-del-webproj");
        if (!state.user || !pid) return;
        await deleteDoc(doc(state.db, "users", state.user.uid, "websiteProjects", pid));
        if (state.webState.projectId === pid) {
          state.webState.projectId = null;
          localStorage.removeItem(`last_web_project_${state.user.uid}`);
        }
        draw();
      };
    });
  }
  draw();
}

function renderFullscreenPreviewOverlay() {
  const s = t();
  const el = document.getElementById("webPreviewOverlay");
  if (!el || !state.webState.fullscreenOpen) return;
  el.classList.remove("hidden");
  installRayanexoDbBridge((id) => state.webState.publishedSiteId || id);

  const zoom = state.webState.zoom || 1;
  const pct = Math.round(zoom * 100);
  const isMobileVp = state.webState.viewport === "mobile";

  el.innerHTML = `
    <div class="preview-top-toolbar">
      <div class="row-gap" style="flex-wrap:wrap">
        <button class="circle-surface-btn" id="pvZoomOut" aria-label="Zoom out">${ICONS.zoomOut}</button>
        <span class="pill-chip" id="pvZoomLabel" dir="ltr">${pct}%</span>
        <button class="circle-surface-btn" id="pvZoomIn" aria-label="Zoom in">${ICONS.zoomIn}</button>
        <button class="pill-chip" id="pvVpToggle">${escapeHtml(isMobileVp ? s.mobileView : s.desktopView)}</button>
        ${
          state.webState.publishedUrl
            ? `<a class="tinted-btn" href="${escapeHtml(state.webState.publishedUrl)}" target="_blank" rel="noopener">${ICONS.external}<span>${escapeHtml(s.openInSafari)}</span></a>`
            : ""
        }
      </div>
      <button class="circle-surface-btn" id="pvCloseBtn" aria-label="Close Preview" style="background:var(--surface-variant)">${ICONS.close}</button>
    </div>
    <div class="preview-zoom-stage">
      <div class="preview-zoom-frame-wrap" style="max-width:${isMobileVp ? "430px" : "100%"}">
        <iframe id="pvFullIframe" class="preview-full-iframe" sandbox="allow-scripts allow-forms allow-modals allow-popups"></iframe>
      </div>
    </div>
  `;

  const iframe = document.getElementById("pvFullIframe");
  if (iframe) {
    iframe.srcdoc = injectRayanexoDbRuntime(
      state.webState.html,
      state.webState.publishedSiteId || "__draft__",
      zoom
    );
  }

  const updateZoomOnly = (nextZoom) => {
    state.webState.zoom = nextZoom;
    const lbl = document.getElementById("pvZoomLabel");
    if (lbl) lbl.textContent = `${Math.round(nextZoom * 100)}%`;
    try {
      document.getElementById("pvFullIframe")?.contentWindow?.postMessage({ __rxZoom: nextZoom }, "*");
    } catch {}
  };

  document.getElementById("pvCloseBtn").onclick = closeFullscreenPreviewOverlay;
  document.getElementById("pvZoomIn").onclick = () => {
    updateZoomOnly(Math.min(1.6, Number(((state.webState.zoom || 1) + 0.15).toFixed(2))));
  };
  document.getElementById("pvZoomOut").onclick = () => {
    updateZoomOnly(Math.max(0.5, Number(((state.webState.zoom || 1) - 0.15).toFixed(2))));
  };
  document.getElementById("pvVpToggle").onclick = () => {
    state.webState.viewport = isMobileVp ? "desktop" : "mobile";
    renderFullscreenPreviewOverlay();
  };
}

async function publishWebsiteWeb() {
  const s = t();
  if (!state.webState.html || state.webState.publishing) return;
  state.webState.publishing = true;
  renderScreenBody();
  try {
    const isExisting = Boolean(state.webState.publishedSiteId);
    const siteId = state.webState.publishedSiteId || doc(collection(state.db, "publishedSites")).id;
    const title = (state.webState.title || "Rayanexo Site").trim().slice(0, 140) || "Rayanexo Site";
    const lastUserMsg = [...state.webState.messages].reverse().find((m) => m.role === "user");
    const promptText = (lastUserMsg?.content || title).trim().slice(0, 4000) || title;
    const siteRef = doc(state.db, "publishedSites", siteId);
    const usesDatabase = Boolean(state.webState.useDb);

    if (isExisting) {
      try {
        await updateDoc(siteRef, {
          title,
          prompt: promptText,
          html: state.webState.html,
          usesDatabase,
          updatedAt: serverTimestamp(),
        });
      } catch {
        await setDoc(siteRef, {
          userId: state.user.uid,
          title,
          prompt: promptText,
          html: state.webState.html,
          usesDatabase,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
    } else {
      await setDoc(siteRef, {
        userId: state.user.uid,
        title,
        prompt: promptText,
        html: state.webState.html,
        usesDatabase,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      await addDoc(collection(state.db, "users", state.user.uid, "creations"), {
        userId: state.user.uid,
        kind: "website",
        title: title.slice(0, 60),
        prompt: promptText.slice(0, 200),
        content: state.webState.html,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }

    state.webState.publishedSiteId = siteId;
    state.webState.publishedUrl = buildPublicSiteUrl(siteId);
    await persistActiveWebsiteProject().catch(() => {});
    showToast(s.publishedLinkReady);
  } catch (err) {
    showToast(err?.message || "Publish failed");
  } finally {
    state.webState.publishing = false;
    renderScreenBody();
  }
}

function renderWebsiteSection(body) {
  const s = t();
  installRayanexoDbBridge((id) => state.webState.publishedSiteId || id);
  const ws = state.webState;
  const hasHtml = Boolean(ws.html);

  body.innerHTML = `
    <div style="flex:1;display:flex;flex-direction:column;min-height:0">
      <div class="studio-feed" id="studioFeedScroll">
        <div class="row-between" style="flex-wrap:wrap;gap:8px">
          <div class="row-gap" style="flex-wrap:wrap">
            <button class="pill-chip ${ws.useDb ? "selected" : ""}" id="webDbToggleBtn">${ICONS.database}<span>${escapeHtml(s.useDatabaseLabel)}</span></button>
            ${
              state.websiteProjects.length > 0
                ? `<button class="pill-chip" id="webSavedListBtn">${ICONS.library}<span>${escapeHtml(s.savedSitesBtn)} (${state.websiteProjects.length})</span></button>`
                : ""
            }
            ${
              ws.messages.length || hasHtml
                ? `<button class="pill-chip" id="webNewSiteBtn">${ICONS.plus}<span>${escapeHtml(s.newSiteBtn)}</span></button>`
                : ""
            }
          </div>
          ${
            hasHtml
              ? `<div class="row-gap" style="flex-wrap:wrap">
                  <button class="upgrade-pill" id="webFullscreenBtn">${ICONS.expand}<span>${escapeHtml(s.previewMode)}</span></button>
                  <button class="pill-chip ${ws.mode === "code" ? "selected" : ""}" id="webModeCode">${escapeHtml(s.codeMode)}</button>
                  <button class="upgrade-pill" id="webPublishBtn" style="background:var(--success);color:#000" ${ws.publishing ? "disabled" : ""}>${ICONS.globe}<span>${escapeHtml(ws.publishing ? s.publishingSite : s.publishSite)}</span></button>
                 </div>`
              : ""
          }
        </div>

        ${
          ws.messages.length === 0 && !ws.loading && !hasHtml
            ? `<div class="apple-card" style="text-align:center;padding:28px 18px">
                <div style="color:var(--primary);display:inline-flex;justify-content:center">${ICONS.globe}</div>
                <h3>${escapeHtml(s.tabWeb)}</h3>
                <p style="color:var(--text-muted);font-size:0.92rem">${escapeHtml(s.webPromptHint)}</p>
              </div>`
            : ""
        }

        ${ws.messages
          .map((m) => {
            if (m.role === "user") {
              return `<div class="bubble-user-row"><div class="bubble-user">${escapeHtml(m.content)}</div></div>`;
            }
            const headline = m.rawPrompt != null && m.rawPrompt !== ""
              ? (m.isEdit
                  ? `${s.siteChangesNote}: ${m.rawPrompt}${m.useDb || m.usesDatabase ? " • Firebase DB" : ""}`
                  : `${m.siteTitle || "Website"} — ${s.stepReady}${m.useDb || m.usesDatabase ? " • Firebase DB" : ""}`)
              : m.siteTitle
                ? `${m.siteTitle} — ${s.stepReady}`
                : (m.content || s.stepReady);
            return `<div class="bubble-model-wrap">
                  <div class="model-avatar-badge"><img src="./logo.svg" alt="Rayanexo"/></div>
                  <div class="bubble-model-col">
                    <div class="apple-card" style="gap:10px">
                      <div class="row-between">
                        <strong>${escapeHtml(headline)}</strong>
                        ${m.useDb || m.usesDatabase ? `<span class="status-pill status-approved">${escapeHtml(s.dbEnabledBadge)}</span>` : ""}
                      </div>
                      <div class="studio-result-bar">
                        <button class="primary-btn" style="width:auto;min-height:40px;padding:8px 16px" data-studio-preview="1">${ICONS.expand}<span>${escapeHtml(s.fullscreenPreview)}</span></button>
                        <button class="tinted-btn" data-studio-copy="1">${ICONS.copy}<span>${escapeHtml(s.copyCode)}</span></button>
                        <button class="tinted-btn" data-studio-dl="1">${ICONS.download}<span>${escapeHtml(s.downloadHtml)}</span></button>
                      </div>
                    </div>
                  </div>
                </div>`;
          })
          .join("")}

        ${
          ws.steps.length
            ? `<div class="build-steps-card">
                ${ws.steps
                  .map(
                    (st, i) => `
                  <div class="build-step-row">
                    <span class="step-badge ${st.status}">${st.status === "done" ? ICONS.check : i + 1}</span>
                    <span style="font-weight:${st.status === "active" ? "600" : "400"};color:${st.status === "pending" ? "var(--text-muted)" : "var(--text)"}">${escapeHtml(stepLabelForKey(st.key))}</span>
                  </div>`
                  )
                  .join("")}
               </div>`
            : ""
        }

        ${
          hasHtml && !ws.loading && ws.mode !== "code"
            ? `<div class="studio-inline-preview-card">
                <iframe id="studioInlineIframe" class="studio-inline-iframe" sandbox="allow-scripts allow-forms allow-modals allow-popups"></iframe>
                <button class="studio-inline-fab" id="studioInlineExpandBtn">${ICONS.expand}<span>${escapeHtml(s.fullscreenPreview)}</span></button>
               </div>`
            : ""
        }

        ${
          ws.publishedUrl
            ? `<div class="published-link-box">
                <strong style="font-size:0.88rem">${escapeHtml(s.publishedLinkReady)}</strong>
                <div class="published-link-url">${escapeHtml(ws.publishedUrl)}</div>
                <div class="grid-2">
                  <button class="tinted-btn" id="webCopyPubUrlBtn">${ICONS.copy}<span>${escapeHtml(s.copyLink)}</span></button>
                  <a class="primary-btn" style="min-height:42px" href="${escapeHtml(ws.publishedUrl)}" target="_blank" rel="noopener">${ICONS.external}<span>${escapeHtml(s.openInSafari)}</span></a>
                </div>
               </div>`
            : ""
        }

        ${
          hasHtml && ws.mode === "code"
            ? `<div class="apple-card">
                <div class="row-between">
                  <strong>${escapeHtml(s.codeMode)}</strong>
                  <button class="tinted-btn" id="webCopyCodeInner">${ICONS.copy}<span>${escapeHtml(s.copyCode)}</span></button>
                </div>
                <pre style="max-height:46vh;overflow:auto;padding:12px;background:var(--bg);border-radius:14px;direction:ltr;text-align:left"><code>${escapeHtml(ws.html)}</code></pre>
               </div>`
            : ""
        }
      </div>

      <div class="composer-wrap">
        <div class="composer-pill">
          <input id="webPromptInput" class="composer-input" type="text" placeholder="${escapeHtml(hasHtml ? s.webEditHint : s.webPromptHint)}" />
          <button id="webGenerateBtn" class="send-circle" ${ws.loading ? "disabled" : ""}>${ICONS.arrowUp}</button>
        </div>
      </div>
    </div>
  `;

  const inlineIframe = document.getElementById("studioInlineIframe");
  if (inlineIframe && hasHtml) {
    inlineIframe.srcdoc = injectRayanexoDbRuntime(ws.html, ws.publishedSiteId || "__draft__", 1);
  }

  const scroller = document.getElementById("studioFeedScroll");
  if (scroller) scroller.scrollTop = scroller.scrollHeight;

  document.getElementById("webDbToggleBtn")?.addEventListener("click", () => {
    state.webState.useDb = !state.webState.useDb;
    renderScreenBody();
  });

  document.getElementById("webSavedListBtn")?.addEventListener("click", openSavedWebsitesModal);

  document.getElementById("webNewSiteBtn")?.addEventListener("click", () => {
    if (state.user) {
      localStorage.removeItem(`last_web_project_${state.user.uid}`);
    }
    state.webState = {
      projectId: null,
      html: "",
      title: "",
      mode: "preview",
      viewport: "mobile",
      loading: false,
      useDb: state.webState.useDb,
      messages: [],
      steps: [],
      fullscreenOpen: false,
      zoom: 1,
      publishedSiteId: null,
      publishedUrl: "",
      publishing: false,
      userStartedNew: true,
    };
    renderScreenBody();
  });

  document.getElementById("webFullscreenBtn")?.addEventListener("click", openFullscreenPreviewOverlay);
  document.getElementById("studioInlineExpandBtn")?.addEventListener("click", openFullscreenPreviewOverlay);
  body.querySelectorAll("[data-studio-preview]").forEach((b) => {
    b.onclick = openFullscreenPreviewOverlay;
  });

  document.getElementById("webModeCode")?.addEventListener("click", () => {
    state.webState.mode = state.webState.mode === "code" ? "preview" : "code";
    renderScreenBody();
  });

  document.getElementById("webPublishBtn")?.addEventListener("click", () => {
    requireSignedIn(() => publishWebsiteWeb());
  });

  const doCopyHtml = () => {
    navigator.clipboard?.writeText(state.webState.html);
    showToast(s.copied);
  };
  const doDownloadHtml = () => {
    const blob = new Blob([state.webState.html], { type: "text/html" });
    const a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = "rayanexo-site.html";
    a.click();
  };

  body.querySelectorAll("[data-studio-copy]").forEach((b) => (b.onclick = doCopyHtml));
  body.querySelectorAll("[data-studio-dl]").forEach((b) => (b.onclick = doDownloadHtml));
  document.getElementById("webCopyCodeInner")?.addEventListener("click", doCopyHtml);
  document.getElementById("webCopyPubUrlBtn")?.addEventListener("click", () => {
    navigator.clipboard?.writeText(state.webState.publishedUrl);
    showToast(s.copied);
  });

  const inp = document.getElementById("webPromptInput");
  const btn = document.getElementById("webGenerateBtn");
  inp.oninput = () => btn.classList.toggle("ready", inp.value.trim().length > 0 && !state.webState.loading);
  const submit = () => {
    const p = inp.value.trim();
    if (!p || state.webState.loading) return;
    inp.value = "";
    btn.classList.remove("ready");
    requireSignedIn(() => generateWebsite(p, Boolean(state.webState.html)));
  };
  btn.onclick = submit;
  inp.onkeydown = (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      submit();
    }
  };
}

function kindLabelFor(kind) {
  const s = t();
  if (kind === "website") return s.tabWeb;
  if (kind === "image") return s.tabImage;
  if (kind === "video") return s.tabVideo;
  return kind;
}

function renderLibrarySection(body) {
  const s = t();
  if (!state.user) {
    body.innerHTML = `<div class="center-column"><div class="apple-card"><p>${escapeHtml(s.noLibraryItems)}</p><button class="primary-btn" id="libSignInBtn">${escapeHtml(s.signInPromptTitle)}</button></div></div>`;
    document.getElementById("libSignInBtn").onclick = () => requireSignedIn(() => renderScreenBody());
    return;
  }
  const filtered = state.libraryFilter === "all"
    ? state.creations
    : state.creations.filter((c) => c.kind === state.libraryFilter);

  body.innerHTML = `
    <div class="center-column">
      <div class="chips-strip">
        ${[
          ["all", s.allChatsLabel],
          ["website", s.tabWeb],
          ["image", s.tabImage],
          ["video", s.tabVideo],
        ]
          .map(([k, lbl]) => `<button class="pill-chip ${state.libraryFilter === k ? "selected" : ""}" data-lib-filter="${k}">${escapeHtml(lbl)}</button>`)
          .join("")}
      </div>
      ${
        filtered.length === 0
          ? `<div class="apple-card"><p style="color:var(--text-muted)">${escapeHtml(s.noLibraryItems)}</p></div>`
          : filtered
              .map((item) => {
                const thumbSrc = item.thumbnailBase64
                  ? (item.thumbnailBase64.startsWith("data:") ? item.thumbnailBase64 : `data:image/jpeg;base64,${item.thumbnailBase64}`)
                  : null;
                return `
              <div class="apple-card">
                <div class="row-between">
                  <span class="pill-chip">${escapeHtml(kindLabelFor(item.kind))}</span>
                  <strong>${escapeHtml(item.title || kindLabelFor(item.kind))}</strong>
                </div>
                ${
                  thumbSrc
                    ? `<img class="media-preview" src="${thumbSrc}" alt="${escapeHtml(item.title || "")}" style="max-height:220px;object-fit:cover;width:100%" />`
                    : ""
                }
                <p style="color:var(--text-muted);font-size:0.88rem;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden">${escapeHtml(item.prompt)}</p>
                <div class="row-gap">
                  ${item.kind === "website" ? `<button class="tinted-btn" data-open-web="${item.id}">${escapeHtml(s.previewMode)}</button>` : ""}
                  ${
                    thumbSrc
                      ? `<a class="tinted-btn" href="${thumbSrc}" download="rayanexo-${item.id}.jpg">${ICONS.download}<span>${escapeHtml(s.downloadPng)}</span></a>`
                      : ""
                  }
                  <button class="tinted-btn danger-btn" data-del-creation="${item.id}">${ICONS.trash}<span>${escapeHtml(s.deleteChat)}</span></button>
                </div>
              </div>`;
              })
              .join("")
      }
    </div>
  `;
  body.querySelectorAll("[data-lib-filter]").forEach((b) => {
    b.onclick = () => {
      state.libraryFilter = b.getAttribute("data-lib-filter");
      renderScreenBody();
    };
  });
  body.querySelectorAll("[data-open-web]").forEach((btn) => {
    btn.onclick = () => {
      const found = state.creations.find((c) => c.id === btn.getAttribute("data-open-web"));
      if (found) {
        const matchingProject = state.websiteProjects.find(
          (p) => (found.title && p.title === found.title) || (found.content && p.html === found.content)
        );
        if (matchingProject) {
          loadWebsiteProject(matchingProject, { switchSection: true });
          return;
        }
        state.webState = {
          projectId: null,
          html: found.content || "",
          title: found.title || "Website",
          mode: "preview",
          viewport: "mobile",
          loading: false,
          useDb: false,
          messages: [
            { role: "user", content: found.prompt || found.title || "Website", ts: Date.now() },
            { role: "model", isEdit: false, siteTitle: found.title || "Website", rawPrompt: "", hasSite: true, useDb: false, ts: Date.now() },
          ],
          steps: [],
          fullscreenOpen: false,
          zoom: 1,
          publishedSiteId: null,
          publishedUrl: "",
          publishing: false,
          userStartedNew: false,
        };
        state.section = "WEBSITE";
        renderAll();
      }
    };
  });
  body.querySelectorAll("[data-del-creation]").forEach((btn) => {
    btn.onclick = async () => {
      await deleteDoc(doc(state.db, "users", state.user.uid, "creations", btn.getAttribute("data-del-creation")));
    };
  });
}

function renderUpgradeSection(body) {
  const s = t();
  const bs = effectiveBillingSettings();
  const activePlan = state.userProfile?.plan || "free";
  const hundredUsdIqd = formatIqd(100 * bs.iqdPerUsd);

  const cards = [
    { wire: "free", title: s.freePlanTitle, usd: 0, highlight: false },
    { wire: "starter", title: s.starterPlanTitle, usd: bs.starterPriceUsd, highlight: false },
    { wire: "pro", title: s.proPlanTitle, usd: bs.proPriceUsd, highlight: true },
    { wire: "ultra", title: s.ultraPlanTitle, usd: bs.ultraPriceUsd, highlight: false },
    { wire: "business", title: s.businessPlanTitle, usd: bs.businessPriceUsd, highlight: false },
  ];

  body.innerHTML = `
    <div class="center-column">
      <div class="apple-card" style="background:var(--secondary-container)">
        <strong>${escapeHtml(s.exchangeRateNote.replace("%s", hundredUsdIqd))}</strong>
      </div>

      ${cards
        .map((c) => {
          const spec = planSpec(c.wire);
          const iqd = c.usd * bs.iqdPerUsd;
          const isCurrent = activePlan === c.wire;
          const cta = !state.user && c.wire !== "free" ? s.signInToBuy : isCurrent ? s.currentPlanBadge : s.choosePlan;
          return `
            <div class="apple-card ${c.highlight ? "highlight" : ""}">
              <div class="row-between">
                <h3>${escapeHtml(c.title)}</h3>
                ${isCurrent ? `<span class="upgrade-pill">${escapeHtml(s.currentPlanBadge)}</span>` : ""}
              </div>
              <div class="row-between">
                <div><strong style="font-size:1.75rem">$${c.usd}</strong> <span style="color:var(--text-muted)">${escapeHtml(s.perMonth)}</span></div>
                <span class="pill-chip" style="color:var(--primary)">${formatIqd(iqd)} ${escapeHtml(s.iqdCurrency)}</span>
              </div>
              <div class="divider"></div>
              <div style="font-size:0.92rem;display:grid;gap:7px">
                <div class="row-gap"><span style="color:var(--primary);display:inline-flex">${ICONS.check}</span><span>${spec.chatLimit} ${escapeHtml(s.chatCreditsLabel)}</span></div>
                <div class="row-gap"><span style="color:var(--primary);display:inline-flex">${ICONS.check}</span><span>${spec.imageLimit} ${escapeHtml(s.imageCreditsLabel)}</span></div>
                <div class="row-gap"><span style="color:var(--primary);display:inline-flex">${ICONS.check}</span><span>${spec.videoLimit} ${escapeHtml(s.videoCreditsLabel)}</span></div>
              </div>
              ${
                c.wire !== "free" && !isCurrent
                  ? `<button class="${c.highlight ? "primary-btn" : "tinted-btn"}" style="width:100%" data-buy-plan="${c.wire}">${escapeHtml(cta)}</button>`
                  : ""
              }
            </div>`;
        })
        .join("")}

      <div class="apple-card">
        <div class="row-between">
          <h3>${escapeHtml(s.customPlanTitle)}</h3>
          <span class="pill-chip" style="color:var(--primary)">${escapeHtml(s.customPlanPriceLabel)}</span>
        </div>
        <p style="color:var(--text-muted);font-size:0.92rem">${escapeHtml(s.customPlanDesc)}</p>
        <a class="primary-btn" href="${escapeHtml(bs.telegramUrl)}" target="_blank" rel="noopener">${escapeHtml(s.contactSupportAction)}</a>
      </div>

      <div class="apple-card">
        <strong>${escapeHtml(s.contactSupportTitle)}</strong>
        <p style="color:var(--text-muted);font-size:0.92rem">${escapeHtml(s.contactSupportDesc)}</p>
        <div class="grid-2">
          <a class="tinted-btn" href="${escapeHtml(bs.telegramUrl)}" target="_blank" rel="noopener">${escapeHtml(s.chatTelegram)}</a>
          <a class="tinted-btn" href="${escapeHtml(bs.whatsappUrl)}" target="_blank" rel="noopener">${escapeHtml(s.chatWhatsapp)}</a>
        </div>
      </div>

      ${
        state.user && state.userOrders.length
          ? `<div class="section-caption">${escapeHtml(s.myOrdersTitle)}</div>` +
            state.userOrders
              .map((o) => {
                const badgeCls = o.status === "approved" ? "status-approved" : o.status === "rejected" ? "status-rejected" : "status-pending";
                const badgeTxt = o.status === "approved" ? s.statusApproved : o.status === "rejected" ? s.statusRejected : s.statusPending;
                return `
                  <div class="apple-card">
                    <div class="row-between">
                      <div>
                        <strong>${escapeHtml((o.planId || "").toUpperCase())} • ${escapeHtml(o.paymentMethodName || "")}</strong>
                        <div style="color:var(--text-muted);font-size:0.88rem">$${o.amountUsd} USD • ${formatIqd(o.amountIqd)} ${escapeHtml(s.iqdCurrency)}</div>
                      </div>
                      <span class="status-pill ${badgeCls}">${escapeHtml(badgeTxt)}</span>
                    </div>
                    ${o.adminNote ? `<div style="font-size:0.86rem;color:var(--text-muted)">${escapeHtml(o.adminNote)}</div>` : ""}
                  </div>`;
              })
              .join("")
          : ""
      }
    </div>
  `;

  body.querySelectorAll("[data-buy-plan]").forEach((btn) => {
    btn.onclick = () => {
      const planWire = btn.getAttribute("data-buy-plan");
      requireSignedIn(() => openCheckoutModal(planWire));
    };
  });
}

function renderAdminSection(body) {
  const s = t();
  if (!state.isAdmin) {
    state.section = "ASK";
    renderAll();
    return;
  }

  const pendingCount = state.adminOrders.filter((o) => o.status === "pending").length;
  const filtered = state.adminOrderFilter === "all" ? state.adminOrders : state.adminOrders.filter((o) => o.status === state.adminOrderFilter);

  body.innerHTML = `
    <div class="center-column">
      <div class="row-gap">
        <button class="pill-chip ${state.adminTab === "orders" ? "selected" : ""}" id="admTabOrders">${escapeHtml(s.adminOrdersTab)} (${pendingCount})</button>
        <button class="pill-chip ${state.adminTab === "config" ? "selected" : ""}" id="admTabConfig">${escapeHtml(s.adminConfigTab)}</button>
      </div>
      <div id="adminBodySlot" style="display:flex;flex-direction:column;gap:12px"></div>
    </div>
  `;

  document.getElementById("admTabOrders").onclick = () => {
    state.adminTab = "orders";
    renderScreenBody();
  };
  document.getElementById("admTabConfig").onclick = () => {
    state.adminTab = "config";
    renderScreenBody();
  };

  const slot = document.getElementById("adminBodySlot");
  if (state.adminTab === "orders") {
    slot.innerHTML = `
      <div class="chips-strip">
        ${[
          ["pending", s.statusPending],
          ["approved", s.statusApproved],
          ["rejected", s.statusRejected],
          ["all", s.allChatsLabel],
        ]
          .map(([k, lbl]) => `<button class="pill-chip ${state.adminOrderFilter === k ? "selected" : ""}" data-ord-filter="${k}">${escapeHtml(lbl)}</button>`)
          .join("")}
      </div>
      ${
        filtered.length === 0
          ? `<div class="apple-card"><p style="color:var(--text-muted)">${escapeHtml(s.noOrdersYet)}</p></div>`
          : filtered
              .map((o) => {
                const badgeCls = o.status === "approved" ? "status-approved" : o.status === "rejected" ? "status-rejected" : "status-pending";
                const badgeTxt = o.status === "approved" ? s.statusApproved : o.status === "rejected" ? s.statusRejected : s.statusPending;
                return `
                  <div class="apple-card">
                    <div class="row-between">
                      <div>
                        <strong>${escapeHtml(o.userName)}</strong>
                        <div style="font-size:0.84rem;color:var(--text-muted)">${escapeHtml(o.userEmail)}</div>
                      </div>
                      <span class="status-pill ${badgeCls}">${escapeHtml(badgeTxt)}</span>
                    </div>
                    <strong style="color:var(--primary)">${escapeHtml((o.planId || "").toUpperCase())} • $${o.amountUsd} USD • ${formatIqd(o.amountIqd)} ${escapeHtml(s.iqdCurrency)}</strong>
                    <div>${escapeHtml(o.paymentMethodName)}</div>
                    ${o.transferNote ? `<div style="font-size:0.88rem;color:var(--text-muted)">${escapeHtml(o.transferNote)}</div>` : ""}
                    ${o.screenshotBase64 ? `<img class="media-preview" src="data:image/jpeg;base64,${escapeHtml(o.screenshotBase64)}" alt="Receipt"/>` : ""}
                    ${
                      o.status === "pending"
                        ? `<input class="field-input" id="note_${o.id}" placeholder="${escapeHtml(s.transferNoteHint)}" value="${escapeHtml(o.adminNote || "")}"/>
                           <div class="grid-2">
                             <button class="tinted-btn danger-btn" data-reject="${o.id}">${escapeHtml(s.rejectOrder)}</button>
                             <button class="primary-btn" data-approve="${o.id}">${escapeHtml(s.approveOrder)}</button>
                           </div>`
                        : ""
                    }
                  </div>`;
              })
              .join("")
      }
    `;

    slot.querySelectorAll("[data-ord-filter]").forEach((b) => {
      b.onclick = () => {
        state.adminOrderFilter = b.getAttribute("data-ord-filter");
        renderScreenBody();
      };
    });
    slot.querySelectorAll("[data-approve]").forEach((b) => {
      b.onclick = async () => {
        const oid = b.getAttribute("data-approve");
        const order = state.adminOrders.find((x) => x.id === oid);
        if (!order) return;
        const note = document.getElementById(`note_${oid}`)?.value || "";
        const batch = writeBatch(state.db);
        batch.update(doc(state.db, "paymentOrders", order.id), {
          status: "approved",
          adminNote: note,
          reviewedBy: state.user?.email || ADMIN_EMAIL,
          updatedAt: serverTimestamp(),
        });
        batch.update(doc(state.db, "users", order.userId), {
          plan: order.planId,
          updatedAt: serverTimestamp(),
        });
        await batch.commit();
        showToast(s.orderApprovedMsg);
      };
    });
    slot.querySelectorAll("[data-reject]").forEach((b) => {
      b.onclick = async () => {
        const oid = b.getAttribute("data-reject");
        const note = document.getElementById(`note_${oid}`)?.value || "";
        await updateDoc(doc(state.db, "paymentOrders", oid), {
          status: "rejected",
          adminNote: note,
          reviewedBy: state.user?.email || ADMIN_EMAIL,
          updatedAt: serverTimestamp(),
        });
        showToast(s.orderRejectedMsg);
      };
    });
  } else {
    const bs = effectiveBillingSettings();
    slot.innerHTML = `
      <div class="apple-card">
        <strong>${escapeHtml(s.adminConfigTab)}</strong>
        <label>${escapeHtml(s.iqdRateLabel)}<input id="cfgRate" class="field-input" type="number" value="${bs.iqdPerUsd}"/></label>
        <div class="grid-2">
          <label>${escapeHtml(s.starterPriceLabel)}<input id="cfgStarter" class="field-input" type="number" value="${bs.starterPriceUsd}"/></label>
          <label>${escapeHtml(s.proPriceLabel)}<input id="cfgPro" class="field-input" type="number" value="${bs.proPriceUsd}"/></label>
        </div>
        <div class="grid-2">
          <label>${escapeHtml(s.ultraPriceLabel)}<input id="cfgUltra" class="field-input" type="number" value="${bs.ultraPriceUsd}"/></label>
          <label>${escapeHtml(s.businessPriceLabel)}<input id="cfgBusiness" class="field-input" type="number" value="${bs.businessPriceUsd}"/></label>
        </div>
        <label>${escapeHtml(s.chatTelegram)}<input id="cfgTg" class="field-input" value="${escapeHtml(bs.telegramUrl)}"/></label>
        <label>${escapeHtml(s.chatWhatsapp)}<input id="cfgWa" class="field-input" value="${escapeHtml(bs.whatsappUrl)}"/></label>
        <label>${escapeHtml(s.webPortalUrlLabel)}<input id="cfgPortal" class="field-input" placeholder="${escapeHtml(DEFAULT_PORTAL_URL)}" value="${escapeHtml(bs.webPortalUrl || `${window.location.origin}${window.location.pathname}`)}"/></label>
        <button id="saveBillingBtn" class="primary-btn">${escapeHtml(s.saveSettings)}</button>
      </div>
      ${state.paymentConfigs
        .map(
          (m) => `
        <div class="apple-card" data-method-card="${m.id}">
          <div class="row-between">
            <strong>${escapeHtml(m.displayName)}</strong>
            <label class="row-gap"><input type="checkbox" id="m_en_${m.id}" ${m.enabled ? "checked" : ""}/> ${escapeHtml(s.enabledLabel)}</label>
          </div>
          <input class="field-input" id="m_name_${m.id}" placeholder="Name" value="${escapeHtml(m.displayName)}"/>
          <input class="field-input" id="m_accname_${m.id}" placeholder="${escapeHtml(s.accountHolderLabel)}" value="${escapeHtml(m.accountName || "")}"/>
          <input class="field-input" id="m_accnum_${m.id}" placeholder="${escapeHtml(s.accountNumberLabel)}" value="${escapeHtml(m.accountNumber || "")}"/>
          <textarea class="field-input" id="m_inst_${m.id}" rows="2" placeholder="${escapeHtml(s.instructionsLabel)}">${escapeHtml(m.instructions || "")}</textarea>
          <div class="grid-2">
            <label class="tinted-btn">${escapeHtml(s.uploadIcon)}<input type="file" accept="image/*" class="hidden" data-upload-icon="${m.id}"/></label>
            <label class="tinted-btn">${escapeHtml(s.uploadQr)}<input type="file" accept="image/*" class="hidden" data-upload-qr="${m.id}"/></label>
          </div>
          <button class="primary-btn" data-save-method="${m.id}">${escapeHtml(s.saveMethod)}</button>
        </div>`
        )
        .join("")}
    `;

    document.getElementById("saveBillingBtn").onclick = async () => {
      await setDoc(doc(state.db, "appConfig", "billing"), {
        iqdPerUsd: Number(document.getElementById("cfgRate").value) || 1690,
        starterPriceUsd: Number(document.getElementById("cfgStarter").value) || 20,
        proPriceUsd: Number(document.getElementById("cfgPro").value) || 45,
        ultraPriceUsd: Number(document.getElementById("cfgUltra").value) || 99,
        businessPriceUsd: Number(document.getElementById("cfgBusiness").value) || 200,
        telegramUrl: document.getElementById("cfgTg").value.trim(),
        whatsappUrl: document.getElementById("cfgWa").value.trim(),
        webPortalUrl: document.getElementById("cfgPortal").value.trim(),
        updatedAt: serverTimestamp(),
      });
      showToast(s.savedSuccess);
    };

    const tempIcons = {};
    const tempQrs = {};
    slot.querySelectorAll("[data-upload-icon]").forEach((inp) => {
      inp.onchange = async () => {
        const f = inp.files?.[0];
        if (!f) return;
        tempIcons[inp.getAttribute("data-upload-icon")] = await compressImageFileToBase64(f, 256, 120000);
        showToast(s.savedSuccess);
      };
    });
    slot.querySelectorAll("[data-upload-qr]").forEach((inp) => {
      inp.onchange = async () => {
        const f = inp.files?.[0];
        if (!f) return;
        tempQrs[inp.getAttribute("data-upload-qr")] = await compressImageFileToBase64(f, 512, 220000);
        showToast(s.savedSuccess);
      };
    });
    slot.querySelectorAll("[data-save-method]").forEach((btn) => {
      btn.onclick = async () => {
        const id = btn.getAttribute("data-save-method");
        const existing = state.paymentConfigs.find((x) => x.id === id) || {};
        const payload = {
          methodId: id,
          displayName: document.getElementById(`m_name_${id}`).value.trim() || existing.displayName,
          accountName: document.getElementById(`m_accname_${id}`).value.trim(),
          accountNumber: document.getElementById(`m_accnum_${id}`).value.trim(),
          instructions: document.getElementById(`m_inst_${id}`).value.trim(),
          enabled: document.getElementById(`m_en_${id}`).checked,
          sortOrder: existing.sortOrder || 1,
          updatedAt: serverTimestamp(),
        };
        const ic = tempIcons[id] ?? existing.iconBase64;
        const qr = tempQrs[id] ?? existing.qrCodeBase64;
        if (ic) payload.iconBase64 = ic;
        if (qr) payload.qrCodeBase64 = qr;
        await setDoc(doc(state.db, "paymentConfigs", id), payload);
        showToast(s.savedSuccess);
      };
    });
  }
}

function openCheckoutModal(planWire) {
  const s = t();
  const bs = effectiveBillingSettings();
  const usd =
    planWire === "starter"
      ? bs.starterPriceUsd
      : planWire === "pro"
      ? bs.proPriceUsd
      : planWire === "ultra"
      ? bs.ultraPriceUsd
      : bs.businessPriceUsd;
  const iqd = usd * bs.iqdPerUsd;
  const methods = state.paymentConfigs.filter((m) => m.enabled);
  const activeMethods = methods.length ? methods : state.paymentConfigs;

  let selectedId = activeMethods[0]?.id || "fib";
  let screenshotB64 = "";

  const modal = document.getElementById("checkoutModal");
  modal.classList.remove("hidden");

  function draw() {
    const m = activeMethods.find((x) => x.id === selectedId) || activeMethods[0];
    const planLabel =
      planWire === "starter"
        ? s.starterPlanTitle
        : planWire === "pro"
        ? s.proPlanTitle
        : planWire === "ultra"
        ? s.ultraPlanTitle
        : s.businessPlanTitle;
    modal.innerHTML = `
      <div class="modal-sheet">
        <div class="row-between">
          <div>
            <h3>${escapeHtml(planLabel)}</h3>
            <strong style="color:var(--primary)">$${usd} USD • ${formatIqd(iqd)} ${escapeHtml(s.iqdCurrency)}</strong>
          </div>
          <button class="circle-surface-btn" id="chkCloseBtn">${ICONS.close}</button>
        </div>

        <div class="section-caption">${escapeHtml(s.selectPaymentMethod)}</div>
        <div class="chips-strip">
          ${activeMethods
            .map(
              (pm) => `<button class="pill-chip ${pm.id === selectedId ? "selected" : ""}" data-pm="${pm.id}">
                ${pm.iconBase64 ? `<img src="data:image/jpeg;base64,${escapeHtml(pm.iconBase64)}" style="width:18px;height:18px;border-radius:4px;object-fit:cover"/>` : ""}
                ${escapeHtml(pm.displayName)}
              </button>`
            )
            .join("")}
        </div>

        ${
          m
            ? `<div class="apple-card">
                <strong>${escapeHtml(s.bankDetailsTitle)} • ${escapeHtml(m.displayName)}</strong>
                ${m.accountName ? `<div>${escapeHtml(s.accountHolderLabel)}: ${escapeHtml(m.accountName)}</div>` : ""}
                ${
                  m.accountNumber
                    ? `<div class="row-between" style="background:var(--surface-variant);padding:10px 12px;border-radius:12px">
                        <strong>${escapeHtml(m.accountNumber)}</strong>
                        <button class="tinted-btn" id="chkCopyAccBtn">${ICONS.copy}<span>${escapeHtml(s.copyCode)}</span></button>
                       </div>`
                    : ""
                }
                ${m.instructions ? `<div style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(m.instructions)}</div>` : ""}
                ${m.qrCodeBase64 ? `<img src="data:image/jpeg;base64,${escapeHtml(m.qrCodeBase64)}" style="width:160px;height:160px;object-fit:contain;align-self:center;border-radius:14px" alt="QR"/>` : ""}
              </div>`
            : ""
        }

        <label class="tinted-btn" style="width:100%">
          ${ICONS.image}
          <span>${escapeHtml(screenshotB64 ? s.screenshotReady : s.uploadScreenshot)}</span>
          <input type="file" accept="image/*" id="chkReceiptInput" class="hidden"/>
        </label>
        ${screenshotB64 ? `<img class="media-preview" src="data:image/jpeg;base64,${escapeHtml(screenshotB64)}" alt="Receipt"/>` : ""}
        <input class="field-input" id="chkNoteInput" placeholder="${escapeHtml(s.transferNoteHint)}"/>
        <button class="primary-btn" id="chkSubmitBtn" ${!screenshotB64 ? "disabled" : ""}>${escapeHtml(s.submitOrder)}</button>

        <div class="grid-2">
          <a class="tinted-btn" href="${escapeHtml(bs.telegramUrl)}" target="_blank" rel="noopener">${escapeHtml(s.chatTelegram)}</a>
          <a class="tinted-btn" href="${escapeHtml(bs.whatsappUrl)}" target="_blank" rel="noopener">${escapeHtml(s.chatWhatsapp)}</a>
        </div>
      </div>
    `;

    document.getElementById("chkCloseBtn").onclick = () => modal.classList.add("hidden");
    modal.querySelectorAll("[data-pm]").forEach((b) => {
      b.onclick = () => {
        selectedId = b.getAttribute("data-pm");
        draw();
      };
    });
    const copyBtn = document.getElementById("chkCopyAccBtn");
    if (copyBtn && m?.accountNumber) {
      copyBtn.onclick = () => {
        navigator.clipboard?.writeText(m.accountNumber);
        showToast(s.copied);
      };
    }
    document.getElementById("chkReceiptInput").onchange = async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      screenshotB64 = await compressImageFileToBase64(f);
      draw();
    };
    document.getElementById("chkSubmitBtn").onclick = async () => {
      if (!m || !screenshotB64 || !state.user) return;
      const note = document.getElementById("chkNoteInput").value.trim();
      await addDoc(collection(state.db, "paymentOrders"), {
        userId: state.user.uid,
        userName: state.userProfile?.name || state.user.displayName || "Creator",
        userEmail: state.userProfile?.email || state.user.email || "",
        planId: planWire,
        amountUsd: usd,
        amountIqd: iqd,
        paymentMethodId: m.id,
        paymentMethodName: m.displayName,
        screenshotBase64: screenshotB64,
        transferNote: note,
        status: "pending",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      modal.classList.add("hidden");
      showToast(s.orderSubmittedMsg);
    };
  }
  draw();
}

function openSignInModal() {
  const s = t();
  const modal = document.getElementById("signInModal");
  modal.classList.remove("hidden");

  let showEmail = false;
  let isRegister = false;
  let errorMsg = "";

  function draw() {
    modal.innerHTML = `
      <div class="modal-sheet" style="text-align:center">
        <div class="logo-box" style="align-self:center"><img src="./logo.svg" alt="Rayanexo"/></div>
        <h2>${escapeHtml(s.signInPromptTitle)}</h2>
        <p style="color:var(--text-muted);font-size:0.92rem">${escapeHtml(s.signInPromptBody)}</p>
        ${errorMsg ? `<div class="apple-card" style="background:var(--error-container);color:var(--error);font-size:0.86rem">${escapeHtml(errorMsg)}</div>` : ""}

        <button id="authGoogleBtn" class="primary-btn">${escapeHtml(s.signInWithGoogle)}</button>

        <div class="oauth-row">
          <button class="oauth-chip" data-oauth="github.com">GitHub</button>
          <button class="oauth-chip" data-oauth="microsoft.com">Microsoft</button>
          <button class="oauth-chip" data-oauth="yahoo.com">Yahoo</button>
        </div>

        <button id="toggleEmailAuthBtn" class="tinted-btn" style="width:100%">${escapeHtml(s.useEmailPassword)}</button>

        ${
          showEmail
            ? `<div class="apple-card" style="text-align:start">
                <div class="grid-2">
                  <button class="pill-chip ${!isRegister ? "selected" : ""}" id="modeSignIn">${escapeHtml(s.signInButton)}</button>
                  <button class="pill-chip ${isRegister ? "selected" : ""}" id="modeCreate">${escapeHtml(s.createAccountButton)}</button>
                </div>
                ${isRegister ? `<input id="emailNameInp" class="field-input" placeholder="${escapeHtml(s.fullName)}"/>` : ""}
                <input id="emailAddrInp" class="field-input" type="email" placeholder="${escapeHtml(s.emailAddress)}"/>
                <input id="emailPassInp" class="field-input" type="password" placeholder="${escapeHtml(s.password)}"/>
                ${!isRegister ? `<button id="forgotPassBtn" style="align-self:flex-end;color:var(--primary);font-size:0.86rem">${escapeHtml(s.forgotPassword)}</button>` : ""}
                <button id="emailAuthSubmitBtn" class="primary-btn">${escapeHtml(isRegister ? s.createAccountButton : s.signInButton)}</button>
              </div>`
            : ""
        }

        <button id="signInCancelBtn" style="color:var(--text-muted);padding:8px">${escapeHtml(s.signInLater)}</button>
      </div>
    `;

    const finishSuccess = () => {
      modal.classList.add("hidden");
      const act = state.pendingAuthAction;
      state.pendingAuthAction = null;
      if (act) act();
    };

    document.getElementById("signInCancelBtn").onclick = () => {
      modal.classList.add("hidden");
      state.pendingAuthAction = null;
    };

    document.getElementById("authGoogleBtn").onclick = async () => {
      try {
        await signInWithPopup(state.auth, new GoogleAuthProvider());
        finishSuccess();
      } catch (e) {
        errorMsg = formatAuthError(e);
        draw();
      }
    };

    modal.querySelectorAll("[data-oauth]").forEach((btn) => {
      btn.onclick = async () => {
        const pid = btn.getAttribute("data-oauth");
        try {
          const provider = pid === "github.com" ? new GithubAuthProvider() : new OAuthProvider(pid);
          await signInWithPopup(state.auth, provider);
          finishSuccess();
        } catch (e) {
          errorMsg = formatAuthError(e);
          draw();
        }
      };
    });

    document.getElementById("toggleEmailAuthBtn").onclick = () => {
      showEmail = !showEmail;
      draw();
    };

    if (showEmail) {
      document.getElementById("modeSignIn").onclick = () => {
        isRegister = false;
        draw();
      };
      document.getElementById("modeCreate").onclick = () => {
        isRegister = true;
        draw();
      };
      const forgot = document.getElementById("forgotPassBtn");
      if (forgot) {
        forgot.onclick = async () => {
          try {
            const em = document.getElementById("emailAddrInp").value.trim();
            await sendPasswordResetEmail(state.auth, em);
            showToast(s.resetEmailSent);
          } catch (e) {
            errorMsg = formatAuthError(e);
            draw();
          }
        };
      }
      document.getElementById("emailAuthSubmitBtn").onclick = async () => {
        const em = document.getElementById("emailAddrInp").value.trim();
        const pw = document.getElementById("emailPassInp").value;
        try {
          if (isRegister) {
            const nm = document.getElementById("emailNameInp").value.trim();
            const res = await createUserWithEmailAndPassword(state.auth, em, pw);
            if (nm) await updateProfile(res.user, { displayName: nm });
          } else {
            await signInWithEmailAndPassword(state.auth, em, pw);
          }
          finishSuccess();
        } catch (e) {
          errorMsg = formatAuthError(e);
          draw();
        }
      };
    }
  }
  draw();
}

function creditBarRow(label, used, limitVal) {
  const rem = Math.max(0, limitVal - used);
  const pct = limitVal > 0 ? Math.min(100, Math.round((rem / limitVal) * 100)) : 0;
  return `
    <div class="credit-row">
      <div class="row-between" style="font-size:0.86rem">
        <span style="color:var(--text-muted)">${escapeHtml(label)}</span>
        <strong dir="ltr">${rem} / ${limitVal}</strong>
      </div>
      <div class="credit-track"><div class="credit-fill" style="width:${pct}%"></div></div>
    </div>
  `;
}

function openSettingsModal() {
  const s = t();
  const usage = usageForToday();
  const modal = document.getElementById("settingsModal");
  modal.classList.remove("hidden");

  modal.innerHTML = `
    <div class="modal-sheet">
      <div class="row-between">
        <h3>${escapeHtml(s.settingsTitle)}</h3>
        <button class="circle-surface-btn" id="setCloseBtn" aria-label="Close">${ICONS.close}</button>
      </div>

      ${
        state.user
          ? `<div class="apple-card">
              <div class="row-between">
                <strong>${escapeHtml(s.dailyCreditsTitle)}</strong>
                <span class="upgrade-pill">${escapeHtml(usage.plan.toUpperCase())}</span>
              </div>
              ${creditBarRow(s.chatCreditsLabel, usage.chatUsed, usage.chatLimit)}
              ${creditBarRow(s.imageCreditsLabel, usage.imageUsed, usage.imageLimit)}
              ${creditBarRow(s.videoCreditsLabel, usage.videoUsed, usage.videoLimit)}
              <div class="grid-2" style="padding-top:4px">
                <button class="tinted-btn" id="setOpenUpgradeBtn">${ICONS.crown}<span>${escapeHtml(s.upgradePageTitle)}</span></button>
                ${
                  state.isAdmin
                    ? `<button class="primary-btn" id="setOpenAdminBtn" style="min-height:42px">${ICONS.shield}<span>${escapeHtml(s.adminPanelTitle)}</span></button>`
                    : `<div></div>`
                }
              </div>
             </div>`
          : ""
      }

      <div class="apple-card">
        <strong>${escapeHtml(s.languageSetting)}</strong>
        <div class="chips-strip" style="padding-bottom:2px">
          ${APP_LANGUAGES.map((l) => `<button class="pill-chip ${state.lang === l.code ? "selected" : ""}" data-lang="${l.code}">${escapeHtml(l.label)}</button>`).join("")}
        </div>
        <strong>${escapeHtml(s.themeSetting)}</strong>
        <div class="grid-2">
          <button class="pill-chip ${state.theme === "dark" ? "selected" : ""}" style="justify-content:center" data-theme-pick="dark">${escapeHtml(s.themeDark)}</button>
          <button class="pill-chip ${state.theme === "light" ? "selected" : ""}" style="justify-content:center" data-theme-pick="light">${escapeHtml(s.themeLight)}</button>
        </div>
      </div>

      ${
        state.user
          ? `<div class="apple-card">
              <div class="row-gap">
                <span class="avatar-circle">${
                  state.user.photoURL
                    ? `<img src="${escapeHtml(state.user.photoURL)}" alt="User"/>`
                    : escapeHtml((state.userProfile?.name?.[0] || "R").toUpperCase())
                }</span>
                <div style="min-width:0">
                  <div><strong>${escapeHtml(state.userProfile?.name || state.user.displayName || "Creator")}</strong></div>
                  <div style="color:var(--text-muted);font-size:0.86rem;overflow:hidden;text-overflow:ellipsis">${escapeHtml(state.user.email || "")}</div>
                </div>
              </div>
              <button class="tinted-btn danger-btn" style="width:100%" id="setSignOutBtn">${escapeHtml(s.signOut)}</button>
             </div>`
          : ""
      }
    </div>
  `;

  document.getElementById("setCloseBtn").onclick = () => modal.classList.add("hidden");
  document.getElementById("setOpenUpgradeBtn")?.addEventListener("click", () => {
    modal.classList.add("hidden");
    state.section = "UPGRADE";
    renderAll();
  });
  document.getElementById("setOpenAdminBtn")?.addEventListener("click", () => {
    modal.classList.add("hidden");
    state.section = "ADMIN";
    renderAll();
  });
  modal.querySelectorAll("[data-lang]").forEach((btn) => {
    btn.onclick = async () => {
      state.localPrefSyncUntil = Date.now() + 4500;
      state.lang = btn.getAttribute("data-lang");
      localStorage.setItem("pref_lang", state.lang);
      applyLocaleAndTheme();
      openSettingsModal();
      renderAll();
      if (state.user && state.db) {
        await updateDoc(doc(state.db, "users", state.user.uid), {
          preferredLanguage: state.lang,
          updatedAt: serverTimestamp(),
        });
      }
    };
  });
  modal.querySelectorAll("[data-theme-pick]").forEach((btn) => {
    btn.onclick = async () => {
      state.localPrefSyncUntil = Date.now() + 4500;
      state.theme = btn.getAttribute("data-theme-pick");
      localStorage.setItem("pref_theme", state.theme);
      applyLocaleAndTheme();
      openSettingsModal();
      if (state.user && state.db) {
        await updateDoc(doc(state.db, "users", state.user.uid), {
          preferredTheme: state.theme,
          updatedAt: serverTimestamp(),
        });
      }
    };
  });
  const outBtn = document.getElementById("setSignOutBtn");
  if (outBtn) {
    outBtn.onclick = async () => {
      await signOut(state.auth);
      modal.classList.add("hidden");
      renderAll();
    };
  }
}

function openFirebaseSetupModal() {
  const s = t();
  const current = loadEffectiveFirebaseConfig();
  const modal = document.getElementById("firebaseSetupModal");
  modal.classList.remove("hidden");
  modal.innerHTML = `
    <div class="modal-sheet">
      <div class="row-between">
        <h3>${escapeHtml(s.firebaseSetupTitle)}</h3>
        <button class="circle-surface-btn" id="fbCloseBtn">${ICONS.close}</button>
      </div>
      <p style="color:var(--text-muted);font-size:0.88rem">${escapeHtml(s.firebaseSetupDesc)}</p>
      <input id="fbApiKeyInp" class="field-input" value="" autocomplete="off" placeholder="Web apiKey (from Firebase Console)"/>
      <input id="fbAppIdInp" class="field-input" value="" autocomplete="off" placeholder="Web appId (e.g. 1:197618615495:web:...)"/>
      <button id="fbSaveConfigBtn" class="primary-btn">${escapeHtml(s.saveSettings)}</button>
    </div>
  `;
  document.getElementById("fbCloseBtn").onclick = () => modal.classList.add("hidden");
  document.getElementById("fbSaveConfigBtn").onclick = () => {
    const key = document.getElementById("fbApiKeyInp").value.trim();
    const appId = document.getElementById("fbAppIdInp").value.trim();
    if (!key || !appId) return;
    saveLocalFirebaseWebConfig(key, appId, current.appCheckDebugToken || "");
    location.reload();
  };
}

function renderAll() {
  renderSidebar();
  renderTopbar();
  renderScreenBody();
}

// Wire static drawer chrome
document.getElementById("drawerBackdrop").onclick = closeMobileDrawer;
document.getElementById("drawerCloseBtn").onclick = closeMobileDrawer;
document.getElementById("drawerSearchToggle").onclick = () => {
  document.getElementById("drawerSearchInput").classList.toggle("hidden");
};
document.getElementById("drawerSearchInput").oninput = (e) => {
  state.searchQuery = e.target.value;
  renderSidebar();
};
document.getElementById("drawerUpgradeBtn").onclick = () => {
  state.section = "UPGRADE";
  closeMobileDrawer();
  renderAll();
};
document.getElementById("drawerSettingsBtn").onclick = () => {
  closeMobileDrawer();
  openSettingsModal();
};
document.getElementById("drawerUserBtn").onclick = () => {
  closeMobileDrawer();
  if (state.user) openSettingsModal();
  else requireSignedIn(() => openSettingsModal());
};

applyLocaleAndTheme();
renderAll();
initFirebase();
