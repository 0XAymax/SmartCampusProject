"use client";

import Link from "next/link";
import { CalendarCheck, MailOpen, Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatReservationDate, StatusBadge } from "@/components/Reservation/reservation-display";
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

  const next = [...upcoming].sort((a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime()).slice(0, 5);

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-start justify-between gap-4"><div><h2 className="text-display-sm">Welcome, {user?.fullName}</h2><p className="mt-1 text-sm text-muted-foreground">Manage your room requests and invitations.</p></div><Button asChild><Link href="/portal/dashboard/reservations/new"><Plus /> Request a room</Link></Button></div>
    {reservations.isError && <div role="alert" className="flex items-center gap-3 text-sm"><span>Could not load your reservations.</span><Button variant="outline" size="sm" onClick={() => reservations.refetch()}>Try again</Button></div>}
    <div className="grid gap-4 md:grid-cols-2">
      <Card><CardHeader><CardTitle className="flex items-center gap-2"><CalendarCheck aria-hidden="true" className="size-5 text-clay" strokeWidth={1.5} /> Upcoming reservations</CardTitle><CardDescription>Requests and approved reservations you are attending.</CardDescription></CardHeader><CardContent><p className="mb-6 font-heading text-5xl leading-none font-medium tabular-nums">{reservations.isPending || !now ? "…" : reservations.isError ? "—" : upcoming.length}</p><Button asChild variant="outline"><Link href="/portal/dashboard/reservations">View reservations</Link></Button></CardContent></Card>
      <Card><CardHeader><CardTitle className="flex items-center gap-2"><MailOpen aria-hidden="true" className="size-5 text-clay" strokeWidth={1.5} /> Invitations to answer</CardTitle><CardDescription>Upcoming invitations awaiting your response.</CardDescription></CardHeader><CardContent><p className="mb-6 font-heading text-5xl leading-none font-medium tabular-nums">{reservations.isPending || !now ? "…" : reservations.isError ? "—" : invitations.length}</p><Button asChild variant="outline"><Link href="/portal/dashboard/invitations">View invitations</Link></Button></CardContent></Card>
    </div>
    {next.length > 0 && <section className="space-y-3" aria-labelledby="coming-up">
      <h3 id="coming-up" className="font-heading text-xl font-medium">Coming up</h3>
      <div className="rounded-xl border"><Table>
        <TableHeader><TableRow><TableHead>Reservation</TableHead><TableHead>Classroom</TableHead><TableHead>Start</TableHead><TableHead>Status</TableHead><TableHead><span className="sr-only">Details</span></TableHead></TableRow></TableHeader>
        <TableBody>{next.map(item => <TableRow key={item.id}><TableCell className="font-medium">{item.title}<div className="text-xs font-normal text-muted-foreground">{item.organizerId === user?.id ? "Organizer" : `By ${item.organizerName}`}</div></TableCell><TableCell>{item.classroomName}</TableCell><TableCell>{formatReservationDate(item.startTime)}</TableCell><TableCell><StatusBadge status={item.status} /></TableCell><TableCell className="text-right"><Button asChild variant="outline" size="sm"><Link href={`/portal/dashboard/reservations/${item.id}`} aria-label={`View ${item.title}`}>View</Link></Button></TableCell></TableRow>)}</TableBody>
      </Table></div>
    </section>}
  </main>;
}
