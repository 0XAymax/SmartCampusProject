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
}

export interface CreateUserRequest {
  fullName: string;
  email: string;
  temporaryPassword: string;
  role: ManagedRole;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}
