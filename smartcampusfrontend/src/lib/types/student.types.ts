import type { Enrolment, Programme } from "@/lib/students/studies";

export interface Studies {
  massarCode: string;
  programme: Programme;
  studyYear: number;
}

export interface UpdateStudiesRequest extends Studies {
  enrolment: Enrolment;
}

/** One line of the file; every value is sent as typed. */
export interface StudentImportRow {
  line: number;
  massarCode: string;
  lastName: string;
  firstName: string;
  email: string;
  programme: string;
  year: string;
  status: string;
}

export type ImportChange = "NEW" | "MOVE_UP" | "REPEAT" | "OTHER_CHANGE" | "RE_ENROLLED" | "GRADUATED" | "EXPELLED" | "UNCHANGED" | "PROBLEM";

export interface ImportSituation {
  programme: Programme | null;
  studyYear: number | null;
  enrolment: Enrolment;
}

export interface ImportLine {
  line: number;
  massarCode: string;
  fullName: string;
  change: ImportChange;
  before: ImportSituation | null;
  after: ImportSituation | null;
  problem: string | null;
}

export interface ImportReport {
  counts: Partial<Record<ImportChange, number>>;
  lines: ImportLine[];
  notInFile: { massarCode: string | null; fullName: string; programme: Programme | null; studyYear: number | null }[];
}

export interface ImportResult {
  counts: Partial<Record<ImportChange, number>>;
  skipped: ImportLine[];
  newAccounts: { massarCode: string; fullName: string; email: string; temporaryPassword: string }[];
}
