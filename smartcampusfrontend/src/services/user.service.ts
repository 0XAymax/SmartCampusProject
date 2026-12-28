import { api } from "@/lib/api/client";
import type { CreateUserRequest, ManagedRole, User } from "@/lib/types/user.types";

export const userService = {
  me: () => api.get<User>("/api/users/me"),
  deleteMe: () => api.delete<void>("/api/users/me"),
  list: () => api.get<User[]>("/api/users"),
  create: (data: CreateUserRequest) => api.post<User>("/api/users", data),
  setRole: (id: string, role: ManagedRole) => api.patch<User>(`/api/users/${id}/role`, { role }),
  setEnabled: (id: string, enabled: boolean) => api.patch<User>(`/api/users/${id}/status`, { enabled }),
};
