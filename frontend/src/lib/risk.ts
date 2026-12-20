import type { Journey, JourneyConnection, RiskLevel, TrainRunSnapshot } from "../api/types";
import { durationMinutes, minutesBetween } from "./time";
import { effArrival, effDeparture, findStop } from "./stops";

/** Below this much spare time we call a connection "at risk". The server's
 *  prediction model decides what actually triggers push alerts; this number only
 *  drives the on-screen estimate. */
export const AT_RISK_BUFFER_MIN = 10;

export interface ConnectionEstimate {
  level: RiskLevel;
  arrival: string | null;
  departure: string | null;
  requiredMin: number | null;
  slackMin: number | null;
  note: string;
}

/** Live estimate from the two trains' reported times at the interchange. */
export function estimateConnection(
  conn: JourneyConnection,
  first: TrainRunSnapshot | null,
  second: TrainRunSnapshot | null
): ConnectionEstimate {
  const requiredMin = durationMinutes(conn.minimumTransferTime);
  const a = findStop(first, conn.stationCode);
  const d = findStop(second, conn.stationCode);
  const arrival = effArrival(a) ?? (first ? null : conn.scheduledArrival);
  const departure = effDeparture(d) ?? (second ? null : conn.scheduledDeparture);
  const base = { arrival, departure, requiredMin };

  if (first && (first.fullyCancelled || first.status === "CANCELLED"))
    return { ...base, level: "CRITICAL", slackMin: null, note: "The first train is cancelled." };
  if (second && (second.fullyCancelled || second.status === "CANCELLED"))
    return { ...base, level: "CRITICAL", slackMin: null, note: "The second train is cancelled." };
  if (d?.hasDeparted && !a?.hasArrived)
    return { ...base, level: "CRITICAL", slackMin: null, note: "The second train has already left." };

  // Never declare a connection safe from schedule-only, missing or old observations.
  const freshnessOk = (snap: TrainRunSnapshot | null) => {
    if (!snap || snap.confidence === "UNKNOWN" || snap.confidence === "LOW") return false;
    const reported = Date.parse(snap.freshness?.lastReportedAt ?? "");
    return Number.isFinite(reported) && Date.now() - reported <= 20 * 60_000;
  };
  if (!freshnessOk(first) || !freshnessOk(second) ||
      !(a?.actualArrival || a?.estimatedArrival) ||
      !(d?.actualDeparture || d?.estimatedDeparture))
    return { ...base, level: "UNKNOWN", slackMin: null, note: "Live observations are missing or stale. Scheduled times alone cannot confirm a safe connection." };

  const window = minutesBetween(arrival, departure);
  if (window == null || requiredMin == null)
    return { ...base, level: "UNKNOWN", slackMin: null, note: "Live times are not available yet." };

  const slackMin = window - requiredMin;
  if (slackMin < 0) return { ...base, level: "CRITICAL", slackMin, note: "Not enough time to change trains." };
  if (slackMin < AT_RISK_BUFFER_MIN) return { ...base, level: "AT_RISK", slackMin, note: "Tight change. A small delay could break it." };
  return { ...base, level: "SAFE", slackMin, note: "You should have enough time to change." };
}

export const isLiveJourney = (j: Journey) => j.status === "CREATED" || j.status === "MONITORING";
