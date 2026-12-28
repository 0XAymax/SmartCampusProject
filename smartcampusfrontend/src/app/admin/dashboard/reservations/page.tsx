"use client";

import Link from "next/link";
import { CalendarCheck } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatReservationDate, StatusBadge } from "@/components/Reservation/reservation-display";
import { useAllReservations } from "@/hooks/use-reservations";

export default function ReservationsPage() {
  const { data: reservations, isPending, isError, refetch, isFetching } = useAllReservations();

  return (
    <div className="flex flex-1 flex-col gap-6 p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 className="text-display-sm">Reservations</h2>
          <p className="mt-1 text-sm text-muted-foreground">Review requests and manage reservations.</p>
        </div>
        <Button variant="outline" onClick={() => refetch()} disabled={isFetching}>Refresh</Button>
      </div>

      {isError && <div role="alert" className="flex flex-wrap items-center gap-3 rounded-lg border border-destructive/30 p-4 text-sm">
        <span>Could not load reservation requests. {reservations && "The displayed list may be out of date."}</span>
        <Button variant="outline" size="sm" onClick={() => refetch()} disabled={isFetching}>Try again</Button>
      </div>}
      {isPending ? <div className="space-y-2">{Array.from({ length: 4 }, (_, i) => <Skeleton key={i} className="h-12 w-full" />)}</div>
        : reservations?.length === 0 ? <div className="flex flex-col items-center rounded-lg border border-dashed py-16 text-center">
          <CalendarCheck className="mb-3 size-6 text-muted-foreground" />
          <p className="text-sm font-medium">No reservations</p>
          <p className="mt-1 text-xs text-muted-foreground">Reservation requests will appear here.</p>
        </div>
        : reservations && <div className="rounded-lg border"><Table>
          <TableHeader><TableRow><TableHead>Request</TableHead><TableHead>Organizer</TableHead><TableHead>Classroom</TableHead><TableHead>Status</TableHead><TableHead>Start</TableHead><TableHead>End</TableHead><TableHead><span className="sr-only">Review</span></TableHead></TableRow></TableHeader>
          <TableBody>{reservations.map((reservation) => <TableRow key={reservation.id}>
            <TableCell className="font-medium">{reservation.title}</TableCell>
            <TableCell>{reservation.organizerName}</TableCell>
            <TableCell>{reservation.classroomName}</TableCell>
            <TableCell><StatusBadge status={reservation.status} /></TableCell>
            <TableCell>{formatReservationDate(reservation.startTime)}</TableCell>
            <TableCell>{formatReservationDate(reservation.endTime)}</TableCell>
            <TableCell><Button asChild size="sm" variant="outline"><Link href={`/admin/dashboard/reservations/${reservation.id}`} aria-label={`View ${reservation.title}`}>View</Link></Button></TableCell>
          </TableRow>)}</TableBody>
        </Table></div>}
    </div>
  );
}
