"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { toast } from "sonner";
import { AlertDialog, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { formatReservationDate, StatusBadge } from "@/components/Reservation/reservation-display";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useCurrentTime } from "@/hooks/use-current-time";
import { useMyReservation, usePersonalActions } from "@/hooks/use-personal-reservations";
import { RESERVATION_TYPE_LABELS } from "@/lib/types/reservation.types";
import { ApiError } from "@/lib/api/client";
import { CLASSROOM_TYPE_LABELS } from "@/lib/types/classroom.types";

export default function MyReservationDetails() {
  const { id } = useParams<{ id: string }>();
  const { data: user } = useCurrentUser();
  const now = useCurrentTime();
  const { data: reservation, isPending, isError, refetch, isFetching } = useMyReservation(user?.id ?? "", id);
  const { cancel, respond } = usePersonalActions(user?.id ?? "");
  const [cancelling, setCancelling] = useState(false);
  const [declining, setDeclining] = useState(false);
  const [error, setError] = useState("");
  const attendance = reservation?.attendees.find(attendee => attendee.userId === user?.id);
  const isOrganizer = reservation?.organizerId === user?.id;
  const active = now > 0 && reservation && (reservation.status === "PENDING_APPROVAL" || reservation.status === "APPROVED") && new Date(reservation.startTime).getTime() > now;

  function message(failure: unknown) {
    return failure instanceof ApiError && failure.message && !failure.message.startsWith("Request failed") ? failure.message : "Could not complete the action. Please try again.";
  }

  async function respondToInvitation(status: "ACCEPTED" | "DECLINED") {
    if (!attendance) return;
    setError("");
    try {
      await respond.mutateAsync({ id: attendance.invitationId, status });
      setDeclining(false);
      toast.success(status === "ACCEPTED" ? "Invitation accepted" : "Invitation declined");
    } catch (failure) { setDeclining(false); setError(message(failure)); }
  }

  async function cancelReservation() {
    setError("");
    try {
      await cancel.mutateAsync(id);
      setCancelling(false);
      toast.success("Reservation cancelled");
    } catch (failure) { setCancelling(false); setError(message(failure)); }
  }

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div><Button asChild variant="ghost" size="sm"><Link href="/portal/dashboard/reservations"><ArrowLeft /> Back to reservations</Link></Button></div>
    {isPending ? <p className="text-sm">Loading reservation…</p> : isError ? <div role="alert" className="space-y-3"><p>Could not load this reservation.</p><Button variant="outline" onClick={() => refetch()} disabled={isFetching}>Try again</Button></div> : reservation && <>
      <div className="flex flex-wrap items-start justify-between gap-4"><div className="space-y-2"><h2 className="text-display-sm break-words">{reservation.title}</h2><StatusBadge status={reservation.status} /></div>
        {active && isOrganizer && <Button variant="destructive" onClick={() => setCancelling(true)}>Cancel reservation</Button>}
        {active && !isOrganizer && attendance && attendance.status !== "DECLINED" && <div className="flex gap-2">{attendance.status === "PENDING" && <Button onClick={() => respondToInvitation("ACCEPTED")} disabled={respond.isPending}>Accept</Button>}<Button variant="outline" onClick={() => setDeclining(true)} disabled={respond.isPending}>Decline</Button></div>}
      </div>
      {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
      {!isOrganizer && attendance && <p className="text-sm">Your response: <StatusBadge status={attendance.status} />{attendance.status === "DECLINED" && <span className="ml-2 text-muted-foreground">A declined invitation cannot be changed.</span>}</p>}
      <div className="grid gap-4 lg:grid-cols-2">
        <Card><CardHeader><CardTitle>Reservation details</CardTitle></CardHeader><CardContent><dl className="grid gap-4 text-sm sm:grid-cols-2">
          <div><dt className="text-muted-foreground">Type</dt><dd className="mt-1">{RESERVATION_TYPE_LABELS[reservation.reservationType]}</dd></div>
          {reservation.clubName && <div><dt className="text-muted-foreground">Club</dt><dd className="mt-1 break-words">{reservation.clubName}</dd></div>}
          <div><dt className="text-muted-foreground">Organizer</dt><dd className="mt-1 break-words">{reservation.organizerName}</dd></div>
          <div><dt className="text-muted-foreground">Classroom</dt><dd className="mt-1 break-words">{reservation.classroomName} · {CLASSROOM_TYPE_LABELS[reservation.classroomType]}</dd></div>
          <div><dt className="text-muted-foreground">Start</dt><dd className="mt-1">{formatReservationDate(reservation.startTime)}</dd></div><div><dt className="text-muted-foreground">End</dt><dd className="mt-1">{formatReservationDate(reservation.endTime)}</dd></div>
          <div className="sm:col-span-2"><dt className="text-muted-foreground">Reason</dt><dd className="mt-1 whitespace-pre-wrap break-words">{reservation.reason || "No reason provided"}</dd></div>
          {reservation.reviewedAt && <div><dt className="text-muted-foreground">Reviewed</dt><dd className="mt-1">{formatReservationDate(reservation.reviewedAt)}</dd></div>}
          {reservation.reviewComment && <div className="sm:col-span-2"><dt className="text-muted-foreground">Review comment</dt><dd className="mt-1 whitespace-pre-wrap break-words">{reservation.reviewComment}</dd></div>}
        </dl></CardContent></Card>
        <Card><CardHeader><CardTitle>Attendees ({reservation.attendees.length})</CardTitle></CardHeader><CardContent><ul className="divide-y">{reservation.attendees.map(attendee => <li key={attendee.invitationId} className="flex items-center justify-between gap-3 py-3 first:pt-0 last:pb-0"><span className="break-words text-sm">{attendee.fullName}{attendee.userId === reservation.organizerId && <span className="ml-2 text-xs text-muted-foreground">Organizer</span>}</span><StatusBadge status={attendee.status} /></li>)}</ul></CardContent></Card>
      </div>
    </>}
    <AlertDialog open={cancelling} onOpenChange={open => { if (!cancel.isPending) setCancelling(open); }}><AlertDialogContent><AlertDialogHeader><AlertDialogTitle>Cancel this reservation?</AlertDialogTitle><AlertDialogDescription>Pending invitations will be declined. This action cannot be undone.</AlertDialogDescription></AlertDialogHeader><AlertDialogFooter><AlertDialogCancel disabled={cancel.isPending}>Keep reservation</AlertDialogCancel><Button variant="destructive" disabled={cancel.isPending} onClick={cancelReservation}>{cancel.isPending ? "Cancelling…" : "Cancel reservation"}</Button></AlertDialogFooter></AlertDialogContent></AlertDialog>
    <AlertDialog open={declining} onOpenChange={open => { if (!respond.isPending) setDeclining(open); }}><AlertDialogContent><AlertDialogHeader><AlertDialogTitle>Decline this invitation?</AlertDialogTitle><AlertDialogDescription>A declined invitation cannot be accepted later.</AlertDialogDescription></AlertDialogHeader><AlertDialogFooter><AlertDialogCancel disabled={respond.isPending}>Go back</AlertDialogCancel><Button variant="destructive" disabled={respond.isPending} onClick={() => respondToInvitation("DECLINED")}>{respond.isPending ? "Declining…" : "Decline invitation"}</Button></AlertDialogFooter></AlertDialogContent></AlertDialog>
  </main>;
}
