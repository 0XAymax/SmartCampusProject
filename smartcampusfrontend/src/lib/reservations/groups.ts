import { PROGRAMMES, YEAR_LABELS, type Programme } from "@/lib/students/studies";
import type { ReservationAttendeeOption } from "@/lib/types/reservation.types";

export type AttendeeGroup = Programme | "TEACHERS";

export interface GroupFilter {
  groups: AttendeeGroup[];
  /** Applied to every chosen programme; empty means all years. Teachers have no year. */
  years: number[];
}

/** The highest year of the chosen programmes; 0 when none of them has years. */
export function lastYear(groups: AttendeeGroup[]): number {
  return Math.max(0, ...PROGRAMMES.filter((programme) => groups.includes(programme.code)).map((programme) => programme.years));
}

export function isInGroups(person: ReservationAttendeeOption, { groups, years }: GroupFilter): boolean {
  if (person.role === "TEACHER") return groups.includes("TEACHERS");
  return !!person.programme && groups.includes(person.programme) && (!years.length || years.includes(person.studyYear ?? 0));
}

/** Drops chosen years that no longer exist for the chosen programmes. */
export function normalizeFilter(filter: GroupFilter): GroupFilter {
  const last = lastYear(filter.groups);
  return { groups: filter.groups, years: filter.years.filter((year) => year <= last) };
}

export function groupLabel(person: ReservationAttendeeOption): string {
  if (person.role === "TEACHER") return "Teacher";
  if (!person.programme || !person.studyYear) return "Student";
  return person.programme === "API" ? `API${person.studyYear}` : `${person.programme}, ${YEAR_LABELS[person.studyYear - 1]}`;
}

/** Lower case without accents, so that "Elea" finds "Éléa". */
export function searchKey(value: string): string {
  return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
}
