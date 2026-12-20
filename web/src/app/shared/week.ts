/*
 * Date helpers for the stats page's week picker. They work in the browser's local time and
 * build YYYY-MM-DD strings by hand: Date.toISOString() converts to UTC first, which can shift
 * the day by one for anyone east or west of Greenwich.
 */

/** A Date at local midnight -> "YYYY-MM-DD". */
export function toIsoDate(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/** "YYYY-MM-DD" -> a Date at local midnight. (new Date("2026-12-14") would be UTC midnight.) */
export function parseIsoDate(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d);
}

/** Adds days to an ISO date: addDays("2026-12-14", 7) -> "2026-12-21". */
export function addDays(iso: string, days: number): string {
  const date = parseIsoDate(iso);
  date.setDate(date.getDate() + days);
  return toIsoDate(date);
}

/** The Monday on or before an ISO date. The stats page always asks the API for Monday weeks. */
export function mondayOf(iso: string): string {
  // getDay(): Sunday 0, Monday 1 ... Saturday 6. Days since Monday: Sunday 6, Monday 0, ...
  const daysSinceMonday = (parseIsoDate(iso).getDay() + 6) % 7;
  return addDays(iso, -daysSinceMonday);
}

/** Today in local time, as "YYYY-MM-DD". */
export function today(): string {
  return toIsoDate(new Date());
}
