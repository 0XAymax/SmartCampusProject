import { api } from "@/lib/api/client";

export type Notification = {
  id: string;
  reservationId: string | null;
  title: string;
  body: string;
  read: boolean;
  createdAt: string;
};

export type NotificationInbox = { items: Notification[]; hasNext: boolean; unreadCount: number };

export const notificationService = {
  inbox: (page: number) => api.get<NotificationInbox>("/api/notifications", { params: { page } }),
  markRead: (id: string) => api.patch<void>(`/api/notifications/${id}/read`),
  markAllRead: () => api.patch<void>("/api/notifications/read-all"),
};
