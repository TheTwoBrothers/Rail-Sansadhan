import { useMemo, useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../api/endpoints";
import { friendlyError } from "../api/client";
import type { ConnectionCandidate, TrainRunId, TrainRunSnapshot } from "../api/types";
import TrainRunInput from "../components/TrainRunInput";
import TransferStrip from "../components/TransferStrip";
import { Code, ErrorNote, InfoNote, Loading, RouteLine } from "../components/ui";
import { durationMinutes, fmtDayLong, fmtMinutes, minutesBetween, todayIST } from "../lib/time";
import { effArrival, effDeparture, findStop, isPassengerStop, sortedStops } from "../lib/stops";

interface Found {
  candidates: ConnectionCandidate[];
  live1: TrainRunSnapshot | null;
  live2: TrainRunSnapshot | null;
}

export default function PlanJourney() {
  const nav = useNavigate();
  const [first, setFirst] = useState<TrainRunId>({ trainNumber: "", originDate: todayIST() });
  const [second, setSecond] = useState<TrainRunId>({ trainNumber: "", originDate: todayIST() });
  const [searching, setSearching] = useState(false);
  const [found, setFound] = useState<Found | null>(null);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [picked, setPicked] = useState<string | null>(null);
  const [boarding, setBoarding] = useState("");
  const [destination, setDestination] = useState("");
  const [saving, setSaving] = useState(false);
  const [loadingStops, setLoadingStops] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);

  const formError =
    !first.trainNumber.trim() || !second.trainNumber.trim() ? "Enter both train numbers."
    : !first.originDate || !second.originDate ? "Pick a date for both trains."
    : first.trainNumber.trim() === second.trainNumber.trim() && first.originDate === second.originDate
      ? "Choose two different trains." : null;

  async function search(e: FormEvent) {
    e.preventDefault();
    if (formError) { setSearchError(formError); return; }
    setSearching(true); setSearchError(null); setFound(null); setPicked(null); setSaveError(null); setBoarding(""); setDestination("");
    const a = { ...first, trainNumber: first.trainNumber.trim() };
    const b = { ...second, trainNumber: second.trainNumber.trim() };
    try {
      // Discovery already fetches both trains server-side. Do not repeat those
      // calls automatically just to populate optional station dropdowns.
      const result = await api.discoverConnections({ firstTrain: a, secondTrain: b });
      setFirst(a); setSecond(b);
      setFound({ candidates: result.candidates ?? [], live1: null, live2: null });
    } catch (e) {
      setSearchError(friendlyError(e, "We couldn't look up connections for these trains. Check the numbers and dates."));
    } finally {
      setSearching(false);
    }
  }

  async function loadStationLists() {
    if (!found || loadingStops) return;
    setLoadingStops(true);
    try {
      const [l1, l2] = await Promise.allSettled([
        found.live1 ? Promise.resolve(found.live1) : api.getLive(first.trainNumber, first.originDate),
        found.live2 ? Promise.resolve(found.live2) : api.getLive(second.trainNumber, second.originDate),
      ]);
      setFound(current => current ? {
        ...current,
        live1: l1.status === "fulfilled" ? l1.value : current.live1,
        live2: l2.status === "fulfilled" ? l2.value : current.live2,
      } : current);
    } finally {
      setLoadingStops(false);
    }
  }

  function choose(c: ConnectionCandidate) {
    setPicked(c.stationCode);
    setSaveError(null);
    const s1 = sortedStops(found?.live1).filter(isPassengerStop);
    const s2 = sortedStops(found?.live2).filter(isPassengerStop);
    const ix1 = findStop(found?.live1, c.stationCode)?.sequence ?? Infinity;
    const ix2 = findStop(found?.live2, c.stationCode)?.sequence ?? -Infinity;
    setBoarding(s1.find((s) => s.sequence < ix1)?.stationCode ?? "");
    setDestination([...s2].reverse().find((s) => s.sequence > ix2)?.stationCode ?? "");
  }

  const boardOptions = useMemo(() => {
    if (!picked) return [];
    const seq = findStop(found?.live1, picked)?.sequence ?? Infinity;
    return sortedStops(found?.live1).filter((s) => isPassengerStop(s) && s.sequence < seq);
  }, [found, picked]);

  const destOptions = useMemo(() => {
    if (!picked) return [];
    const seq = findStop(found?.live2, picked)?.sequence ?? -Infinity;
    return sortedStops(found?.live2).filter((s) => isPassengerStop(s) && s.sequence > seq);
  }, [found, picked]);

  async function register() {
    if (!picked) return;
    setSaving(true); setSaveError(null);
    try {
      const j = await api.registerJourney({
        firstTrain: first, secondTrain: second,
        boardingStationCode: boarding.trim().toUpperCase(),
        interchangeStationCode: picked,
        destinationStationCode: destination.trim().toUpperCase(),
      });
      nav(`/journeys/${j.id}`, { state: { justCreated: true } });
    } catch (err) {
      setSaveError(friendlyError(err, "We couldn't start monitoring this journey. Check the stations and try again."));
    } finally {
      setSaving(false);
    }
  }

  const stationName = (snap: TrainRunSnapshot | null, code: string) => findStop(snap, code)?.stationName ?? code;
  const readyToSave = Boolean(picked && boarding.trim() && destination.trim() && boarding.trim().toUpperCase() !== picked && destination.trim().toUpperCase() !== picked);

  return (
    <div className="stack">
      <div className="lede">
        <h1>Will you make your change?</h1>
        <p>Enter the two trains you'll ride. We find where they meet, watch both trains, and warn you if the change gets risky.</p>
      </div>

      <section className="panel" aria-labelledby="s1">
        <h2 id="s1"><span className="step">1</span>Your two trains</h2>
        <form onSubmit={search} noValidate>
          <div className="two">
            <TrainRunInput idPrefix="t1" legend="First train" value={first} onChange={setFirst} />
            <TrainRunInput idPrefix="t2" legend="Second train" value={second} onChange={setSecond} />
          </div>
          {searchError && <ErrorNote>{searchError}</ErrorNote>}
          <div className="actions">
            <button className="btn btn-primary" disabled={searching || loadingStops}>{searching ? "Finding connections" : "Find connections"}</button>
          </div>
        </form>
      </section>

      {searching && <Loading label="Looking up both trains" />}

      {found && (
        <section className="panel" aria-labelledby="s2">
          <h2 id="s2"><span className="step">2</span>Where you change trains</h2>
          {found.candidates.length === 0 ? (
            <InfoNote>
              These two trains don't share a station where you can change. Check the train numbers, or whether the second train runs on the date you picked.
            </InfoNote>
          ) : (
            <>
              <p className="muted">Choose the station where you'll step off the first train and onto the second.</p>
              <div className="cands" role="radiogroup" aria-label="Interchange stations">
                {found.candidates.map((c) => {
                  const arr = effArrival(c.firstTrainStop);
                  const dep = effDeparture(c.secondTrainStop);
                  const sched = durationMinutes(c.scheduledTransferWindow);
                  const est = durationMinutes(c.estimatedTransferWindow) ?? minutesBetween(arr, dep);
                  const worse = sched != null && est != null && est < sched;
                  const on = picked === c.stationCode;
                  return (
                    <button type="button" role="radio" aria-checked={on} key={c.stationCode}
                      className={`cand ${on ? "on" : ""}`} onClick={() => choose(c)}>
                      <span className="cand-head">
                        <span className="cand-name">{c.stationName ?? stationName(found.live1, c.stationCode)}</span>
                        <Code>{c.stationCode}</Code>
                      </span>
                      <TransferStrip arrival={arr} departure={dep} level={est != null && est < 0 ? "CRITICAL" : "UNKNOWN"} />
                      <span className="cand-foot">
                        Planned gap {fmtMinutes(sched)}.{" "}
                        <b className={worse ? "bad" : ""}>Right now {fmtMinutes(est)}.</b>
                      </span>
                    </button>
                  );
                })}
              </div>
            </>
          )}
        </section>
      )}

      {found && picked && (
        <section className="panel" aria-labelledby="s3">
          <h2 id="s3"><span className="step">3</span>Where you get on and off</h2>
          <div className="two">
            <StationPick id="board" label={`Board the first train at`} value={boarding} onChange={setBoarding}
              options={boardOptions.map((s) => ({ code: s.stationCode, name: s.stationName }))} />
            <StationPick id="dest" label={`Leave the second train at`} value={destination} onChange={setDestination}
              options={destOptions.map((s) => ({ code: s.stationCode, name: s.stationName }))} />
          </div>
          {(!found.live1 || !found.live2) && (
            <InfoNote>Enter the boarding and destination station codes, or load the station lists below.</InfoNote>
          )}
          {(!found.live1 || !found.live2) && <div className="actions"><button className="btn btn-quiet" onClick={loadStationLists} disabled={loadingStops}>{loadingStops ? "Loading stations…" : "Load station lists (optional)"}</button></div>}
          {readyToSave && (
            <div className="review">
              <RouteLine codes={[boarding.toUpperCase(), picked, destination.toUpperCase()]} />
              <p>
                Train {first.trainNumber} on {fmtDayLong(first.originDate)}, then train {second.trainNumber} on {fmtDayLong(second.originDate)}.
              </p>
            </div>
          )}
          {saveError && <ErrorNote>{saveError}</ErrorNote>}
          <div className="actions">
            <button className="btn btn-primary" disabled={!readyToSave || saving} onClick={register}>
              {saving ? "Starting monitoring" : "Start monitoring"}
            </button>
          </div>
        </section>
      )}
    </div>
  );
}

function StationPick({ id, label, value, onChange, options }: {
  id: string; label: string; value: string; onChange: (v: string) => void;
  options: { code: string; name: string | null }[];
}) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {options.length > 0 ? (
        <select id={id} value={value} onChange={(e) => onChange(e.target.value)}>
          <option value="">Choose a station</option>
          {options.map((o) => (
            <option key={o.code} value={o.code}>{o.name ? `${o.name} (${o.code})` : o.code}</option>
          ))}
        </select>
      ) : (
        <input id={id} value={value} maxLength={8} placeholder="Station code" onChange={(e) => onChange(e.target.value.toUpperCase())} />
      )}
    </div>
  );
}

