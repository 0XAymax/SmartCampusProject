import type { Enrolment, Programme } from "@/lib/students/studies";

export type UserRole = "PENDING" | "STUDENT" | "TEACHER" | "ADMINISTRATOR" | "SUPERADMIN";
export type ManagedRole = "STUDENT" | "TEACHER";

export interface User {
  id: string;
  fullName: string;
  email: string;
  role: UserRole;
  clubManager: boolean;
  enabled: boolean;
  mustChangePassword: boolean;
  createdAt: string;
  /** Studies are null for accounts that are not students, and for students without a programme yet. */
  massarCode: string | null;
  programme: Programme | null;
  studyYear: number | null;
  enrolment: Enrolment | null;
}

export interface CreateUserRequest {
  fullName: string;
  email: string;
  temporaryPassword: string;
  role: ManagedRole;
  /** Required for students, refused for teachers. */
  massarCode?: string;
  programme?: Programme;
  studyYear?: number;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}
