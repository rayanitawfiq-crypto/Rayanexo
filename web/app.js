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

const PLANS = {
  free: { wire: "free", chatLimit: 20, imageLimit: 3, videoLimit: 50, defaultUsd: 0 },
  pro: { wire: "pro", chatLimit: 250, imageLimit: 35, videoLimit: 350, defaultUsd: 20 },
  ultra: { wire: "ultra", chatLimit: 2000, imageLimit: 200, videoLimit: 2000, defaultUsd: 100 },
};

const MODEL_OPTIONS = [
  { id: "gemini-4-hydrogen", label: "Pro Chat", tag: "Flagship" },
  { id: "gemini-3.8-flash", label: "Balanced Chat", tag: "Balanced" },
  { id: "gemini-3.5-flash-lite", label: "Fast Chat", tag: "Instant" },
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
  selectedChatId: null,
  chats: [],
  messages: [],
  streamingText: null,
  isSending: false,
  attachedImage: null,
  attachedFile: null,
  creations: [],
  paymentConfigs: [...DEFAULT_PAYMENT_METHODS],
  billingSettings: {
    iqdPerUsd: 1690,
    proPriceUsd: 20,
    ultraPriceUsd: 100,
    telegramUrl: "https://t.me/rayanexo_support",
    whatsappUrl: "https://wa.me/9647500000000",
  },
  userOrders: [],
  adminOrders: [],
  adminTab: "orders",
  adminOrderFilter: "pending",
  libraryFilter: "all",
  webState: { html: "", mode: "preview", viewport: "mobile", loading: false },
  imageState: { ratio: "1:1", style: "Photorealistic", items: [], loading: false },
  videoState: { duration: "10s", ratio: "16:9", style: "Cinematic", items: [], loading: false },
  searchQuery: "",
  pendingAuthAction: null,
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
  toastTimer = setTimeout(() => el.classList.add("hidden"), 3500);
}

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

async function initFirebase() {
  const { config, recaptchaKey, isConfigured } = loadEffectiveFirebaseConfig();
  if (!isConfigured) {
    state.firebaseReady = false;
    return;
  }

  try {
    state.app = initializeApp(config);
    state.auth = getAuth(state.app);
    state.db = getFirestore(state.app, FIRESTORE_DATABASE_ID);
    state.firebaseReady = true;

    if (recaptchaKey) {
      try {
        const acMod = await import("https://www.gstatic.com/firebasejs/11.10.0/firebase-app-check.js");
        acMod.initializeAppCheck(state.app, {
          provider: new acMod.ReCaptchaV3Provider(recaptchaKey),
          isTokenAutoRefreshEnabled: true,
        });
      } catch (e) {
        console.warn("App Check Web optional init skipped:", e?.message || e);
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
        state.userOrders = [];
        state.adminOrders = [];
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
    if (state.userProfile?.preferredLanguage && state.userProfile.preferredLanguage !== state.lang) {
      state.lang = state.userProfile.preferredLanguage;
      localStorage.setItem("pref_lang", state.lang);
    }
    if (state.userProfile?.preferredTheme && state.userProfile.preferredTheme !== state.theme) {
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

async function sendChatPrompt(text) {
  const prompt = text.trim();
  if (!prompt || state.isSending) return;
  if (!state.ai || !state.aiMod) {
    showToast(t().aiUnavailableWebNote);
    return;
  }

  const attachedImg = state.attachedImage;
  const attachedFile = state.attachedFile;
  state.attachedImage = null;
  state.attachedFile = null;
  state.isSending = true;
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

    const history = state.messages.slice(-14).map((m) => ({
      role: m.role === "model" ? "model" : "user",
      parts: [{ text: m.content || "" }],
    }));

    const parts = [];
    if (attachedImg) {
      parts.push({ inlineData: { data: attachedImg.base64, mimeType: "image/jpeg" } });
    }
    parts.push({ text: combinedText });

    const runStream = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        systemInstruction:
          "You are Rayanexo AI, an expert multilingual assistant supporting English, Kurdish, and Arabic. Reply cleanly in Markdown matching the user's language and present yourself as Rayanexo.",
      });
      const chat = model.startChat({ history });
      const stream = await chat.sendMessageStream(parts);
      let reply = "";
      for await (const chunk of stream.stream) {
        reply += chunk.text();
        state.streamingText = reply;
        renderScreenBody();
      }
      return reply;
    };

    let reply = "";
    try {
      reply = await runStream(state.selectedModel);
    } catch (primaryErr) {
      if (state.selectedModel !== "gemini-3.5-flash-lite") {
        reply = await runStream("gemini-3.5-flash-lite");
      } else {
        throw primaryErr;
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
        messageCount: (state.messages.length || 0) + 2,
        updatedAt: serverTimestamp(),
      });
      if (isFirstTurn) {
        generateAutoChatTitle(chatId, prompt, reply);
      }
    }
  } catch (err) {
    showToast(err?.message || "Failed to send message");
  } finally {
    state.streamingText = null;
    state.isSending = false;
    renderScreenBody();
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

    await addDoc(collection(state.db, "users", state.user.uid, "creations"), {
      userId: state.user.uid,
      kind: "image",
      title: clean.slice(0, 60),
      prompt: clean,
      style: state.imageState.style,
      aspectRatio: state.imageState.ratio,
      content: `${state.imageState.style} • ${state.imageState.ratio}`,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast(t().savedToLibrary);
  } catch (e) {
    showToast(e?.message || "Image generation failed");
  } finally {
    state.imageState.loading = false;
    renderScreenBody();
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
  renderScreenBody();
  try {
    const cost = videoCostFor(state.videoState.duration);
    await consumeCredit("video", cost);

    const runPlan = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        generationConfig: { responseMimeType: "application/json" },
      });
      const res = await model.generateContent(
        `Create a JSON storyboard for a ${state.videoState.duration} ${state.videoState.ratio} ${state.videoState.style} 720p HD video about: ${clean}. JSON shape: {"title":"...","veoPrompt":"...","visualMood":"...","scenes":[{"timeRange":"0s-3s","visualDescription":"...","cameraMovement":"...","audioCue":"..."}]}`
      );
      return JSON.parse(res.response.text());
    };

    let plan;
    try {
      plan = await runPlan("gemini-4-hydrogen");
    } catch {
      plan = await runPlan("gemini-3.5-flash-lite");
    }

    let keyframeUrl = null;
    try {
      const imgModel = state.aiMod.getGenerativeModel(state.ai, {
        model: "gemini-nano-banana-2.1",
        generationConfig: { responseModalities: ["IMAGE"] },
      });
      const kRes = await imgModel.generateContent(`${plan.veoPrompt || clean}, 720p cinematic keyframe`);
      const kPart = (kRes?.response?.candidates?.[0]?.content?.parts || []).find((p) => p.inlineData?.data);
      if (kPart) keyframeUrl = `data:${kPart.inlineData.mimeType || "image/png"};base64,${kPart.inlineData.data}`;
    } catch {}

    state.videoState.items.push({
      id: Date.now().toString(36),
      prompt: clean,
      duration: state.videoState.duration,
      ratio: state.videoState.ratio,
      style: state.videoState.style,
      plan,
      keyframeUrl,
    });

    await addDoc(collection(state.db, "users", state.user.uid, "creations"), {
      userId: state.user.uid,
      kind: "video",
      title: plan.title || clean.slice(0, 60),
      prompt: clean,
      duration: state.videoState.duration,
      aspectRatio: state.videoState.ratio,
      style: state.videoState.style,
      content: plan.veoPrompt || clean,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast(t().savedToLibrary);
  } catch (e) {
    showToast(e?.message || "Video generation failed");
  } finally {
    state.videoState.loading = false;
    renderScreenBody();
  }
}

async function generateWebsite(prompt, isEdit) {
  const clean = prompt.trim();
  if (!clean || state.webState.loading) return;
  if (!state.ai || !state.aiMod) {
    showToast(t().aiUnavailableWebNote);
    return;
  }
  state.webState.loading = true;
  renderScreenBody();
  try {
    await consumeCredit("chat", 1);
    const fullPrompt = isEdit && state.webState.html
      ? `Modify this HTML website according to: ${clean}\n\n${state.webState.html}`
      : `Create a responsive single-file HTML5 website for: ${clean}`;

    const streamSite = async (modelName) => {
      const model = state.aiMod.getGenerativeModel(state.ai, {
        model: modelName,
        systemInstruction: "Output ONLY a valid complete self-contained single-file HTML5 document without markdown fences.",
      });
      const res = await model.generateContentStream(fullPrompt);
      let html = "";
      for await (const ch of res.stream) {
        html += ch.text();
        state.webState.html = html.replace(/^```html?\s*/i, "").replace(/```$/i, "").trim();
        renderScreenBody();
      }
    };

    try {
      await streamSite("gemini-4-hydrogen");
    } catch {
      await streamSite("gemini-3.5-flash-lite");
    }
  } catch (e) {
    showToast(e?.message || "Website build failed");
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
    { id: "NEW_CHAT", label: s.newChat, active: state.section === "ASK" && !state.selectedChatId },
    { id: "LIBRARY", label: s.tabLibrary, active: state.section === "LIBRARY" },
    { id: "IMAGES", label: s.tabImage, active: state.section === "IMAGES" },
    { id: "VIDEOS", label: s.tabVideo, active: state.section === "VIDEOS" },
    { id: "WEBSITE", label: s.tabWeb, active: state.section === "WEBSITE" },
    { id: "UPGRADE", label: s.upgradePageTitle, active: state.section === "UPGRADE" },
  ];
  if (state.isAdmin) {
    navItems.push({ id: "ADMIN", label: s.adminPanelTitle, active: state.section === "ADMIN" });
  }

  navEl.innerHTML = navItems
    .map(
      (item) => `<button class="nav-row ${item.active ? "active" : ""}" data-nav="${item.id}">${escapeHtml(item.label)}</button>`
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
        <button class="icon-btn" data-ren-chat="${c.id}" title="${escapeHtml(s.renameChat)}" style="width:26px;height:26px;font-size:0.78rem">✎</button>
        <button class="icon-btn" data-del-chat="${c.id}" title="${escapeHtml(s.deleteChat)}" style="width:26px;height:26px;">×</button>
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
      <button id="topMenuBtn" class="circle-surface-btn mobile-menu-btn" aria-label="Menu">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 9h16M4 15h16"/></svg>
      </button>
      ${
        isAsk
          ? `<select id="modelSelect" class="mode-select-btn" aria-label="Chat Mode">
              ${MODEL_OPTIONS.map((m) => `<option value="${m.id}" ${m.id === state.selectedModel ? "selected" : ""}>${escapeHtml(m.label)}</option>`).join("")}
             </select>`
          : `<strong style="font-size:1.15rem">${escapeHtml(pageTitles[state.section] || s.brandName)}</strong>`
      }
    </div>
    <div class="topbar-right">
      ${!state.firebaseReady ? `<button id="topFirebaseSetupBtn" class="tinted-btn">Firebase Setup</button>` : ""}
      ${creditChip}
      ${isAsk ? `<button id="topNewChatBtn" class="circle-surface-btn" title="${escapeHtml(s.newChat)}">+</button>` : ""}
      <button id="topUpgradeBtn" class="upgrade-pill">${escapeHtml(s.upgradeBadge)}</button>
      <button id="topAvatarBtn" class="circle-surface-btn" title="${escapeHtml(s.settingsTitle)}">
        ${
          state.user?.photoURL
            ? `<img src="${escapeHtml(state.user.photoURL)}" style="width:100%;height:100%;border-radius:999px;object-fit:cover" alt="Profile"/>`
            : `<span>${escapeHtml((state.userProfile?.name?.[0] || "👤").toUpperCase())}</span>`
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
  const newChatBtn = document.getElementById("topNewChatBtn");
  if (newChatBtn) newChatBtn.onclick = () => selectChatSession(null);
  const setupBtn = document.getElementById("topFirebaseSetupBtn");
  if (setupBtn) setupBtn.onclick = openFirebaseSetupModal;
  const modelSel = document.getElementById("modelSelect");
  if (modelSel) {
    modelSel.onchange = (e) => {
      state.selectedModel = e.target.value;
    };
  }
}

function renderScreenBody() {
  const s = t();
  const body = document.getElementById("screenBody");
  const composer = document.getElementById("composerContainer");
  composer.classList.add("hidden");

  if (state.section === "ASK") {
    composer.classList.remove("hidden");
    renderAskComposer();
    if (!state.messages.length && state.streamingText === null) {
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
              .map((p) => `<button class="suggestion-row" data-suggest="${escapeHtml(p)}">✦ <span>${escapeHtml(p)}</span></button>`)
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
      body.innerHTML = `
        <div class="chat-messages" id="chatMessagesScroll">
          ${state.messages
            .map((m) =>
              m.role === "user"
                ? `<div class="bubble-user-row"><div class="bubble-user">${escapeHtml(m.content)}</div></div>`
                : `<div class="bubble-model">${renderMarkdown(m.content)}</div>`
            )
            .join("")}
          ${state.streamingText !== null ? `<div class="bubble-model">${state.streamingText ? renderMarkdown(state.streamingText) : "..."}</div>` : ""}
        </div>
      `;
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
      ${state.attachedImage ? `<span class="pill-chip selected">🖼 <button id="clearImgAtt">×</button></span>` : ""}
      ${state.attachedFile ? `<span class="pill-chip selected">📄 ${escapeHtml(state.attachedFile.name)} <button id="clearFileAtt">×</button></span>` : ""}
    </div>
  `;
  c.innerHTML = `
    ${state.attachedImage || state.attachedFile ? chipHtml : ""}
    <div class="composer-pill">
      <label class="icon-btn" title="${escapeHtml(s.attachPhoto)}" style="cursor:pointer">
        🖼
        <input type="file" accept="image/*" id="askAttachImg" class="hidden"/>
      </label>
      <label class="icon-btn" title="${escapeHtml(s.attachFile)}" style="cursor:pointer">
        📎
        <input type="file" accept=".txt,.md,.json,.csv,.html,.kt,.js,.py" id="askAttachFile" class="hidden"/>
      </label>
      <input id="askPromptInput" class="composer-input" type="text" placeholder="${escapeHtml(s.askPlaceholder)}" />
      <button id="askSendBtn" class="send-circle" aria-label="Send">↑</button>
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
    btn.classList.toggle("ready", inp.value.trim().length > 0);
  };
  const submit = () => {
    const txt = inp.value.trim();
    if (!txt) return;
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
    <div class="center-column">
      <div class="chips-strip">
        ${ratios.map((r) => `<button class="pill-chip ${state.imageState.ratio === r ? "selected" : ""}" data-iratio="${r}">${r}</button>`).join("")}
        ${styles.map((st) => `<button class="pill-chip ${state.imageState.style === st ? "selected" : ""}" data-istyle="${escapeHtml(st)}">${escapeHtml(st)}</button>`).join("")}
      </div>

      ${state.imageState.items
        .map(
          (item) => `
          <div class="apple-card">
            <div class="row-between">
              <strong>${escapeHtml(item.prompt)}</strong>
              <span class="pill-chip">${escapeHtml(item.ratio)} • ${escapeHtml(item.style)}</span>
            </div>
            <img class="media-preview" src="${item.dataUrl}" alt="${escapeHtml(item.prompt)}" style="max-height:480px;object-fit:contain"/>
            <a class="tinted-btn" href="${item.dataUrl}" download="rayanexo-${item.id}.png">${escapeHtml(s.downloadPng)}</a>
          </div>`
        )
        .join("")}

      <div class="apple-card">
        <textarea id="imgPromptInput" class="field-input" rows="3" placeholder="${escapeHtml(s.imagePromptHint)}"></textarea>
        <button id="imgGenBtn" class="primary-btn" ${state.imageState.loading ? "disabled" : ""}>
          ${state.imageState.loading ? escapeHtml(s.generatingLabel) : escapeHtml(s.tabImage)}
        </button>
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
  document.getElementById("imgGenBtn").onclick = () => {
    const val = document.getElementById("imgPromptInput").value;
    requireSignedIn(() => generateImageWeb(val));
  };
}

function renderVideosSection(body) {
  const s = t();
  const durations = ["5s", "10s", "15s"];
  const ratios = ["16:9", "9:16", "1:1"];
  const styles = ["Cinematic", "Anime", "3D Render", "Documentary"];

  body.innerHTML = `
    <div class="center-column">
      <div class="apple-card" style="background:var(--secondary-container)">
        <strong style="font-size:0.9rem">${escapeHtml(s.storyboardCostNote)}</strong>
      </div>
      <div class="chips-strip">
        ${durations.map((d) => `<button class="pill-chip ${state.videoState.duration === d ? "selected" : ""}" data-vdur="${d}">${d} • ${videoCostFor(d)}cr</button>`).join("")}
        ${ratios.map((r) => `<button class="pill-chip ${state.videoState.ratio === r ? "selected" : ""}" data-vratio="${r}">${r}</button>`).join("")}
        ${styles.map((st) => `<button class="pill-chip ${state.videoState.style === st ? "selected" : ""}" data-vstyle="${escapeHtml(st)}">${escapeHtml(st)}</button>`).join("")}
      </div>

      ${state.videoState.items
        .map(
          (item) => `
          <div class="apple-card">
            <strong>${escapeHtml(item.plan.title || item.prompt)}</strong>
            <div style="color:var(--primary);font-size:0.86rem">720p HD • ${escapeHtml(item.duration)} • ${escapeHtml(item.ratio)} • ${escapeHtml(item.plan.visualMood || item.style)}</div>
            ${item.keyframeUrl ? `<img class="media-preview" src="${item.keyframeUrl}" alt="Keyframe"/>` : ""}
            <div style="background:var(--surface-variant);padding:12px;border-radius:14px;font-size:0.9rem">${escapeHtml(item.plan.veoPrompt || "")}</div>
            <button class="tinted-btn" data-copy-veo="${item.id}">${escapeHtml(s.copyPromptLabel)}</button>
            ${(item.plan.scenes || [])
              .map(
                (sc, idx) => `
                <div style="background:var(--surface-variant);padding:10px;border-radius:12px;font-size:0.88rem">
                  <strong style="color:var(--primary)">Scene ${idx + 1} (${escapeHtml(sc.timeRange)})</strong>
                  <div>${escapeHtml(sc.visualDescription)}</div>
                  <div style="color:var(--text-muted);font-size:0.82rem">${escapeHtml(sc.cameraMovement)} • ${escapeHtml(sc.audioCue)}</div>
                </div>`
              )
              .join("")}
          </div>`
        )
        .join("")}

      <div class="apple-card">
        <textarea id="vidPromptInput" class="field-input" rows="3" placeholder="${escapeHtml(s.videoPromptHint)}"></textarea>
        <button id="vidGenBtn" class="primary-btn" ${state.videoState.loading ? "disabled" : ""}>
          ${state.videoState.loading ? escapeHtml(s.generatingLabel) : escapeHtml(s.tabVideo)}
        </button>
      </div>
    </div>
  `;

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
  body.querySelectorAll("[data-copy-veo]").forEach((b) => {
    b.onclick = () => {
      const found = state.videoState.items.find((x) => x.id === b.getAttribute("data-copy-veo"));
      if (found) {
        navigator.clipboard?.writeText(found.plan.veoPrompt || "");
        showToast(s.copied);
      }
    };
  });
  document.getElementById("vidGenBtn").onclick = () => {
    const val = document.getElementById("vidPromptInput").value;
    requireSignedIn(() => generateVideoWeb(val));
  };
}

function renderWebsiteSection(body) {
  const s = t();
  const isMobileVp = state.webState.viewport === "mobile";
  body.innerHTML = `
    <div class="center-column" style="max-width:960px">
      <div class="apple-card">
        <div class="row-between" style="flex-wrap:wrap">
          <div class="row-gap">
            <button class="pill-chip ${state.webState.mode === "preview" ? "selected" : ""}" id="webModePreview">${escapeHtml(s.previewMode)}</button>
            <button class="pill-chip ${state.webState.mode === "code" ? "selected" : ""}" id="webModeCode">${escapeHtml(s.codeMode)}</button>
            ${
              state.webState.mode === "preview"
                ? `<button class="pill-chip" id="webVpToggle">${escapeHtml(isMobileVp ? s.mobileView : s.desktopView)}</button>`
                : ""
            }
          </div>
          ${
            state.webState.html
              ? `<div class="row-gap" style="flex-wrap:wrap">
                  <button class="tinted-btn" id="webCopyBtn">${escapeHtml(s.copyCode)}</button>
                  <button class="tinted-btn" id="webDownloadBtn">${escapeHtml(s.downloadHtml)}</button>
                  <button class="tinted-btn" id="webSaveLibBtn">${escapeHtml(s.saveToLibrary)}</button>
                 </div>`
              : ""
          }
        </div>
        ${
          state.webState.html
            ? state.webState.mode === "preview"
              ? `<iframe class="iframe-preview" style="max-width:${isMobileVp ? "420px" : "100%"};align-self:center" sandbox="allow-scripts" id="webIframe"></iframe>`
              : `<pre style="max-height:50vh;overflow:auto;padding:12px;background:var(--bg);border-radius:14px"><code>${escapeHtml(state.webState.html)}</code></pre>`
            : `<p style="color:var(--text-muted)">${escapeHtml(s.webPromptHint)}</p>`
        }
        <textarea id="webPromptInput" class="field-input" rows="2" placeholder="${escapeHtml(s.webPromptHint)}"></textarea>
        <button id="webGenerateBtn" class="primary-btn" ${state.webState.loading ? "disabled" : ""}>${state.webState.loading ? escapeHtml(s.generatingLabel) : escapeHtml(s.tabWeb)}</button>
      </div>
    </div>
  `;
  const iframe = document.getElementById("webIframe");
  if (iframe) iframe.srcdoc = state.webState.html;

  document.getElementById("webModePreview").onclick = () => {
    state.webState.mode = "preview";
    renderScreenBody();
  };
  document.getElementById("webModeCode").onclick = () => {
    state.webState.mode = "code";
    renderScreenBody();
  };
  document.getElementById("webVpToggle")?.addEventListener("click", () => {
    state.webState.viewport = isMobileVp ? "desktop" : "mobile";
    renderScreenBody();
  });
  document.getElementById("webCopyBtn")?.addEventListener("click", () => {
    navigator.clipboard?.writeText(state.webState.html);
    showToast(s.copied);
  });
  document.getElementById("webGenerateBtn").onclick = () => {
    const p = document.getElementById("webPromptInput").value;
    requireSignedIn(() => generateWebsite(p, Boolean(state.webState.html)));
  };
  document.getElementById("webDownloadBtn")?.addEventListener("click", () => {
    const blob = new Blob([state.webState.html], { type: "text/html" });
    const a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = "rayanexo-site.html";
    a.click();
  });
  document.getElementById("webSaveLibBtn")?.addEventListener("click", () => {
    requireSignedIn(async () => {
      await addDoc(collection(state.db, "users", state.user.uid, "creations"), {
        userId: state.user.uid,
        kind: "website",
        title: "Website",
        prompt: document.getElementById("webPromptInput").value || "Website",
        content: state.webState.html,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      showToast(s.savedToLibrary);
    });
  });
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
              .map(
                (item) => `
              <div class="apple-card">
                <div class="row-between">
                  <strong>${escapeHtml(item.title || item.kind)}</strong>
                  <span class="pill-chip">${escapeHtml(item.kind)}</span>
                </div>
                <p style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(item.prompt)}</p>
                <div class="row-gap">
                  ${item.kind === "website" ? `<button class="tinted-btn" data-open-web="${item.id}">${escapeHtml(s.previewMode)}</button>` : ""}
                  <button class="tinted-btn danger-btn" data-del-creation="${item.id}">${escapeHtml(s.deleteChat)}</button>
                </div>
              </div>`
              )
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
        state.webState.html = found.content || "";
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
  const bs = state.billingSettings;
  const activePlan = state.userProfile?.plan || "free";
  const hundredUsdIqd = formatIqd(100 * (bs.iqdPerUsd || 1690));

  const cards = [
    { wire: "free", title: s.freePlanTitle, usd: 0, highlight: false },
    { wire: "pro", title: s.proPlanTitle, usd: bs.proPriceUsd || 20, highlight: true },
    { wire: "ultra", title: s.ultraPlanTitle, usd: bs.ultraPriceUsd || 100, highlight: false },
  ];

  body.innerHTML = `
    <div class="center-column">
      <div class="apple-card" style="background:var(--secondary-container)">
        <strong>${escapeHtml(s.exchangeRateNote.replace("%s", hundredUsdIqd))}</strong>
      </div>

      ${cards
        .map((c) => {
          const spec = planSpec(c.wire);
          const iqd = c.usd * (bs.iqdPerUsd || 1690);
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
              <div style="font-size:0.93rem;display:grid;gap:6px">
                <div>✓ ${spec.chatLimit} ${escapeHtml(s.chatCreditsLabel)}</div>
                <div>✓ ${spec.imageLimit} ${escapeHtml(s.imageCreditsLabel)}</div>
                <div>✓ ${spec.videoLimit} ${escapeHtml(s.videoCreditsLabel)}</div>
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
    const bs = state.billingSettings;
    slot.innerHTML = `
      <div class="apple-card">
        <strong>${escapeHtml(s.adminConfigTab)}</strong>
        <label>${escapeHtml(s.iqdRateLabel)}<input id="cfgRate" class="field-input" type="number" value="${bs.iqdPerUsd}"/></label>
        <div class="grid-2">
          <label>${escapeHtml(s.proPriceLabel)}<input id="cfgPro" class="field-input" type="number" value="${bs.proPriceUsd}"/></label>
          <label>${escapeHtml(s.ultraPriceLabel)}<input id="cfgUltra" class="field-input" type="number" value="${bs.ultraPriceUsd}"/></label>
        </div>
        <label>${escapeHtml(s.chatTelegram)}<input id="cfgTg" class="field-input" value="${escapeHtml(bs.telegramUrl)}"/></label>
        <label>${escapeHtml(s.chatWhatsapp)}<input id="cfgWa" class="field-input" value="${escapeHtml(bs.whatsappUrl)}"/></label>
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
        proPriceUsd: Number(document.getElementById("cfgPro").value) || 20,
        ultraPriceUsd: Number(document.getElementById("cfgUltra").value) || 100,
        telegramUrl: document.getElementById("cfgTg").value.trim(),
        whatsappUrl: document.getElementById("cfgWa").value.trim(),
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
  const bs = state.billingSettings;
  const usd = planWire === "ultra" ? bs.ultraPriceUsd || 100 : bs.proPriceUsd || 20;
  const iqd = usd * (bs.iqdPerUsd || 1690);
  const methods = state.paymentConfigs.filter((m) => m.enabled);
  const activeMethods = methods.length ? methods : state.paymentConfigs;

  let selectedId = activeMethods[0]?.id || "fib";
  let screenshotB64 = "";

  const modal = document.getElementById("checkoutModal");
  modal.classList.remove("hidden");

  function draw() {
    const m = activeMethods.find((x) => x.id === selectedId) || activeMethods[0];
    const planLabel = planWire === "ultra" ? s.ultraPlanTitle : s.proPlanTitle;
    modal.innerHTML = `
      <div class="modal-sheet">
        <div class="row-between">
          <div>
            <h3>${escapeHtml(planLabel)}</h3>
            <strong style="color:var(--primary)">$${usd} USD • ${formatIqd(iqd)} ${escapeHtml(s.iqdCurrency)}</strong>
          </div>
          <button class="icon-btn" id="chkCloseBtn">✕</button>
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
                        <button class="tinted-btn" id="chkCopyAccBtn">${escapeHtml(s.copyCode)}</button>
                       </div>`
                    : ""
                }
                ${m.instructions ? `<div style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(m.instructions)}</div>` : ""}
                ${m.qrCodeBase64 ? `<img src="data:image/jpeg;base64,${escapeHtml(m.qrCodeBase64)}" style="width:160px;height:160px;object-fit:contain;align-self:center;border-radius:14px" alt="QR"/>` : ""}
              </div>`
            : ""
        }

        <label class="tinted-btn" style="width:100%">
          ${escapeHtml(screenshotB64 ? s.screenshotReady : s.uploadScreenshot)}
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
        <p style="color:var(--text-muted);font-size:0.93rem">${escapeHtml(s.signInPromptBody)}</p>
        ${errorMsg ? `<div class="apple-card" style="background:var(--error-container);color:var(--error)">${escapeHtml(errorMsg)}</div>` : ""}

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

function openSettingsModal() {
  const s = t();
  const usage = usageForToday();
  const modal = document.getElementById("settingsModal");
  modal.classList.remove("hidden");

  modal.innerHTML = `
    <div class="modal-sheet">
      <div class="row-between">
        <h3>${escapeHtml(s.settingsTitle)}</h3>
        <button class="icon-btn" id="setCloseBtn">✕</button>
      </div>

      ${
        state.user
          ? `<div class="apple-card">
              <div class="row-between">
                <strong>${escapeHtml(s.dailyCreditsTitle)}</strong>
                <span class="upgrade-pill">${escapeHtml(usage.plan.toUpperCase())}</span>
              </div>
              <div style="font-size:0.88rem;display:grid;gap:4px;color:var(--text-muted)">
                <div>${escapeHtml(s.chatCreditsLabel)}: ${Math.max(0, usage.chatLimit - usage.chatUsed)} / ${usage.chatLimit}</div>
                <div>${escapeHtml(s.imageCreditsLabel)}: ${Math.max(0, usage.imageLimit - usage.imageUsed)} / ${usage.imageLimit}</div>
                <div>${escapeHtml(s.videoCreditsLabel)}: ${Math.max(0, usage.videoLimit - usage.videoUsed)} / ${usage.videoLimit}</div>
              </div>
              <button class="tinted-btn" id="setOpenUpgradeBtn">${escapeHtml(s.upgradePageTitle)}</button>
              ${state.isAdmin ? `<button class="primary-btn" id="setOpenAdminBtn">${escapeHtml(s.adminPanelTitle)}</button>` : ""}
             </div>`
          : ""
      }

      <div class="apple-card">
        <strong>${escapeHtml(s.languageSetting)}</strong>
        <div class="chips-strip">
          ${APP_LANGUAGES.map((l) => `<button class="pill-chip ${state.lang === l.code ? "selected" : ""}" data-lang="${l.code}">${escapeHtml(l.label)}</button>`).join("")}
        </div>
        <strong>${escapeHtml(s.themeSetting)}</strong>
        <div class="grid-2">
          <button class="pill-chip ${state.theme === "dark" ? "selected" : ""}" data-theme-pick="dark">${escapeHtml(s.themeDark)}</button>
          <button class="pill-chip ${state.theme === "light" ? "selected" : ""}" data-theme-pick="light">${escapeHtml(s.themeLight)}</button>
        </div>
      </div>

      ${
        state.user
          ? `<div class="apple-card">
              <div><strong>${escapeHtml(state.userProfile?.name || state.user.displayName || "Creator")}</strong></div>
              <div style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(state.user.email || "")}</div>
              <button class="tinted-btn danger-btn" id="setSignOutBtn">${escapeHtml(s.signOut)}</button>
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
      state.lang = btn.getAttribute("data-lang");
      localStorage.setItem("pref_lang", state.lang);
      applyLocaleAndTheme();
      if (state.user && state.db) {
        await updateDoc(doc(state.db, "users", state.user.uid), {
          preferredLanguage: state.lang,
          updatedAt: serverTimestamp(),
        });
      }
      openSettingsModal();
      renderAll();
    };
  });
  modal.querySelectorAll("[data-theme-pick]").forEach((btn) => {
    btn.onclick = async () => {
      state.theme = btn.getAttribute("data-theme-pick");
      localStorage.setItem("pref_theme", state.theme);
      applyLocaleAndTheme();
      if (state.user && state.db) {
        await updateDoc(doc(state.db, "users", state.user.uid), {
          preferredTheme: state.theme,
          updatedAt: serverTimestamp(),
        });
      }
      openSettingsModal();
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
  const modal = document.getElementById("firebaseSetupModal");
  modal.classList.remove("hidden");
  modal.innerHTML = `
    <div class="modal-sheet">
      <div class="row-between">
        <h3>${escapeHtml(s.firebaseSetupTitle)}</h3>
        <button class="icon-btn" id="fbCloseBtn">✕</button>
      </div>
      <p style="color:var(--text-muted);font-size:0.9rem">${escapeHtml(s.firebaseSetupDesc)}</p>
      <input id="fbApiKeyInp" class="field-input" placeholder="Web apiKey (from Firebase Console)"/>
      <input id="fbAppIdInp" class="field-input" placeholder="Web appId (e.g. 1:197618615495:web:...)"/>
      <input id="fbRecaptchaInp" class="field-input" placeholder="reCAPTCHA v3 Web Site Key (optional for AI Logic)"/>
      <button id="fbSaveConfigBtn" class="primary-btn">${escapeHtml(s.saveSettings)}</button>
    </div>
  `;
  document.getElementById("fbCloseBtn").onclick = () => modal.classList.add("hidden");
  document.getElementById("fbSaveConfigBtn").onclick = () => {
    const key = document.getElementById("fbApiKeyInp").value.trim();
    const appId = document.getElementById("fbAppIdInp").value.trim();
    const recaptcha = document.getElementById("fbRecaptchaInp").value.trim();
    if (!key || !appId) return;
    saveLocalFirebaseWebConfig(key, appId, recaptcha);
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
