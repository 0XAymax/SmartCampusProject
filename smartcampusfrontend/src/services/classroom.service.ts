import { api } from "@/lib/api/client";
import type { Classroom, ClassroomRequest } from "@/lib/types/classroom.types";

const BASE = "/api/classrooms";

export const classroomService = {
  getAll: () => api.get<Classroom[]>(BASE),
  getById: (id: string) => api.get<Classroom>(`${BASE}/${id}`),
  create: (data: ClassroomRequest) => api.post<Classroom>(BASE, data),
  update: (id: string, data: ClassroomRequest) => api.put<Classroom>(`${BASE}/${id}`, data),
  delete: (id: string) => api.delete<void>(`${BASE}/${id}`),
};
