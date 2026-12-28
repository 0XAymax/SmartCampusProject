"use client";

import Link from "next/link";
import { Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatReservationDate, StatusBadge } from "@/components/Reservation/reservation-display";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useMyReservations } from "@/hooks/use-personal-reservations";

export default function MyReservationsPage() {
  const { data: user } = useCurrentUser();
  const reservations = useMyReservations(user?.id ?? "");
  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-start justify-between gap-4"><div><h2 className="text-display-sm">My reservations</h2><p className="mt-1 text-sm text-muted-foreground">Reservations you organized or were invited to.</p></div><Button asChild><Link href="/portal/dashboard/reservations/new"><Plus /> Request a room</Link></Button></div>
    {reservations.isError && <div role="alert" className="flex items-center gap-3 text-sm"><span>Could not load reservations.{reservations.data && " The list may be out of date."}</span><Button variant="outline" size="sm" onClick={() => reservations.refetch()}>Try again</Button></div>}
    {reservations.isPending ? <p className="text-sm">Loading reservations…</p> : reservations.data?.length === 0 ? <div className="rounded-lg border border-dashed p-10 text-center text-sm text-muted-foreground">You have no reservations yet.</div> : reservations.data && <div className="rounded-lg border"><Table>
      <TableHeader><TableRow><TableHead>Reservation</TableHead><TableHead>Classroom</TableHead><TableHead>Start</TableHead><TableHead>Status</TableHead><TableHead>Your attendance</TableHead><TableHead><span className="sr-only">Details</span></TableHead></TableRow></TableHeader>
      <TableBody>{reservations.data.map(item => { const attendance = item.attendees.find(a => a.userId === user?.id); return <TableRow key={item.id}><TableCell className="font-medium">{item.title}<div className="text-xs text-muted-foreground">{item.organizerId === user?.id ? "Organizer" : `By ${item.organizerName}`}</div></TableCell><TableCell>{item.classroomName}</TableCell><TableCell>{formatReservationDate(item.startTime)}</TableCell><TableCell><StatusBadge status={item.status} /></TableCell><TableCell>{attendance && <StatusBadge status={attendance.status} />}</TableCell><TableCell><Button asChild variant="outline" size="sm"><Link href={`/portal/dashboard/reservations/${item.id}`} aria-label={`View ${item.title}`}>View</Link></Button></TableCell></TableRow>; })}</TableBody>
    </Table></div>}
  </main>;
}
