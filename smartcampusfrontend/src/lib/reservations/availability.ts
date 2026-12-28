export type AvailabilityWindow =
  | { kind: "incomplete" | "invalid"; message: string }
  | { kind: "ready"; startTime: string; endTime: string };

export function availabilityWindow(start: string, end: string, maxHours: number, now: number): AvailabilityWindow {
  if (!start || !end || !now) return { kind: "incomplete", message: "Choose a start and end time to see available classrooms." };
  const from = new Date(start).getTime();
  const to = new Date(end).getTime();
  if (!Number.isFinite(from) || !Number.isFinite(to) || from <= now || to <= from) {
    return { kind: "invalid", message: "Choose a future start time and an end time after it." };
  }
  if (from % 60000 || to % 60000) return { kind: "invalid", message: "Choose times with whole-minute precision." };
  if (to - from > maxHours * 3600000) return { kind: "invalid", message: `Your maximum session duration is ${maxHours} hours.` };
  return { kind: "ready", startTime: new Date(from).toISOString(), endTime: new Date(to).toISOString() };
}
