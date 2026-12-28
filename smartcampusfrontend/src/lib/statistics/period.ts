/** A reporting period in ISO dates. Both days are included. */
export interface Period {
  from: string;
  to: string;
}

const DAY_MS = 86_400_000;
export const MAX_PERIOD_DAYS = 366;

const campusDate = new Intl.DateTimeFormat("en-CA", {
  timeZone: "Africa/Casablanca", year: "numeric", month: "2-digit", day: "2-digit",
});

/** The current day on campus, whatever the device's timezone. */
export function campusToday(now: number) {
  return campusDate.format(new Date(now));
}

export function addDays(date: string, days: number) {
  return new Date(Date.parse(`${date}T00:00:00Z`) + days * DAY_MS).toISOString().slice(0, 10);
}

/** The last `days` complete days, matching the API's default period. */
export function lastDays(days: number, today: string): Period {
  return { from: addDays(today, -days), to: addDays(today, -1) };
}

export function periodError({ from, to }: Period) {
  const start = Date.parse(`${from}T00:00:00Z`);
  const end = Date.parse(`${to}T00:00:00Z`);
  if (!Number.isFinite(start) || !Number.isFinite(end)) return "Choose a start and an end date.";
  if (end < start) return "The end date must not be before the start date.";
  if ((end - start) / DAY_MS + 1 > MAX_PERIOD_DAYS) return `The period can last at most ${MAX_PERIOD_DAYS} days.`;
  return null;
}

/** The API excludes the `to` day, so it is sent as the following one. */
export function toApiPeriod({ from, to }: Period) {
  return { from, to: addDays(to, 1) };
}
