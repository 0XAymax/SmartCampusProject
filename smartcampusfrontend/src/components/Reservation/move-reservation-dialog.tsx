"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useClassrooms } from "@/hooks/use-classrooms";
import { useMoveReservation } from "@/hooks/use-reservations";
import { ApiError } from "@/lib/api/client";
import { availabilityWindow } from "@/lib/reservations/availability";
import { CLASSROOM_TYPE_LABELS } from "@/lib/types/classroom.types";
import type { Reservation } from "@/lib/types/reservation.types";

function localDateTime(value: string) {
  const date = new Date(value);
  const pad = (number: number) => String(number).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function MoveReservationDialog({ reservation, onClose }: { reservation: Reservation; onClose: () => void }) {
  const classrooms = useClassrooms();
  const move = useMoveReservation(reservation.id);
  const [classroomId, setClassroomId] = useState(reservation.classroomId);
  const [start, setStart] = useState(() => localDateTime(reservation.startTime));
  const [end, setEnd] = useState(() => localDateTime(reservation.endTime));
  const [error, setError] = useState("");

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    // Preserve the original instant for unchanged times, including ambiguous daylight-saving hours.
    const window = availabilityWindow(
      start === localDateTime(reservation.startTime) ? reservation.startTime : start,
      end === localDateTime(reservation.endTime) ? reservation.endTime : end,
      4, Date.now(),
    );
    if (window.kind !== "ready") return setError(window.message);
    if (!classrooms.data?.some(room => room.id === classroomId)) return setError("Select a classroom from the list.");
    move.mutate({ classroomId, startTime: window.startTime, endTime: window.endTime }, {
      onSuccess: () => { toast.success("Reservation moved"); onClose(); },
      onError: failure => setError(failure instanceof ApiError ? failure.userMessage : "Could not move this reservation."),
    });
  }

  return <Dialog open onOpenChange={open => { if (!open && !move.isPending) onClose(); }}>
    <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-lg" overlayClassName="bg-foreground/40 supports-backdrop-filter:backdrop-blur-none" showCloseButton={!move.isPending}><DialogHeader><DialogTitle>Move reservation</DialogTitle><DialogDescription>Choose a room and time. Existing invitation responses are kept. The new schedule must satisfy booking rules.</DialogDescription></DialogHeader>
      <form onSubmit={submit} className="min-w-0 space-y-4">
        <div className="space-y-2"><Label htmlFor="move-classroom">Classroom</Label>
          <Select value={classroomId} onValueChange={setClassroomId} disabled={move.isPending || classrooms.isPending || classrooms.isError}>
            <SelectTrigger id="move-classroom" className="w-full min-w-0 overflow-hidden *:data-[slot=select-value]:min-w-0 *:data-[slot=select-value]:truncate"><SelectValue placeholder="Select a classroom" /></SelectTrigger>
            <SelectContent position="popper" align="start" className="max-w-[min(32rem,calc(100vw-2rem))]">{classrooms.data?.map(room => <SelectItem className="*:last:min-w-0 *:last:break-all" key={room.id} value={room.id}>{room.name} · {room.department} · {CLASSROOM_TYPE_LABELS[room.type]} · {room.capacity} seats · {room.id}</SelectItem>)}</SelectContent>
          </Select>
          {classrooms.isError && <p role="alert" className="text-sm text-destructive">Could not load classrooms. <Button type="button" size="sm" variant="outline" onClick={() => classrooms.refetch()}>Retry</Button></p>}
          <p className="text-xs text-muted-foreground">Availability and eligibility are checked when you save.</p>
        </div>
        <div className="grid gap-4 sm:grid-cols-2"><div className="min-w-0 space-y-2"><Label htmlFor="move-start">Start</Label><Input id="move-start" type="datetime-local" step={60} required value={start} disabled={move.isPending} onChange={e => setStart(e.target.value)} /></div><div className="min-w-0 space-y-2"><Label htmlFor="move-end">End</Label><Input id="move-end" type="datetime-local" step={60} required value={end} disabled={move.isPending} onChange={e => setEnd(e.target.value)} /></div></div>
        <p className="text-xs text-muted-foreground">Times use your device’s local time.</p>
        {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
        <DialogFooter><Button type="button" variant="outline" disabled={move.isPending} onClick={onClose}>Cancel</Button><Button type="submit" disabled={move.isPending || classrooms.isPending || classrooms.isError || !classrooms.data?.length}>{move.isPending ? "Saving…" : "Save move"}</Button></DialogFooter>
      </form>
    </DialogContent>
  </Dialog>;
}
