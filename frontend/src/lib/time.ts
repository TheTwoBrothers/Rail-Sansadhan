import type { DurationValue } from "../api/types";

// Indian Railways runs on IST, whatever the viewer's device clock says.
const TZ = "Asia/Kolkata";

const timeFmt = new Intl.DateTimeFormat("en-IN", { timeZone: TZ, hour: "2-digit", minute: "2-digit", hour12: false });
const dayFmt = new Intl.DateTimeFormat("en-IN", { timeZone: TZ, day: "numeric", month: "short" });
const dayLongFmt = new Intl.DateTimeFormat("en-IN", { timeZone: TZ, weekday: "short", day: "numeric", month: "short", year: "numeric" });
const isoDayFmt = new Intl.DateTimeFormat("en-CA", { timeZone: TZ, year: "numeric", month: "2-digit", day: "2-digit" });

export const todayIST = () => isoDayFmt.format(new Date());
export const fmtTime = (iso?: string | null) => (iso ? timeFmt.format(new Date(iso)) : "–");
export const fmtDay = (iso?: string | null) => (iso ? dayFmt.format(new Date(iso)) : "–");
export const fmtDayLong = (isoDate: string) => dayLongFmt.format(new Date(isoDate + "T00:00:00+05:30"));
export const fmtDayTime = (iso?: string | null) => (iso ? `${fmtDay(iso)}, ${fmtTime(iso)}` : "–");

/** Accepts "PT1H5M", "PT35M" or a number of seconds (Jackson's timestamp mode). */
export function durationMinutes(v: DurationValue | undefined): number | null {
  if (v == null) return null;
  if (typeof v === "number") return Math.round(v / 60);
  const m = /^(-)?P(?:(-?\d+)D)?(?:T(?:(-?\d+)H)?(?:(-?\d+)M)?(?:(-?\d+(?:\.\d+)?)S)?)?$/.exec(v.trim());
  if (!m) {
    const n = Number(v);
    return Number.isFinite(n) ? Math.round(n / 60) : null;
  }
  const total =
    Number(m[2] ?? 0) * 1440 + Number(m[3] ?? 0) * 60 + Number(m[4] ?? 0) + Number(m[5] ?? 0) / 60;
  return Math.round(m[1] ? -total : total);
}

export function minutesBetween(a?: string | null, b?: string | null): number | null {
  if (!a || !b) return null;
  return Math.round((new Date(b).getTime() - new Date(a).getTime()) / 60000);
}

export function fmtMinutes(min: number | null | undefined): string {
  if (min == null) return "–";
  const abs = Math.abs(min);
  const h = Math.floor(abs / 60);
  const m = abs % 60;
  const s = h ? (m ? `${h} h ${m} min` : `${h} h`) : `${m} min`;
  return min < 0 ? `-${s}` : s;
}

export function timeAgo(from: number | string | null | undefined): string {
  if (from == null) return "never";
  const t = typeof from === "number" ? from : new Date(from).getTime();
  const min = Math.round((Date.now() - t) / 60000);
  if (min < 1) return "just now";
  if (min < 60) return `${min} min ago`;
  const h = Math.floor(min / 60);
  return h < 24 ? `${h} h ago` : `${Math.floor(h / 24)} d ago`;
}
