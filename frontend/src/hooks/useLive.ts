import { useCallback, useEffect, useState } from "react";
import { api } from "../api/endpoints";
import { friendlyError } from "../api/client";
import type { TrainRunId, TrainRunSnapshot } from "../api/types";

/** Loads a train's live snapshot and, if pollMs is set, refreshes it quietly. */
export function useLive(run: TrainRunId | null, pollMs: number | null = null, autoLoad = true) {
  const [snapshot, setSnapshot] = useState<TrainRunSnapshot | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [fetchedAt, setFetchedAt] = useState<number | null>(null);
  const key = run ? `${run.trainNumber}|${run.originDate}` : null;

  const load = useCallback(async () => {
    if (!key) return;
    const [trainNumber, originDate] = key.split("|");
    setLoading(true);
    try {
      setSnapshot(await api.getLive(trainNumber, originDate));
      setError(null);
      setFetchedAt(Date.now());
    } catch (e) {
      setError(friendlyError(e, "Live status is unavailable right now."));
    } finally {
      setLoading(false);
    }
  }, [key]);

  useEffect(() => {
    setSnapshot(null);
    setError(null);
    if (!key) return;
    if (autoLoad) void load();
    if (!pollMs) return;
    const id = setInterval(() => {
      if (document.visibilityState === "visible") void load();
    }, pollMs);
    return () => clearInterval(id);
  }, [key, pollMs, load, autoLoad]);

  return { snapshot, error, loading, fetchedAt, reload: load };
}
