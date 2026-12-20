# Rail-Sansadhan frontend (MVP)

This is the teammate's React + TypeScript + Vite application, adapted to the
actual Spring Boot controllers. Original station-signage styling is retained.

## What changed

- Journey registration, history, cancellation and FCM subscribe use the existing
  server-side passenger session cookie. No local fake user/session UUID.
- The new Alternatives panel fetches GET /api/v1/journeys/{id}/alternatives on demand.
- The journey detail displays the latest stored ML assessment through a read-only
  API (backend patch supplied). It shows unknown for stale/unavailable predictions.
- Discovery makes one backend request, not three. Station codes can be entered
  manually, or optional station lists can be fetched after discovery.
- Live train snapshots refresh only on demand. The ML assessment polls the database
  every 30 seconds while the dashboard is visible; it does not call RailCore.
- Browser routing uses hash URLs, so static Spring Boot serving works on refresh
  without adding MVC catch-all routes.
- Developer tools are removed from the user-facing bundle. The existing backend
  monitoring trigger remains dev-only, as in the supplied controller.
- The Firebase web push configuration and public VAPID key are optional at runtime;
  configure them at build time to enable notifications.

## 1. Apply the two Java files from backend-patches

Copy the files to their matching paths under your existing backend/src/main/java:

- recommendation/controller/RecommendationController.java (replace existing)
- monitoring/controller/JourneyAssessmentController.java (new)

The first switches alternatives from X-Session-Id to the existing
PASSENGER_SESSION_ID session attribute. Any Postman calls that previously used
X-Session-Id must now use the cookie returned by journey registration.
The second verifies journey ownership and returns the group's latest persisted
assessment, or 204 if there is not yet one. It does not contact FastAPI or RailCore.

The Java patch was written against the controllers/repository/entity signatures
provided in chat. Run your backend tests/compile because the full Java project
was not included in the frontend archive.

## 2. Local development (Windows PowerShell)

From your repo root, after replacing the frontend folder:

```powershell
cd frontend
Copy-Item .env.example .env
notepad .env
npm ci
npm run dev
```

For testing against the already deployed backend, set
VITE_API_TARGET=https://YOUR_EXISTING_TUNNEL.trycloudflare.com and leave
VITE_API_BASE_URL empty. Vite proxies API calls to the backend on the same
browser origin. For local Spring Boot, keep http://localhost:8080.
Set VITE_ENABLE_ASSESSMENT=true once the Java patch is deployed; false disables
that endpoint and clearly labels the browser estimate instead.

The notification subscription request uses {journeyId, registrationToken},
as in the supplied frontend. Verify against NotificationSubscriptionRequest.
Discovery is confirmed to return the two train IDs and a candidates list.
The individual ConnectionCandidate shape follows your teammate's original types;
verify its fields with one actual discovery response.

## 3. Firebase notifications

In .env, supply only the Firebase web app's public configuration:
VITE_FIREBASE_API_KEY, VITE_FIREBASE_PROJECT_ID,
VITE_FIREBASE_MESSAGING_SENDER_ID, VITE_FIREBASE_APP_ID and VITE_FIREBASE_VAPID_KEY
(public VAPID key). Use the Firebase project already configured in SNS.
No AWS keys, RailCore API keys, Firebase service account JSON or private VAPID
key should ever be included in the frontend.

The service worker is deployed at /firebase-messaging-sw.js. HTTPS (or localhost)
and explicit browser permission are required. While open, the app displays
foreground push messages as toasts; while in the background, FCM notification
payloads are handled by the service worker. Test one real subscription after deployment.

## 4. Production: same origin on the existing backend and Cloudflare tunnel

This is the quickest MVP deployment. No extra frontend host, tunnel, CORS rules or
public session header are needed.

1. Populate the frontend .env with public Firebase values and set
   VITE_API_BASE_URL= (empty), VITE_ENABLE_ASSESSMENT=true.
2. Build frontend. From the repository root:

```powershell
cd frontend
npm ci
npm run build
cd ..
Copy-Item "frontend/dist/*" "backend/src/main/resources/static/" -Recurse -Force
```

The backend's existing Dockerfile packages static assets in the JAR. Review
backend/src/main/resources/static and remove old temporary debug/test HTML
that should not be in the public release. Do not remove required application
files. The new index.html and Firebase service worker should be at the root of static.

3. Commit the frontend source, lockfile and both Java patches. For this MVP,
   also commit the generated files under backend/src/main/resources/static
   if your project permits tracking generated static assets, after reviewing
   them for secrets. Alternatively securely transfer the built static files to
   the matching EC2 path after git pull. Do not commit frontend/.env.
4. On EC2, in the repo, pull the updated deployment branch and rebuild only
   the backend:

```bash
git pull
dc up -d --build backend
dc logs --tail=80 backend
```

The dc alias must still include your private runtime env file. If absent use:

```bash
sudo docker compose --env-file "$HOME/.config/rail-sansadhan/runtime.env" up -d --build backend
```

5. Open the existing Cloudflare HTTPS URL at / (not an API path).
   The frontend and backend now share the same origin and JSESSIONID cookie.
   No public FastAPI port is required. The backend container will be briefly
   unavailable during restart; wait for Started SansadhanApplication.

Set secure/HTTP-only session cookies in the production profile for HTTPS.
Keep production manual monitoring/admin endpoints private and do not publish
the development profile accidentally.

## Final test

1. Open the public HTTPS URL; create a journey (no manual session UUID).
2. After a scheduled monitoring cycle, confirm the server's prediction appears.
3. Click Find alternatives; verify the returned train schedule and availability.
4. Click Turn on alerts, allow permissions, and verify a real SNS/FCM message.
5. Use a second browser profile to verify pooling if quota allows.

Keep automatic railway polling within the RailCore plan's request allowance.
The browser no longer adds automatic live status calls.
