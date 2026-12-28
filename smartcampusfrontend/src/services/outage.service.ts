import { api } from "@/lib/api/client";

export type RoomOutage = {
  id: string;
  classroomId: string;
  startTime: string;
  endTime: string;
  reason: string;
  createdById: string | null;
  createdAt: string;
};

export type CreateRoomOutage = { startTime: string; endTime: string; reason: string };

export const outageService = {
  list: (roomId: string) => api.get<RoomOutage[]>(`/api/classrooms/${roomId}/outages`),
  create: (roomId: string, data: CreateRoomOutage) => api.post<RoomOutage>(`/api/classrooms/${roomId}/outages`, data),
  delete: (roomId: string, id: string) => api.delete<void>(`/api/classrooms/${roomId}/outages/${id}`),
};
