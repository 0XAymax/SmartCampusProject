"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { notificationService } from "@/services/notification.service";

export const notificationKey = (userId: string) => ["notifications", userId] as const;

export function useNotifications(userId: string, page = 0) {
  return useQuery({
    queryKey: [...notificationKey(userId), page],
    queryFn: () => notificationService.inbox(page),
    enabled: !!userId,
    staleTime: 0,
    refetchInterval: 30000,
    refetchOnWindowFocus: true,
    retry: false,
  });
}

export function useNotificationActions(userId: string) {
  const client = useQueryClient();
  const refresh = () => client.invalidateQueries({ queryKey: notificationKey(userId) });
  return {
    markRead: useMutation({ mutationFn: notificationService.markRead, onSettled: refresh }),
    markAllRead: useMutation({ mutationFn: notificationService.markAllRead, onSettled: refresh }),
  };
}
