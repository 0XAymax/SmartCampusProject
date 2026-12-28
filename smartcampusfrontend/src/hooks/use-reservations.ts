"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError } from "@/lib/api/client";
import { queryKeys } from "@/lib/query/keys";
import type { MoveReservation, ReservationDecision } from "@/lib/types/reservation.types";
import { reservationService } from "@/services/reservation.service";

export function useAllReservations() {
  return useQuery({ queryKey: queryKeys.reservations.all, queryFn: reservationService.all, staleTime: 0, refetchOnWindowFocus: true });
}

export function useMoveReservation(id: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (data: MoveReservation) => reservationService.move(id, data),
    onSuccess: reservation => client.setQueryData(queryKeys.reservations.detail(id), reservation),
    onSettled: () => {
      client.invalidateQueries({ queryKey: queryKeys.reservations.detail(id) });
      client.invalidateQueries({ queryKey: queryKeys.reservations.all });
      client.invalidateQueries({ queryKey: queryKeys.reservations.pending });
    },
  });
}

export function useAdminCancelReservation(id: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => reservationService.adminCancel(id),
    onSuccess: reservation => client.setQueryData(queryKeys.reservations.detail(id), reservation),
    onSettled: () => {
      client.invalidateQueries({ queryKey: queryKeys.reservations.detail(id) });
      client.invalidateQueries({ queryKey: queryKeys.reservations.all });
      client.invalidateQueries({ queryKey: queryKeys.reservations.pending });
    },
  });
}

export function usePendingReservations() {
  return useQuery({
    queryKey: queryKeys.reservations.pending,
    queryFn: reservationService.pending,
    staleTime: 0,
    refetchOnWindowFocus: true,
  });
}

export function useReservation(id: string) {
  return useQuery({
    queryKey: queryKeys.reservations.detail(id),
    queryFn: () => reservationService.getById(id),
    enabled: Boolean(id),
    staleTime: 0,
    refetchOnWindowFocus: true,
  });
}

export function useReservationDecision(id: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (decision: ReservationDecision) => reservationService.decide(id, decision),
    onMutate: async () => {
      await queryClient.cancelQueries({ queryKey: queryKeys.reservations.detail(id) });
    },
    onSuccess: (reservation) => {
      queryClient.setQueryData(queryKeys.reservations.detail(id), reservation);
      queryClient.invalidateQueries({ queryKey: queryKeys.reservations.pending });
      queryClient.invalidateQueries({ queryKey: queryKeys.reservations.all });
    },
    onError: (error) => {
      if (error instanceof ApiError && (error.status === 409 || error.status === 404)) {
        queryClient.invalidateQueries({ queryKey: queryKeys.reservations.detail(id) });
        queryClient.invalidateQueries({ queryKey: queryKeys.reservations.pending });
        queryClient.invalidateQueries({ queryKey: queryKeys.reservations.all });
      }
    },
  });
}
