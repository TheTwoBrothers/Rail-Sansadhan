import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/endpoints";
import { friendlyError } from "../api/client";
import type { Journey } from "../api/types";
import { Empty, ErrorNote, JourneyPill, Loading, RouteLine } from "../components/ui";
import { isLiveJourney } from "../lib/risk";
import { fmtDay, fmtDayTime } from "../lib/time";

export function journeyCodes(j: Journey): string[] {
  const [a, b] = j.legs;
  return a && b ? [a.boardingStationCode, a.destinationStationCode, b.destinationStationCode] : [];
}

export default function Journeys() {
  const [list, setList] = useState<Journey[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [confirming, setConfirming] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await api.listJourneys();
      setList([...data].sort((x, y) => +new Date(y.createdAt) - +new Date(x.createdAt)));
      setError(null);
    } catch (e) {
      setError(friendlyError(e, "We couldn't load your journeys."));
    }
  }, []);
  useEffect(() => { void load(); }, [load]);

  async function cancel(id: string) {
    setBusy(id);
    try {
      await api.cancelJourney(id);
      setConfirming(null);
      await load();
    } catch (e) {
      setError(friendlyError(e, "This journey can't be cancelled."));
    } finally {
      setBusy(null);
    }
  }

  if (error && !list) return <ErrorNote onRetry={load}>{error}</ErrorNote>;
  if (!list) return <Loading label="Loading your journeys" />;

  const active = list.filter(isLiveJourney);
  const past = list.filter((j) => !isLiveJourney(j));

  const Card = (j: Journey) => {
    const [a, b] = j.legs;
    const c = j.connections[0];
    return (
      <li key={j.id} className="card">
        <div className="card-top">
          <RouteLine codes={journeyCodes(j)} />
          <JourneyPill status={j.status} />
        </div>
        <p className="card-line">
          Train {a?.runId.trainNumber} on {fmtDay(a?.scheduledBoardingTime)}, then train {b?.runId.trainNumber}.
        </p>
        <p className="muted small">
          Change at {c?.stationCode}: arrive {fmtDayTime(c?.scheduledArrival)}, leave {fmtDayTime(c?.scheduledDeparture)}.
        </p>
        <div className="actions row">
          <Link className="btn btn-primary" to={`/journeys/${j.id}`}>Open</Link>
          {isLiveJourney(j) && (confirming === j.id ? (
            <>
              <button className="btn btn-danger" disabled={busy === j.id} onClick={() => cancel(j.id)}>
                {busy === j.id ? "Cancelling" : "Yes, cancel journey"}
              </button>
              <button className="btn btn-quiet" onClick={() => setConfirming(null)}>Keep it</button>
            </>
          ) : (
            <button className="btn btn-quiet" onClick={() => setConfirming(j.id)}>Cancel journey</button>
          ))}
        </div>
      </li>
    );
  };

  return (
    <div className="stack">
      <div className="lede"><h1>My journeys</h1></div>
      {error && <ErrorNote>{error}</ErrorNote>}
      {list.length === 0 && (
        <Empty title="No journeys yet">
          <p>Plan a change between two trains and it will show up here.</p>
          <Link className="btn btn-primary" to="/">Plan a journey</Link>
          <p className="muted small">Journeys are saved to this browser session. Clearing cookies removes them from this list.</p>
        </Empty>
      )}
      {active.length > 0 && <section><h2>Active</h2><ul className="cards">{active.map(Card)}</ul></section>}
      {past.length > 0 && <section><h2>Earlier</h2><ul className="cards">{past.map(Card)}</ul></section>}
    </div>
  );
}
