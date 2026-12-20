import { useState, type FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import StopList from "../components/StopList";
import { confidenceText, ErrorNote, Loading, RouteLine, RunPill } from "../components/ui";
import { useLive } from "../hooks/useLive";
import { fmtDayLong, fmtMinutes, timeAgo, todayIST } from "../lib/time";
import { sortedStops } from "../lib/stops";

export default function TrainStatus() {
  const [params, setParams] = useSearchParams();
  const number = params.get("number") ?? "";
  const date = params.get("date") ?? todayIST();
  const [draftNo, setDraftNo] = useState(number);
  const [draftDate, setDraftDate] = useState(date);

  const run = number ? { trainNumber: number, originDate: date } : null;
  const { snapshot: s, error, loading, fetchedAt, reload } = useLive(run);

  function submit(e: FormEvent) {
    e.preventDefault();
    if (!draftNo.trim() || !draftDate) return;
    setParams({ number: draftNo.trim(), date: draftDate });
  }

  const pct = s?.totalDistanceKm && s.distanceCoveredKm != null
    ? Math.max(0, Math.min(100, (s.distanceCoveredKm / s.totalDistanceKm) * 100)) : null;

  return (
    <div className="stack">
      <div className="lede">
        <h1>Train status</h1>
        <p>Check where a train is and how late it's running.</p>
      </div>

      <section className="panel">
        <form onSubmit={submit} className="inline-form">
          <div className="field">
            <label htmlFor="tn">Train number</label>
            <input id="tn" inputMode="numeric" maxLength={8} placeholder="12301" value={draftNo}
              onChange={(e) => setDraftNo(e.target.value.replace(/[^0-9A-Za-z]/g, ""))} />
          </div>
          <div className="field">
            <label htmlFor="td">Date it starts its run</label>
            <input id="td" type="date" value={draftDate} onChange={(e) => setDraftDate(e.target.value)} />
          </div>
          <button className="btn btn-primary" disabled={!draftNo.trim() || !draftDate}>Check status</button>
        </form>
      </section>

      {run && loading && !s && <Loading label="Getting live status" />}
      {error && <ErrorNote onRetry={reload}>{error}</ErrorNote>}

      {s && (
        <section className="panel">
          <div className="panel-head">
            <h2>{s.runId.trainNumber} {s.trainName}</h2>
            <RunPill status={s.status} />
          </div>
          <p className="muted small">{s.trainType ? `${s.trainType}. ` : ""}Run starting {fmtDayLong(s.runId.originDate)}.</p>
          {s.sourceStationCode && s.destinationStationCode && <RouteLine codes={[s.sourceStationCode, s.destinationStationCode]} />}

          {s.fullyCancelled && <ErrorNote>This train is cancelled for this date.</ErrorNote>}

          {pct != null && (
            <div className="progress" role="img" aria-label={`${Math.round(pct)} percent of the route covered`}>
              <span style={{ width: `${pct}%` }} />
            </div>
          )}
          <dl className="facts">
            <div><dt>Delay</dt><dd className={(s.currentDelayMinutes ?? 0) >= 15 ? "bad" : ""}>{s.currentDelayMinutes == null ? "Unknown" : s.currentDelayMinutes <= 0 ? "On time" : `${fmtMinutes(s.currentDelayMinutes)} late`}</dd></div>
            <div><dt>Last seen at</dt><dd>{s.currentStationCode ?? "Not reported"}</dd></div>
            <div><dt>Next stop</dt><dd>{s.nextStationCode ?? "None"}</dd></div>
            <div><dt>Distance</dt><dd>{s.distanceCoveredKm != null && s.totalDistanceKm != null ? `${Math.round(s.distanceCoveredKm)} of ${Math.round(s.totalDistanceKm)} km` : "Unknown"}</dd></div>
            <div><dt>Data</dt><dd>{confidenceText[s.confidence]}, reported {timeAgo(s.freshness.lastReportedAt)}</dd></div>
          </dl>

          <div className="actions row">
            <button className="btn btn-quiet" onClick={reload} disabled={loading}>{loading ? "Refreshing" : "Refresh now"}</button>
            <span className="muted small">Refresh on demand to preserve railway data quota.</span>
            <span className="muted small">Updated {timeAgo(fetchedAt)}.</span>
          </div>

          <h3>Stops</h3>
          <StopList stops={sortedStops(s)} currentCode={s.currentStationCode} collapsible />
        </section>
      )}
    </div>
  );
}
