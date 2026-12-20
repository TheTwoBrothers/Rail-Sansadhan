import { useState } from "react";
import { ApiError, friendlyError } from "../api/client";
import { api } from "../api/endpoints";
import type { Journey, TrainRouteOption } from "../api/types";
import { fmtDayTime, fmtMinutes } from "../lib/time";
import { ErrorNote, InfoNote } from "./ui";

export default function AlternativesPanel({ journey }: { journey: Journey }) {
  const [options, setOptions] = useState<TrainRouteOption[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function load() {
    setLoading(true);
    setError(null);
    setOptions(null);
    try {
      setOptions(await api.alternatives(journey.id));
    } catch (e) {
      setError(e instanceof ApiError && e.status === 409
        ? "The first monitoring assessment is not available yet, or this journey is no longer active. Try after the next monitoring cycle."
        : e instanceof ApiError && e.status === 401
        ? "Your session has expired. Reopen My journeys."
        : friendlyError(e, "Alternative services could not be loaded."));
    } finally { setLoading(false); }
  }

  return <section className="panel" aria-labelledby="alternatives-title">
    <div className="panel-head">
      <h2 id="alternatives-title">Alternative trains</h2>
      {journey.status === "MONITORING" &&
        <button className="btn btn-primary" onClick={load} disabled={loading}>
          {loading ? "Searching…" : options !== null ? "Refresh alternatives" : "Find alternatives"}
        </button>}
    </div>
    {journey.status !== "MONITORING" ? <p className="muted">Alternatives are available while monitoring is active.</p> :
      <p className="muted small">The backend searches for services after your expected arrival and transfer time. Scheduled feasibility does not guarantee a live departure or a confirmed seat.</p>}
    {error && <ErrorNote>{error}</ErrorNote>}
    {options?.length === 0 && <InfoNote>No feasible scheduled alternatives were found in the search window.</InfoNote>}
    {options && options.length > 0 && <ul className="alternative-list">
      {options.map(t => <li key={t.trainNumber + t.scheduledDeparture} className="alternative">
        <div className="panel-head">
          <strong>{t.trainNumber} · {t.trainName}</strong>
          <span className="pill pill-info">Scheduled option</span>
        </div>
        <div className="alternative-times">
          <div><span className="muted small">{t.fromStationCode} · Departure</span><strong>{fmtDayTime(t.scheduledDeparture)}</strong></div>
          <span className="muted small">{fmtMinutes(t.durationMinutes)} →</span>
          <div><span className="muted small">{t.toStationCode} · Arrival</span><strong>{fmtDayTime(t.scheduledArrival)}</strong></div>
        </div>
        {!!t.availability?.length ? <div className="availability">
          {t.availability.map((a, i) => <span key={a.classCode + i} className="availability-tag">{a.classCode}: {(a.status ?? "UNKNOWN").replace(/_/g, " ")}{a.fare != null ? " · ₹" + a.fare : ""}</span>)}
        </div> : <p className="muted small">Seat availability not reported.</p>}
      </li>)}
    </ul>}
  </section>;
}
