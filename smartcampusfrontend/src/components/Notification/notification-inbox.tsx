"use client";

import { useState } from "react";
import Link from "next/link";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { formatReservationDate } from "@/components/Reservation/reservation-display";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useNotifications, useNotificationActions } from "@/hooks/use-notifications";

export function NotificationInbox({ audience }: { audience: "admin" | "member" }) {
  const { data: user } = useCurrentUser();
  const [page, setPage] = useState(0);
  const inbox = useNotifications(user?.id ?? "", page);
  const actions = useNotificationActions(user?.id ?? "");
  const reservationBase = audience === "admin" ? "/admin/dashboard/reservations" : "/portal/dashboard/reservations";

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div><h2 className="text-display-sm">Notifications</h2><p className="mt-1 text-sm text-muted-foreground">Updates about your reservations.</p></div>
      <Button variant="outline" disabled={!inbox.data?.unreadCount || actions.markAllRead.isPending} onClick={() => actions.markAllRead.mutate()}>Mark all as read</Button>
    </div>
    {inbox.isPending && <p>Loading notifications…</p>}
    {inbox.isError && <div role="alert"><p>Could not load notifications.</p><Button variant="outline" onClick={() => inbox.refetch()}>Try again</Button></div>}
    {inbox.data && <>
      {inbox.data.items.length === 0 ? <p className="rounded-lg border border-dashed p-10 text-center text-sm text-muted-foreground">No notifications on this page.</p> :
        <ul className="divide-y overflow-hidden rounded-xl border bg-card">{inbox.data.items.map(item => <li key={item.id} className="flex flex-wrap items-start justify-between gap-4 p-5 data-[unread=true]:bg-clay-muted/25" data-unread={!item.read}>
          <div className="min-w-0 space-y-1"><p className="font-medium">{item.title} {!item.read && <Badge variant="accent" className="ml-1">Unread</Badge>}</p><p className="break-words text-sm">{item.body}</p><p className="text-xs text-muted-foreground">{formatReservationDate(item.createdAt)}</p></div>
          <div className="flex gap-2">{item.reservationId && <Button size="sm" variant="outline" asChild><Link href={`${reservationBase}/${item.reservationId}`}>View reservation</Link></Button>}{!item.read && <Button size="sm" variant="outline" disabled={actions.markRead.isPending} onClick={() => actions.markRead.mutate(item.id)}>Mark as read</Button>}</div>
        </li>)}</ul>}
      <div className="flex items-center gap-3"><Button variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button><span className="text-sm">Page {page + 1}</span><Button variant="outline" disabled={!inbox.data.hasNext} onClick={() => setPage(page + 1)}>Next</Button></div>
    </>}
  </main>;
}
