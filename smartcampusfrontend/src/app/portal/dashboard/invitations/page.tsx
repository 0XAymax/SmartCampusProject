"use client";

import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatReservationDate, StatusBadge } from "@/components/Reservation/reservation-display";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useMyInvitations, useMyReservations } from "@/hooks/use-personal-reservations";

export default function InvitationsPage() {
  const { data: user } = useCurrentUser();
  const invitations = useMyInvitations(user?.id ?? "");
  const reservations = useMyReservations(user?.id ?? "");
  const items = invitations.data?.filter(invitation => reservations.data?.some(item => item.id === invitation.reservationId && item.organizerId !== user?.id));
  const isError = invitations.isError || reservations.isError;
  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div><h2 className="text-display-sm">Invitations</h2><p className="mt-1 text-sm text-muted-foreground">Open an invitation to respond.</p></div>
    {isError && <div role="alert" className="flex items-center gap-3 text-sm"><span>Could not load invitations.</span><Button variant="outline" size="sm" onClick={() => { invitations.refetch(); reservations.refetch(); }}>Try again</Button></div>}
    {invitations.isPending || reservations.isPending ? <p className="text-sm">Loading invitations…</p> : !isError && items?.length === 0 ? <div className="rounded-lg border border-dashed p-10 text-center text-sm text-muted-foreground">You have no invitations yet.</div> : !isError && items && <div className="rounded-lg border"><Table>
      <TableHeader><TableRow><TableHead>Reservation</TableHead><TableHead>Classroom</TableHead><TableHead>Start</TableHead><TableHead>Your response</TableHead><TableHead><span className="sr-only">Details</span></TableHead></TableRow></TableHeader>
      <TableBody>{items.map(item => <TableRow key={item.invitationId}><TableCell className="font-medium">{item.title}</TableCell><TableCell>{item.classroomName}</TableCell><TableCell>{formatReservationDate(item.startTime)}</TableCell><TableCell><StatusBadge status={item.status} /></TableCell><TableCell><Button asChild variant="outline" size="sm"><Link href={`/portal/dashboard/reservations/${item.reservationId}`} aria-label={`View invitation to ${item.title}`}>View</Link></Button></TableCell></TableRow>)}</TableBody>
    </Table></div>}
  </main>;
}
