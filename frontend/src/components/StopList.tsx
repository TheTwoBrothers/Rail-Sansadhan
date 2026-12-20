import { useState } from "react";
import type { TrainStop } from "../api/types";
import { effArrival, effDeparture, isPassengerStop } from "../lib/stops";
import { fmtTime } from "../lib/time";

function delayText(min: number | null) {
  if (min == null) return null;
  if (min <= 0) return { text: "on time", cls: "ok" };
  return { text: `${min} min late`, cls: min >= 30 ? "bad" : "warn" };
}

interface Props {
  stops: TrainStop[];
  highlight?: string[];
  currentCode?: string | null;
  collapsible?: boolean;
}

/** Vertical timeline of stops with scheduled vs live times. */
export default function StopList({ stops, highlight = [], currentCode, collapsible = false }: Props) {
  const [passengerOnly, setPassengerOnly] = useState(true);
  const rows = passengerOnly ? stops.filter(isPassengerStop) : stops;
  const hl = highlight.map((h) => h.toLowerCase());

  return (
    <div>
      {collapsible && (
        <label className="check">
          <input type="checkbox" checked={passengerOnly} onChange={(e) => setPassengerOnly(e.target.checked)} />
          Only stations where the train stops
        </label>
      )}
      <ol className="stops">
        {rows.map((s) => {
          const arr = effArrival(s);
          const dep = effDeparture(s);
          const d = delayText(s.departureDelayMinutes ?? s.arrivalDelayMinutes);
          const done = s.hasDeparted;
          const here = currentCode && s.stationCode.toLowerCase() === currentCode.toLowerCase();
          return (
            <li key={s.stationCode + s.sequence}
              className={[done ? "done" : "", here ? "here" : "", hl.includes(s.stationCode.toLowerCase()) ? "key" : "", s.diverted ? "diverted" : ""].join(" ")}>
              <span className="stop-dot" aria-hidden />
              <div className="stop-main">
                <span className="stop-name">
                  {s.stationName ?? s.stationCode} <span className="stop-code">{s.stationCode}</span>
                </span>
                <span className="stop-meta">
                  {here && <b>Train is here. </b>}
                  {s.diverted && <b>Diverted. </b>}
                  {s.platformNumber && <>Platform {s.platformNumber}. </>}
                  {s.haltMinutes ? <>Halts {s.haltMinutes} min. </> : null}
                  {s.distanceKm != null && <>{Math.round(s.distanceKm)} km.</>}
                </span>
              </div>
              <div className="stop-times">
                <span className="t">{s.stopType === "ORIGIN" ? fmtTime(dep) : fmtTime(arr)}{s.stopType !== "ORIGIN" && s.stopType !== "DESTINATION" && dep && dep !== arr ? ` / ${fmtTime(dep)}` : ""}</span>
                {d && <span className={`delay ${d.cls}`}>{d.text}</span>}
              </div>
            </li>
          );
        })}
      </ol>
      {rows.length === 0 && <p className="muted">No stops were reported for this train.</p>}
    </div>
  );
}
