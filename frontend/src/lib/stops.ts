import type { TrainRunSnapshot, TrainStop } from "../api/types";

export const effArrival = (s?: TrainStop | null) =>
  s ? s.actualArrival ?? s.estimatedArrival ?? s.scheduledArrival : null;
export const effDeparture = (s?: TrainStop | null) =>
  s ? s.actualDeparture ?? s.estimatedDeparture ?? s.scheduledDeparture : null;

/** Same rule as TrainStop.isValidPassengerStop() on the server. */
export const isPassengerStop = (s: TrainStop) =>
  !s.diverted &&
  s.stopType !== "PASSING" &&
  (s.stopping || s.stopType === "ORIGIN" || s.stopType === "DESTINATION");

export const sortedStops = (snap?: TrainRunSnapshot | null) =>
  [...(snap?.stops ?? [])].sort((a, b) => a.sequence - b.sequence);

export const findStop = (snap: TrainRunSnapshot | null | undefined, code: string) =>
  snap?.stops.find((s) => s.stationCode.toLowerCase() === code.toLowerCase()) ?? null;

export const stationLabel = (snap: TrainRunSnapshot | null | undefined, code: string) => {
  const name = findStop(snap, code)?.stationName;
  return name ? `${name} (${code})` : code;
};
