import { api } from "@/lib/api/client";

export interface Club {
  id: string;
  name: string;
  managerId: string | null;
  managerName: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}
export interface ClubInput { name: string; managerId: string | null; active: boolean }

export const clubService = {
  list: () => api.get<Club[]>("/api/clubs"),
  mine: () => api.get<Club[]>("/api/clubs/mine"),
  create: (input: ClubInput) => api.post<Club>("/api/clubs", input),
  update: (id: string, input: ClubInput) => api.put<Club>(`/api/clubs/${id}`, input),
};
