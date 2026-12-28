"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { outageService, type CreateRoomOutage } from "@/services/outage.service";

const key = (roomId: string) => ["room-outages", roomId] as const;

export function useOutages(roomId: string) {
  return useQuery({ queryKey: key(roomId), queryFn: () => outageService.list(roomId), enabled: !!roomId, staleTime: 0, refetchOnWindowFocus: true });
}

export function useOutageActions(roomId: string) {
  const client = useQueryClient();
  const refresh = () => {
    client.invalidateQueries({ queryKey: key(roomId) });
    client.invalidateQueries({ queryKey: ["reservation-options"] });
  };
  return {
    create: useMutation({ mutationFn: (data: CreateRoomOutage) => outageService.create(roomId, data), onSettled: refresh }),
    remove: useMutation({ mutationFn: (id: string) => outageService.delete(roomId, id), onSettled: refresh }),
  };
}
