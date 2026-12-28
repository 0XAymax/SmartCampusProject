import { api } from "@/lib/api/client";
import type { CreateReservation, MoveReservation, InvitationStatus, Reservation, ReservationAttendeeOption, ReservationClassroomOption, ReservationDecision, ReservationInvitation } from "@/lib/types/reservation.types";

const BASE = "/api/reservations";

export const reservationService = {
  all: () => api.get<Reservation[]>(BASE),
  move: (id: string, data: MoveReservation) => api.patch<Reservation>(`${BASE}/${encodeURIComponent(id)}/move`, data),
  adminCancel: (id: string) => api.patch<Reservation>(`${BASE}/${encodeURIComponent(id)}/admin-cancel`),
  pending: () => api.get<Reservation[]>(`${BASE}/pending`),
  mine: () => api.get<Reservation[]>(`${BASE}/mine`),
  invitations: () => api.get<ReservationInvitation[]>(`${BASE}/invitations`),
  classroomOptions: () => api.get<ReservationClassroomOption[]>(`${BASE}/classrooms`),
  availableClassrooms: (startTime: string, endTime: string, signal?: AbortSignal) => api.get<ReservationClassroomOption[]>(`${BASE}/classrooms/available`, { params: { startTime, endTime }, signal }),
  attendeeOptions: () => api.get<ReservationAttendeeOption[]>(`${BASE}/attendees`),
  create: (data: CreateReservation) => api.post<Reservation>(BASE, data),
  cancel: (id: string) => api.patch<Reservation>(`${BASE}/${encodeURIComponent(id)}/cancel`),
  respond: (id: string, status: Extract<InvitationStatus, "ACCEPTED" | "DECLINED">) =>
    api.patch<ReservationInvitation>(`${BASE}/invitations/${encodeURIComponent(id)}`, { status }),
  getById: (id: string) => api.get<Reservation>(`${BASE}/${encodeURIComponent(id)}`),
  decide: (id: string, decision: ReservationDecision) =>
    api.patch<Reservation>(`${BASE}/${encodeURIComponent(id)}/decision`, decision),
};
