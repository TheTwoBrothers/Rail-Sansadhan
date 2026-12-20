import type { RiskLevel } from "../api/types";
import { fmtMinutes, fmtTime, minutesBetween } from "../lib/time";

interface Props {
  arrival: string | null;
  departure: string | null;
  requiredMin?: number | null;
  level?: RiskLevel;
  arrivalLabel?: string;
  departureLabel?: string;
}

/** The change at the interchange, drawn as a stretch of platform:
 *  the hatched part is the time you need, the solid part is what is left. */
export default function TransferStrip({
  arrival, departure, requiredMin = null, level = "UNKNOWN",
  arrivalLabel = "First train arrives", departureLabel = "Second train leaves",
}: Props) {
  const window = minutesBetween(arrival, departure);
  if (window == null) {
    return <p className="muted">Arrival or departure time is missing, so the change can't be drawn yet.</p>;
  }
  const need = requiredMin ?? 0;
  const short = window < need || window <= 0;
  const needPct = short ? 100 : window === 0 ? 0 : Math.min(100, (need / window) * 100);
  const slack = requiredMin == null ? null : window - need;

  return (
    <figure className={`strip strip-${level.toLowerCase()}`}>
      <div className="strip-ends">
        <div><span className="strip-time">{fmtTime(arrival)}</span><span className="strip-cap">{arrivalLabel}</span></div>
        <div className="strip-right"><span className="strip-time">{fmtTime(departure)}</span><span className="strip-cap">{departureLabel}</span></div>
      </div>
      <div className="strip-bar" role="img"
        aria-label={`${fmtMinutes(window)} between trains${requiredMin != null ? `, ${fmtMinutes(need)} needed` : ""}`}>
        {need > 0 && <span className="strip-need" style={{ width: `${needPct}%` }} />}
        {!short && <span className="strip-spare" />}
      </div>
      <figcaption>
        <strong>{fmtMinutes(Math.max(window, 0))} between trains</strong>
        {requiredMin != null && (
          <span>
            {" "}
            {slack != null && slack >= 0 ? `Needs ${fmtMinutes(need)}, so ${fmtMinutes(slack)} to spare.` : `Needs ${fmtMinutes(need)}, so ${fmtMinutes(-(slack ?? 0))} short.`}
          </span>
        )}
      </figcaption>
    </figure>
  );
}
