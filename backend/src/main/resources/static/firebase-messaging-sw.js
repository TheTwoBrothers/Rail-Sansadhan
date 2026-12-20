/* Receives push alerts while the site is closed or in the background.
   The Firebase config is passed in the query string by src/lib/push.ts. */
importScripts("https://www.gstatic.com/firebasejs/10.14.1/firebase-app-compat.js");
importScripts("https://www.gstatic.com/firebasejs/10.14.1/firebase-messaging-compat.js");

const p = new URL(self.location).searchParams;
firebase.initializeApp({
  apiKey: p.get("apiKey"),
  projectId: p.get("projectId"),
  messagingSenderId: p.get("messagingSenderId"),
  appId: p.get("appId"),
});
// Messages from the backend carry a "notification" block, so the browser
// displays them automatically; initialising messaging is all that is needed.
firebase.messaging();
