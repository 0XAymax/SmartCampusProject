"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { queryKeys } from "@/lib/query/keys";
import type { CreateReservation, InvitationStatus } from "@/lib/types/reservation.types";
import { reservationService } from "@/services/reservation.service";

export function useMyReservations(userId: string) {
  return useQuery({ queryKey: queryKeys.reservations.mine(userId), queryFn: reservationService.mine, enabled: !!userId, staleTime: 0, refetchOnWindowFocus: true });
}

export function useMyInvitations(userId: string) {
  return useQuery({ queryKey: queryKeys.reservations.invitations(userId), queryFn: reservationService.invitations, enabled: !!userId, staleTime: 0, refetchOnWindowFocus: true });
}

export function useMyReservation(userId: string, id: string) {
  return useQuery({ queryKey: queryKeys.reservations.personalDetail(userId, id), queryFn: () => reservationService.getById(id), enabled: !!userId && !!id, staleTime: 0, refetchOnWindowFocus: true });
}

export function useReservationOptions(userId: string, start: string, end: string) {
  const classrooms = useQuery({ queryKey: queryKeys.reservations.availableClassrooms(userId, start, end), queryFn: ({ signal }) => reservationService.availableClassrooms(start, end, signal), enabled: !!userId && !!start && !!end, staleTime: 0, refetchOnWindowFocus: true, retry: false });
  const attendees = useQuery({ queryKey: queryKeys.reservations.attendeeOptions(userId), queryFn: reservationService.attendeeOptions, enabled: !!userId, staleTime: 0, refetchOnWindowFocus: true });
  return { classrooms, attendees };
}

export function usePersonalActions(userId: string) {
  const client = useQueryClient();
  const refresh = () => client.invalidateQueries({ queryKey: queryKeys.reservations.personal(userId) });
  const create = useMutation({ mutationFn: (data: CreateReservation) => reservationService.create(data), onSuccess: refresh });
  const cancel = useMutation({ mutationFn: reservationService.cancel, onSettled: refresh });
  const respond = useMutation({
    mutationFn: ({ id, status }: { id: string; status: Extract<InvitationStatus, "ACCEPTED" | "DECLINED"> }) => reservationService.respond(id, status),
    onSettled: refresh,
  });
  return { create, cancel, respond };
}
