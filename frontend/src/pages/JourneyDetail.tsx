import { useCallback, useEffect, useMemo, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { api } from "../api/endpoints";
import { ApiError, friendlyError } from "../api/client";
import type { ConnectionAssessment, Journey, JourneyLeg, TrainRunSnapshot } from "../api/types";
import StopList from "../components/StopList";
import AlternativesPanel from "../components/AlternativesPanel";
import TransferStrip from "../components/TransferStrip";
import { confidenceText, ErrorNote, InfoNote, JourneyPill, Loading, RiskPill, RouteLine, RunPill } from "../components/ui";
import { useLive } from "../hooks/useLive";
import { useToast } from "../hooks/useToast";
import { estimateConnection, isLiveJourney } from "../lib/risk";
import { getStoredSubscription, pushSupport, requestPushToken, storeSubscription, type PushSupport } from "../lib/push";
import { findStop, sortedStops, stationLabel } from "../lib/stops";
import { durationMinutes, fmtDay, fmtDayTime, fmtMinutes, timeAgo } from "../lib/time";

const ASSESSMENT_ENABLED = import.meta.env.VITE_ENABLE_ASSESSMENT !== "false";
const ASSESSMENT_POLL_MS = 30_000;

export default function JourneyDetail() {
  const { id = "" } = useParams();
  const nav = useNavigate();
  const justCreated = Boolean((useLocation().state as { justCreated?: boolean } | null)?.justCreated);
  const [journey, setJourney] = useState<Journey | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notFound, setNotFound] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [assessment, setAssessment] = useState<ConnectionAssessment | null>(null);
  const [assessmentError, setAssessmentError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setJourney(await api.getJourney(id));
      setNotFound(false);
      setError(null);
    } catch (e) {
      if (e instanceof ApiError && e.status === 404) setNotFound(true);
      else setError(friendlyError(e, "We couldn't load this journey."));
    }
  }, [id]);
  useEffect(() => { void load(); }, [load]);

  const live = journey ? isLiveJourney(journey) : false;
  const [leg1, leg2] = journey?.legs ?? [];
  const l1 = useLive(leg1?.runId ?? null, null, false);
  const l2 = useLive(leg2?.runId ?? null, null, false);
  const loadAssessment = useCallback(async () => {
    if (!ASSESSMENT_ENABLED || !id) return;
    try {
      setAssessment(await api.assessment(id) ?? null);
      setAssessmentError(null);
    } catch (e) {
      setAssessmentError(friendlyError(e, "Server assessment unavailable."));
    }
  }, [id]);

  useEffect(() => {
    setAssessment(null); setAssessmentError(null);
  }, [id]);
  useEffect(() => {
    if (!ASSESSMENT_ENABLED || !journey) return;
    void loadAssessment();
    if (!live) return;
    const timer = setInterval(() => {
      if (document.visibilityState === "visible") void loadAssessment();
    }, ASSESSMENT_POLL_MS);
    return () => clearInterval(timer);
  }, [journey?.id, live, loadAssessment]);
  const conn = journey?.connections[0];
  const estimate = useMemo(
    () => (conn ? estimateConnection(conn, l1.snapshot, l2.snapshot) : null),
    [conn, l1.snapshot, l2.snapshot]
  );

  async function cancel() {
    setCancelling(true);
    try {
      await api.cancelJourney(id);
      nav("/journeys");
    } catch (e) {
      setError(friendlyError(e, "This journey can't be cancelled."));
      setConfirming(false);
    } finally {
      setCancelling(false);
    }
  }

  if (notFound)
    return (
      <div className="stack">
        <ErrorNote>This journey isn't in your current session. It may have been cancelled, or it was saved in a different browser.</ErrorNote>
        <Link className="btn btn-primary" to="/journeys">Back to my journeys</Link>
      </div>
    );
  if (error && !journey) return <ErrorNote onRetry={load}>{error}</ErrorNote>;
  if (!journey || !conn || !leg1 || !leg2) return <Loading label="Loading journey" />;

  const codes = [leg1.boardingStationCode, leg1.destinationStationCode, leg2.destinationStationCode];
  const refresh = () => { void l1.reload(); void l2.reload(); };
  const assessmentAge = assessment ? Date.now() - Date.parse(assessment.assessedAt) : Infinity;
  const staleAssessment = !Number.isFinite(assessmentAge) || assessmentAge > 20 * 60_000;
  const serverLevel = assessment && !staleAssessment && !assessmentError ? assessment.riskLevel : "UNKNOWN";

  return (
    <div className="stack">
      <div className="lede">
        <div className="lede-row"><RouteLine codes={codes} /><JourneyPill status={journey.status} /></div>
        <h1>{stationLabel(l1.snapshot, leg1.boardingStationCode)} to {stationLabel(l2.snapshot, leg2.destinationStationCode)}</h1>
        <p className="muted">Changing at {stationLabel(l1.snapshot, conn.stationCode)}. Started {fmtDayTime(journey.createdAt)}.</p>
      </div>

      {error && <ErrorNote>{error}</ErrorNote>}
      {justCreated && journey.status === "MONITORING" && (
        <InfoNote>Monitoring has started. Turn on alerts below to get a warning on this device if the change gets risky.</InfoNote>
      )}
      {journey.status === "EXPIRED" && <InfoNote>This journey is past its monitoring window, so it is no longer being watched.</InfoNote>}

      <section className="panel" aria-labelledby="chg">
        <div className="panel-head">
          <h2 id="chg">The change at {conn.stationCode}</h2>
          {ASSESSMENT_ENABLED ? <RiskPill level={serverLevel} /> : estimate && <RiskPill level={estimate.level} />}
        </div>
        {ASSESSMENT_ENABLED && (
          <>
            {assessment ? <>
              <TransferStrip arrival={assessment.expectedArrival} departure={assessment.expectedDeparture}
                requiredMin={durationMinutes(assessment.requiredTransferTime)} level={serverLevel} />
              <div className="facts">
                <div><dt>Prediction confidence</dt><dd>{assessment.predictionConfidence ?? "Unknown"}</dd></div>
                <div><dt>Last assessed</dt><dd>{timeAgo(assessment.assessedAt)}</dd></div>
              </div>
              {(staleAssessment || assessmentError) && <InfoNote>The last server assessment is stale or unavailable. Do not treat it as a current safe connection.</InfoNote>}
            </> : <InfoNote>Waiting for the monitoring service to calculate the first connection assessment.</InfoNote>}
            {assessmentError && <ErrorNote>{assessmentError}</ErrorNote>}
            <button className="btn btn-quiet" onClick={loadAssessment}>Refresh assessment</button>
          </>
        )}
        {!ASSESSMENT_ENABLED && estimate && (
          <>
            <TransferStrip arrival={estimate.arrival} departure={estimate.departure}
              requiredMin={estimate.requiredMin} level={estimate.level} />
            <p>{estimate.note}</p>
            <p className="muted small">Browser estimate only; the server prediction used for notifications is not displayed.</p>
          </>
        )}
        <p className="muted small">
          Planned: arrive {fmtDayTime(conn.scheduledArrival)}, leave {fmtDayTime(conn.scheduledDeparture)}.
        </p>
        <div className="actions row">
          <button className="btn btn-quiet" onClick={refresh} disabled={l1.loading || l2.loading}>
            {l1.loading || l2.loading ? "Refreshing" : "Fetch live train status"}
          </button>
          <span className="muted small">Live train snapshots: {timeAgo(Math.max(l1.fetchedAt ?? 0, l2.fetchedAt ?? 0) || null)}. On-demand to preserve API quota.</span>
        </div>
      </section>

      <AlertsPanel
      key={`alerts-${journey.id}`}
      journey={journey}
      onSubscribed={load}
      />

      <AlternativesPanel
          key={`alternatives-${journey.id}`}
          journey={journey}
      />

      <div className="two legs">
        <LegPanel title="First train" leg={leg1} state={l1} />
        <LegPanel title="Second train" leg={leg2} state={l2} />
      </div>

      {isLiveJourney(journey) && (
        <div className="actions row">
          {confirming ? (
            <>
              <button className="btn btn-danger" onClick={cancel} disabled={cancelling}>{cancelling ? "Cancelling" : "Yes, cancel journey"}</button>
              <button className="btn btn-quiet" onClick={() => setConfirming(false)}>Keep it</button>
            </>
          ) : (
            <button className="btn btn-quiet" onClick={() => setConfirming(true)}>Cancel journey</button>
          )}
        </div>
      )}
    </div>
  );
}

function LegPanel({ title, leg, state }: {
  title: string; leg: JourneyLeg;
  state: { snapshot: TrainRunSnapshot | null; error: string | null; loading: boolean; fetchedAt: number | null; reload: () => void };
}) {
  const snap = state.snapshot;
  const [showAll, setShowAll] = useState(false);

  const segment = useMemo(() => {
    const all = sortedStops(snap);
    const from = findStop(snap, leg.boardingStationCode)?.sequence;
    const to = findStop(snap, leg.destinationStationCode)?.sequence;
    if (from == null || to == null) return all;
    return all.filter((s) => s.sequence >= from && s.sequence <= to);
  }, [snap, leg]);

  const delay = snap?.currentDelayMinutes;
  return (
    <section className="panel" aria-label={title}>
      <div className="panel-head">
        <h2>{title}</h2>
        {snap && <RunPill status={snap.status} />}
      </div>
      <p className="leg-id">
        <strong>{leg.runId.trainNumber}</strong> {snap?.trainName ?? ""}
        <span className="muted small"> started {fmtDay(leg.runId.originDate)}</span>
      </p>
      <p className="muted small">
        Ride from {leg.boardingStationCode} ({fmtDayTime(leg.scheduledBoardingTime)}) to {leg.destinationStationCode} ({fmtDayTime(leg.scheduledArrivalTime)}).
      </p>
      {state.error && <ErrorNote onRetry={state.reload}>{state.error}</ErrorNote>}
      {!snap && !state.error && (state.loading ? <Loading label="Getting live status" /> : <p className="muted small">Live status not loaded. Use Fetch live train status above.</p>)}
      {snap && (
        <>
          <dl className="facts">
            <div><dt>Delay</dt><dd className={delay != null && delay >= 15 ? "bad" : ""}>{delay == null ? "Unknown" : delay <= 0 ? "On time" : fmtMinutes(delay) + " late"}</dd></div>
            <div><dt>Last seen at</dt><dd>{snap.currentStationCode ?? "Not reported"}</dd></div>
            <div><dt>Next stop</dt><dd>{snap.nextStationCode ?? "None"}</dd></div>
            <div><dt>Data</dt><dd>{confidenceText[snap.confidence]}, reported {timeAgo(snap.freshness.lastReportedAt)}</dd></div>
          </dl>
          <StopList stops={showAll ? sortedStops(snap) : segment} highlight={[leg.boardingStationCode, leg.destinationStationCode]}
            currentCode={snap.currentStationCode} collapsible />
          <button className="btn btn-quiet" onClick={() => setShowAll((v) => !v)}>
            {showAll ? "Show only my ride" : "Show the whole route"}
          </button>
        </>
      )}
    </section>
  );
}

function AlertsPanel({ journey, onSubscribed }: { journey: Journey; onSubscribed: () => void }) {
  const toast = useToast();
  const [support, setSupport] = useState<PushSupport | null>(null);
  const [subId, setSubId] = useState<string | null>(getStoredSubscription(journey.id));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => { pushSupport().then(setSupport).catch(() => setSupport("unsupported")); }, []);

  async function enable() {
    setBusy(true); setError(null);
    try {
      const token = await requestPushToken();
      const { subscriptionId } = await api.subscribe(journey.id, token);
      storeSubscription(journey.id, subscriptionId);
      setSubId(subscriptionId);
      toast("Alerts are on", "This device will be warned if your change gets risky.");
      onSubscribed();
    } catch (e) {
      if (e instanceof ApiError) {
        setError(
          e.status === 409 ? "This journey can't take alerts right now. It may not be monitored yet, or the monitoring window has passed."
          : e.status === 401 ? "Your session has not started yet. Reload the page and try again."
          : friendlyError(e, "We couldn't turn on alerts. Try again in a moment.")
        );
      } else {
        setError(e instanceof Error ? e.message : "We couldn't turn on alerts.");
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="alerts">
      <h2 id="alerts">Alerts on this device</h2>
      {journey.status !== "MONITORING" ? (
        <p className="muted">Alerts are available while a journey is being monitored.</p>
      ) : subId ? (
        <p>Alerts are on for this device. We'll notify you when the risk to your change goes up or recovers.</p>
      ) : support === "not-configured" ? (
        <InfoNote>Push alerts need Firebase keys in this app's .env file. See the README, section “Push alerts”.</InfoNote>
      ) : support === "unsupported" ? (
        <InfoNote>This browser can't receive push alerts. Try Chrome, Edge or Firefox on a phone or computer.</InfoNote>
      ) : support === "blocked" ? (
        <InfoNote>Notifications are blocked for this site. Allow them in the browser's site settings, then reload.</InfoNote>
      ) : (
        <>
          <p>Get a notification when your change moves between safe, at risk and likely missed.</p>
          {error && <ErrorNote>{error}</ErrorNote>}
          <div className="actions"><button className="btn btn-primary" onClick={enable} disabled={busy || support == null}>{busy ? "Turning on alerts" : "Turn on alerts"}</button></div>
        </>
      )}
    </section>
  );
}
