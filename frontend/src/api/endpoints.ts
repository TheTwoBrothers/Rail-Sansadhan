import { request } from "./client";
import type {
  ConnectionAssessment, ConnectionDiscoveryRequest, ConnectionDiscoveryResponse,
  Journey, JourneyRegistrationRequest, TrainRunSnapshot, TrainRouteOption,
} from "./types";

// Deduplicate concurrent identical live requests (including React dev StrictMode).
const pendingLive = new Map<string, Promise<TrainRunSnapshot>>();
function liveSnapshot(trainNumber: string, originDate: string): Promise<TrainRunSnapshot> {
  const path = `/api/v1/railway/trains/${encodeURIComponent(trainNumber)}/live?originDate=${encodeURIComponent(originDate)}`;
  const pending = pendingLive.get(path);
  if (pending) return pending;
  const next = request<TrainRunSnapshot>(path).finally(() => pendingLive.delete(path));
  pendingLive.set(path, next);
  return next;
}

export const api = {
  /** POST /api/v1/journeys/connections/discover */
  discoverConnections: (body: ConnectionDiscoveryRequest) =>
    request<ConnectionDiscoveryResponse>("/api/v1/journeys/connections/discover", { method: "POST", body }),

  /** POST /api/v1/journeys  (201) */
  registerJourney: (body: JourneyRegistrationRequest) =>
    request<Journey>("/api/v1/journeys", { method: "POST", body }),

  /** GET /api/v1/journeys */
  listJourneys: () => request<Journey[]>("/api/v1/journeys"),

  /** GET /api/v1/journeys/{id} */
  getJourney: (id: string) => request<Journey>(`/api/v1/journeys/${id}`),

  /** DELETE /api/v1/journeys/{id}  (204) */
  cancelJourney: (id: string) => request<void>(`/api/v1/journeys/${id}`, { method: "DELETE" }),

  /** POST /api/v1/notifications/subscribe */
  subscribe: (journeyId: string, registrationToken: string) =>
    request<{ subscriptionId: string }>("/api/v1/notifications/subscribe", {
      method: "POST",
      body: { journeyId, registrationToken },
    }),

  /** GET /api/v1/railway/trains/{trainNumber}/live?originDate=YYYY-MM-DD */
  getLive: liveSnapshot,

  alternatives: (id: string) =>
    request<TrainRouteOption[]>(`/api/v1/journeys/${encodeURIComponent(id)}/alternatives`),

  assessment: (id: string) =>
    request<ConnectionAssessment | null>(`/api/v1/journeys/${encodeURIComponent(id)}/assessment`),
};
