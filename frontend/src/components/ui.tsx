import type { ReactNode } from "react";
import type { DataConfidence, JourneyStatus, RiskLevel, TrainRunningStatus } from "../api/types";

type Tone = "safe" | "risk" | "crit" | "unk" | "info";

export function Pill({ tone, children }: { tone: Tone; children: ReactNode }) {
  return <span className={`pill pill-${tone}`}>{children}</span>;
}

export const riskTone: Record<RiskLevel, Tone> = { SAFE: "safe", AT_RISK: "risk", CRITICAL: "crit", UNKNOWN: "unk" };
export const riskLabel: Record<RiskLevel, string> = {
  SAFE: "Connection looks safe", AT_RISK: "Connection at risk", CRITICAL: "Connection likely missed", UNKNOWN: "Can't tell yet",
};
export const RiskPill = ({ level }: { level: RiskLevel }) => <Pill tone={riskTone[level]}>{riskLabel[level]}</Pill>;

const journeyMap: Record<JourneyStatus, [Tone, string]> = {
  CREATED: ["info", "Starting"], MONITORING: ["safe", "Monitoring"],
  COMPLETED: ["unk", "Completed"], CANCELLED: ["unk", "Cancelled"], EXPIRED: ["unk", "Expired"],
};
export const JourneyPill = ({ status }: { status: JourneyStatus }) => <Pill tone={journeyMap[status][0]}>{journeyMap[status][1]}</Pill>;

const runMap: Record<TrainRunningStatus, [Tone, string]> = {
  NOT_STARTED: ["info", "Not started"], RUNNING: ["safe", "Running"], COMPLETED: ["unk", "Journey finished"],
  CANCELLED: ["crit", "Cancelled"], DIVERTED: ["risk", "Diverted"], UNKNOWN: ["unk", "Status unknown"],
};
export const RunPill = ({ status }: { status: TrainRunningStatus }) => <Pill tone={runMap[status][0]}>{runMap[status][1]}</Pill>;

export const confidenceText: Record<DataConfidence, string> = {
  HIGH: "High confidence", MEDIUM: "Medium confidence", LOW: "Low confidence", UNKNOWN: "Confidence unknown",
};

/** Station code styled like a platform sign. */
export const Code = ({ children }: { children: ReactNode }) => <span className="code">{children}</span>;

/** Stations joined by a track line, e.g. CNB — NDLS — JP. */
export function RouteLine({ codes }: { codes: string[] }) {
  return (
    <span className="route" aria-label={codes.join(" to ")}>
      {codes.map((c, i) => (
        <span className="route-node" key={c + i}>
          {i > 0 && <span className="route-track" aria-hidden />}
          <Code>{c}</Code>
        </span>
      ))}
    </span>
  );
}

export function ErrorNote({ children, onRetry }: { children: ReactNode; onRetry?: () => void }) {
  return (
    <div className="note note-crit" role="alert">
      <span>{children}</span>
      {onRetry && <button className="btn btn-quiet" onClick={onRetry}>Try again</button>}
    </div>
  );
}

export const InfoNote = ({ children }: { children: ReactNode }) => <div className="note note-info">{children}</div>;

export const Loading = ({ label = "Loading" }: { label?: string }) => (
  <div className="loading" role="status"><span className="spinner" aria-hidden />{label}</div>
);

export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="empty">
      <h3>{title}</h3>
      {children}
    </div>
  );
}
