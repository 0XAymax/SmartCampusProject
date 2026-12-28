"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { ArrowLeft } from "lucide-react";
import { toast } from "sonner";
import { AlertDialog, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { MoveReservationDialog } from "@/components/Reservation/move-reservation-dialog";
import { formatReservationDate, StatusBadge } from "@/components/Reservation/reservation-display";
import { useReservation, useReservationDecision, useAdminCancelReservation } from "@/hooks/use-reservations";
import { useCurrentTime } from "@/hooks/use-current-time";
import { RESERVATION_TYPE_LABELS } from "@/lib/types/reservation.types";
import { ApiError } from "@/lib/api/client";
import { CLASSROOM_TYPE_LABELS } from "@/lib/types/classroom.types";

export default function ReservationDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const { data: reservation, isPending, isError, refetch, isFetching } = useReservation(id);
  const decision = useReservationDecision(id);
  const cancel = useAdminCancelReservation(id);
  const now = useCurrentTime();
  const [moving, setMoving] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [cancelError, setCancelError] = useState("");
  const [approved, setApproved] = useState<boolean | null>(null);
  const [comment, setComment] = useState("");

  function closeDialog() {
    setApproved(null);
    setComment("");
  }

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (approved === null) return;
    decision.mutate({ approved, ...(comment.trim() ? { comment: comment.trim() } : {}) }, {
      onSuccess: (updated) => {
        closeDialog();
        toast.success(updated.status === "APPROVED" ? "Reservation approved" : "Reservation rejected");
      },
      onError: (error) => {
        if (error instanceof ApiError && (error.status === 409 || error.status === 404)) closeDialog();
      },
    });
  }

  return <div className="flex flex-1 flex-col gap-6 p-6">
    <div><Button asChild variant="ghost" size="sm"><Link href="/admin/dashboard/reservations"><ArrowLeft className="size-4" /> Back to reservations</Link></Button></div>
    {isPending ? <div className="space-y-3"><Skeleton className="h-12 w-full" /><Skeleton className="h-48 w-full" /></div>
      : isError ? <div role="alert" className="space-y-4"><p>Could not load this reservation.</p><Button variant="outline" onClick={() => refetch()} disabled={isFetching}>Try again</Button></div>
      : reservation && <>
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0 flex-[1_1_18rem] space-y-2"><h2 className="text-display-sm break-words">{reservation.title}</h2><StatusBadge status={reservation.status} /></div>
          <div className="flex max-w-full flex-wrap items-center gap-2 sm:justify-end">
            {now > 0 && (reservation.status === "PENDING_APPROVAL" || reservation.status === "APPROVED") && new Date(reservation.startTime).getTime() > now && <Button variant="outline" onClick={() => setMoving(true)}>Move reservation</Button>}
            {now > 0 && (reservation.status === "PENDING_APPROVAL" || reservation.status === "APPROVED") && new Date(reservation.endTime).getTime() > now && <Button variant="destructive" onClick={() => { setCancelError(""); setCancelling(true); }}>Cancel reservation</Button>}
            {reservation.status === "PENDING_APPROVAL" && <><Button variant="outline" onClick={() => setApproved(false)}>Reject</Button><Button onClick={() => setApproved(true)}>Approve</Button></>}
          </div>
        </div>
        <div className="grid gap-4 lg:grid-cols-2">
          <Card><CardHeader><CardTitle>Reservation details</CardTitle></CardHeader><CardContent>
            <dl className="grid gap-4 text-sm sm:grid-cols-2">
              <div><dt className="text-muted-foreground">Type</dt><dd className="mt-1">{RESERVATION_TYPE_LABELS[reservation.reservationType]}</dd></div>
              {reservation.clubName && <div><dt className="text-muted-foreground">Club</dt><dd className="mt-1 break-words">{reservation.clubName}</dd></div>}
              <div><dt className="text-muted-foreground">Organizer</dt><dd className="mt-1 break-words">{reservation.organizerName}</dd></div>
              <div><dt className="text-muted-foreground">Classroom</dt><dd className="mt-1 break-words">{reservation.classroomName} · {CLASSROOM_TYPE_LABELS[reservation.classroomType]}</dd></div>
              <div><dt className="text-muted-foreground">Start</dt><dd className="mt-1">{formatReservationDate(reservation.startTime)}</dd></div>
              <div><dt className="text-muted-foreground">End</dt><dd className="mt-1">{formatReservationDate(reservation.endTime)}</dd></div>
              <div className="sm:col-span-2"><dt className="text-muted-foreground">Reason</dt><dd className="mt-1 whitespace-pre-wrap break-words">{reservation.reason || "No reason provided"}</dd></div>
              {reservation.reviewedAt && <div><dt className="text-muted-foreground">Reviewed</dt><dd className="mt-1">{formatReservationDate(reservation.reviewedAt)}</dd></div>}
              {reservation.reviewComment && <div className="sm:col-span-2"><dt className="text-muted-foreground">Review comment</dt><dd className="mt-1 whitespace-pre-wrap break-words">{reservation.reviewComment}</dd></div>}
            </dl>
          </CardContent></Card>
          <Card><CardHeader><CardTitle>Attendees ({reservation.attendees.length})</CardTitle></CardHeader><CardContent>
            {reservation.attendees.length === 0 ? <p className="text-sm text-muted-foreground">No attendees.</p> : <ul className="divide-y">{reservation.attendees.map(attendee => <li key={attendee.invitationId} className="flex items-center justify-between gap-3 py-3 first:pt-0 last:pb-0"><span className="break-words text-sm">{attendee.fullName}{attendee.userId === reservation.organizerId && <span className="ml-2 text-xs text-muted-foreground">Organizer</span>}</span><StatusBadge status={attendee.status} /></li>)}</ul>}
          </CardContent></Card>
        </div>
      </>}
    {moving && reservation && <MoveReservationDialog reservation={reservation} onClose={() => setMoving(false)} />}
    <AlertDialog open={cancelling} onOpenChange={open => { if (!cancel.isPending) setCancelling(open); }}><AlertDialogContent><AlertDialogHeader><AlertDialogTitle>Cancel this reservation?</AlertDialogTitle><AlertDialogDescription>The room will be released and pending invitations declined.</AlertDialogDescription></AlertDialogHeader>
      {cancelError && <p role="alert" className="text-sm text-destructive">{cancelError}</p>}
      <AlertDialogFooter><AlertDialogCancel disabled={cancel.isPending}>Keep reservation</AlertDialogCancel><Button variant="destructive" disabled={cancel.isPending} onClick={() => cancel.mutate(undefined, { onSuccess: () => { setCancelling(false); toast.success("Reservation cancelled"); }, onError: error => setCancelError(error instanceof ApiError ? error.userMessage : "Could not cancel this reservation.") })}>{cancel.isPending ? "Cancelling…" : "Cancel reservation"}</Button></AlertDialogFooter>
    </AlertDialogContent></AlertDialog>
    <Dialog open={approved !== null} onOpenChange={open => { if (!open && !decision.isPending) closeDialog(); }}>
      <DialogContent showCloseButton={!decision.isPending}><DialogHeader><DialogTitle>{approved ? "Approve reservation" : "Reject reservation"}</DialogTitle><DialogDescription>{approved ? "Approve this reservation request?" : "Reject this reservation request? Pending invitations will be declined."} You may include a comment.</DialogDescription></DialogHeader>
        <form onSubmit={submit} className="space-y-4"><div className="space-y-2"><Label htmlFor="comment">Comment (optional)</Label><Textarea id="comment" maxLength={1000} value={comment} onChange={event => setComment(event.target.value)} disabled={decision.isPending} /><p className="text-xs text-muted-foreground">{comment.length}/1000 characters</p></div>
          <DialogFooter><Button type="button" variant="outline" onClick={closeDialog} disabled={decision.isPending}>Cancel</Button><Button type="submit" variant={approved ? "default" : "destructive"} disabled={decision.isPending}>{decision.isPending ? "Saving…" : approved ? "Approve" : "Reject"}</Button></DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  </div>;
}
