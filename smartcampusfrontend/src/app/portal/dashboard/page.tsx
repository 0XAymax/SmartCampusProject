"use client";

import Link from "next/link";
import { CalendarCheck, MailOpen, Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useCurrentTime } from "@/hooks/use-current-time";
import { useMyReservations } from "@/hooks/use-personal-reservations";

export default function MemberDashboard() {
  const { data: user } = useCurrentUser();
  const now = useCurrentTime();
  const reservations = useMyReservations(user?.id ?? "");
  const items = reservations.data ?? [];
  const invitations = items.filter(item => item.organizerId !== user?.id && item.attendees.some(a => a.userId === user?.id && a.status === "PENDING") && (item.status === "APPROVED" || item.status === "PENDING_APPROVAL") && new Date(item.startTime).getTime() > now);
  const upcoming = items.filter(item => (item.status === "APPROVED" || item.status === "PENDING_APPROVAL") && new Date(item.startTime).getTime() > now && item.attendees.some(a => a.userId === user?.id && a.status === "ACCEPTED"));

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-start justify-between gap-4"><div><h2 className="text-display-sm">Welcome, {user?.fullName}</h2><p className="mt-1 text-sm text-muted-foreground">Manage your room requests and invitations.</p></div><Button asChild><Link href="/portal/dashboard/reservations/new"><Plus /> Request a room</Link></Button></div>
    {reservations.isError && <div role="alert" className="flex items-center gap-3 text-sm"><span>Could not load your reservations.</span><Button variant="outline" size="sm" onClick={() => reservations.refetch()}>Try again</Button></div>}
    <div className="grid gap-4 md:grid-cols-2">
      <Card><CardHeader><CardTitle className="flex items-center gap-2"><CalendarCheck className="size-4" /> Upcoming reservations</CardTitle><CardDescription>Requests and approved reservations you are attending.</CardDescription></CardHeader><CardContent><p className="mb-4 text-2xl font-semibold">{reservations.isPending || !now ? "…" : reservations.isError ? "—" : upcoming.length}</p><Button asChild variant="outline"><Link href="/portal/dashboard/reservations">View reservations</Link></Button></CardContent></Card>
      <Card><CardHeader><CardTitle className="flex items-center gap-2"><MailOpen className="size-4" /> Invitations to answer</CardTitle><CardDescription>Upcoming invitations awaiting your response.</CardDescription></CardHeader><CardContent><p className="mb-4 text-2xl font-semibold">{reservations.isPending || !now ? "…" : reservations.isError ? "—" : invitations.length}</p><Button asChild variant="outline"><Link href="/portal/dashboard/invitations">View invitations</Link></Button></CardContent></Card>
    </div>
  </main>;
}
