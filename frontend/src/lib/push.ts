// Browser push through Firebase Cloud Messaging. The backend registers the token
// with AWS SNS (platform application) and sends FCM v1 messages to it.

const cfg = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};
const vapidKey = import.meta.env.VITE_FIREBASE_VAPID_KEY;

export const pushConfigured = Boolean(
  cfg.apiKey && cfg.projectId && cfg.messagingSenderId && cfg.appId && vapidKey
);

export type PushSupport = "ready" | "not-configured" | "unsupported" | "blocked";

export async function pushSupport(): Promise<PushSupport> {
  if (!pushConfigured) return "not-configured";
  if (!("Notification" in window) || !("serviceWorker" in navigator)) return "unsupported";
  const { isSupported } = await import("firebase/messaging");
  if (!(await isSupported())) return "unsupported";
  return Notification.permission === "denied" ? "blocked" : "ready";
}

async function messaging() {
  const [{ initializeApp, getApps }, { getMessaging }] = await Promise.all([
    import("firebase/app"),
    import("firebase/messaging"),
  ]);
  const app = getApps()[0] ?? initializeApp(cfg as Record<string, string>);
  return getMessaging(app);
}

/** Asks for permission and returns the device's FCM registration token. */
export async function requestPushToken(): Promise<string> {
  const permission = await Notification.requestPermission();
  if (permission !== "granted") throw new Error("Notifications were not allowed in the browser.");

  const params = new URLSearchParams(cfg as Record<string, string>).toString();
  const registration = await navigator.serviceWorker.register(`/firebase-messaging-sw.js?${params}`);
  await navigator.serviceWorker.ready;

  const { getToken } = await import("firebase/messaging");
  const token = await getToken(await messaging(), { vapidKey, serviceWorkerRegistration: registration });
  if (!token) throw new Error("The browser did not return a push token.");
  window.dispatchEvent(new Event("rs:push-enabled"));
  return token;
}

/** Alerts that arrive while the site is open are shown through this callback. */
export async function listenForeground(cb: (title: string, body: string) => void): Promise<() => void> {
  if ((await pushSupport()) !== "ready" || Notification.permission !== "granted") return () => {};
  const { onMessage } = await import("firebase/messaging");
  return onMessage(await messaging(), (p) => cb(p.notification?.title ?? "Rail-Sansadhan", p.notification?.body ?? ""));
}

const KEY = "rs.subscriptions";
const read = (): Record<string, string> => {
  try { return JSON.parse(localStorage.getItem(KEY) ?? "{}"); } catch { return {}; }
};
export const getStoredSubscription = (journeyId: string) => read()[journeyId] ?? null;
export const storeSubscription = (journeyId: string, subscriptionId: string) => {
  try { localStorage.setItem(KEY, JSON.stringify({ ...read(), [journeyId]: subscriptionId })); } catch { /* storage unavailable */ }
};
