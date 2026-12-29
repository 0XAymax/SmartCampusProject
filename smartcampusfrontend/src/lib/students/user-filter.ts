import { searchKey } from "@/lib/reservations/groups";
import type { Programme } from "@/lib/students/studies";
import type { User, UserRole } from "@/lib/types/user.types";

export interface UserFilter {
  search: string;
  /** NONE finds students without a programme. */
  programme: Programme | "NONE" | "";
  year: string;
  role: UserRole | "";
  status: "ENABLED" | "DISABLED" | "GRADUATED" | "EXPELLED" | "";
}

export const emptyUserFilter: UserFilter = { search: "", programme: "", year: "", role: "", status: "" };

/** Enrolled students who have no programme yet. */
export function needsStudies(user: User): boolean {
  return user.role === "STUDENT" && user.enrolment === "ENROLLED" && !user.programme;
}

function statusOf(user: User) {
  if (user.enrolment === "GRADUATED" || user.enrolment === "EXPELLED") return user.enrolment;
  return user.enabled ? "ENABLED" : "DISABLED";
}

/** Matching users, sorted by name. */
export function filterUsers(users: User[], { search, programme, year, role, status }: UserFilter): User[] {
  const key = searchKey(search);
  return users.filter((user) =>
    (!programme || (programme === "NONE" ? needsStudies(user) : user.programme === programme))
    && (!year || user.studyYear === Number(year))
    && (!role || user.role === role)
    && (!status || statusOf(user) === status)
    && (!key || [user.fullName, user.email, user.massarCode ?? ""].some((value) => searchKey(value).includes(key))))
    .sort((a, b) => a.fullName.localeCompare(b.fullName));
}
