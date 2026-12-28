"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { formatReservationDate } from "@/components/Reservation/reservation-display";
import { useOutages, useOutageActions } from "@/hooks/use-outages";
import { useCurrentTime } from "@/hooks/use-current-time";
import { ApiError } from "@/lib/api/client";
import type { Classroom } from "@/lib/types/classroom.types";

export function OutagesDialog({ classroom, onClose }: { classroom: Classroom; onClose: () => void }) {
  const outages = useOutages(classroom.id);
  const actions = useOutageActions(classroom.id);
  const now = useCurrentTime();
  const [start, setStart] = useState("");
  const [end, setEnd] = useState("");
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [removing, setRemoving] = useState<string | null>(null);
  const pending = actions.create.isPending || actions.remove.isPending;

  function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const startDate = new Date(start);
    const endDate = new Date(end);
    if (!Number.isFinite(startDate.getTime()) || !Number.isFinite(endDate.getTime()) || endDate <= startDate || endDate.getTime() <= Date.now()) {
      setError("Choose a valid start and an end in the future, after the start.");
      return;
    }
    if (!reason.trim()) { setError("Enter a reason for the outage."); return; }
    actions.create.mutate({ startTime: startDate.toISOString(), endTime: endDate.toISOString(), reason: reason.trim() }, {
      onSuccess: () => { setStart(""); setEnd(""); setReason(""); },
      onError: failure => setError(failure instanceof ApiError ? failure.userMessage : "Could not create the outage."),
    });
  }

  function remove(id: string) {
    setError("");
    actions.remove.mutate(id, {
      onSuccess: () => setRemoving(null),
      onError: failure => setError(failure instanceof ApiError ? failure.userMessage : "Could not remove the outage."),
    });
  }

  return <Dialog open onOpenChange={open => { if (!open && !pending) onClose(); }}>
    <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-lg" showCloseButton={!pending}>
      <DialogHeader><DialogTitle>Room outages</DialogTitle><DialogDescription>Manage unavailable periods for {classroom.name}. Existing active reservations must be moved or cancelled first.</DialogDescription></DialogHeader>
      <section className="min-w-0 space-y-3" aria-label="Scheduled outages">
        {outages.isPending ? <p className="text-sm">Loading outages…</p> : outages.isError ? <div role="alert" className="text-sm">Could not load outages. <Button type="button" variant="outline" size="sm" onClick={() => outages.refetch()}>Retry</Button></div> : outages.data?.length === 0 ? <p className="text-sm text-muted-foreground">No outages scheduled.</p> :
          <ul className="max-h-52 divide-y overflow-y-auto rounded-lg border">{outages.data?.map(outage => <li className="space-y-2 p-3 text-sm" key={outage.id}>
            <div className="flex flex-wrap items-start justify-between gap-2"><div className="min-w-0"><p className="break-words font-medium">{outage.reason}</p><p className="text-muted-foreground">{formatReservationDate(outage.startTime)} – {formatReservationDate(outage.endTime)}</p><p className="text-xs text-muted-foreground">{now > 0 && (new Date(outage.endTime).getTime() <= now ? "Ended" : new Date(outage.startTime).getTime() <= now ? "In progress" : "Upcoming")}</p></div>
              {removing !== outage.id && <Button size="sm" variant="outline" disabled={pending} onClick={() => { setError(""); setRemoving(outage.id); }}>Remove</Button>}</div>
            {removing === outage.id && <div className="flex flex-wrap items-center gap-2"><span>Remove this outage?</span><Button size="sm" variant="outline" disabled={pending} onClick={() => setRemoving(null)}>Keep</Button><Button size="sm" variant="destructive" disabled={pending} onClick={() => remove(outage.id)}>{actions.remove.isPending ? "Removing…" : "Remove outage"}</Button></div>}
          </li>)}</ul>}
      </section>
      <form onSubmit={create} className="min-w-0 space-y-4 border-t pt-4">
        <h3 className="font-medium">Add an outage</h3>
        <div className="grid gap-4 sm:grid-cols-2"><div className="min-w-0 space-y-2"><Label htmlFor="outage-start">Start</Label><Input id="outage-start" type="datetime-local" required value={start} disabled={pending} onChange={event => setStart(event.target.value)} /></div><div className="min-w-0 space-y-2"><Label htmlFor="outage-end">End</Label><Input id="outage-end" type="datetime-local" required value={end} disabled={pending} onChange={event => setEnd(event.target.value)} /></div></div>
        <p className="text-xs text-muted-foreground">Enter times in your device’s local time. Scheduled outages are displayed in Casablanca time.</p>
        <div className="space-y-2"><Label htmlFor="outage-reason">Reason</Label><Textarea id="outage-reason" required maxLength={500} value={reason} disabled={pending} onChange={event => setReason(event.target.value)} /></div>
        {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
        <div className="flex justify-end gap-2"><Button type="button" variant="outline" disabled={pending} onClick={onClose}>Close</Button><Button type="submit" disabled={pending}>{actions.create.isPending ? "Adding…" : "Add outage"}</Button></div>
      </form>
    </DialogContent>
  </Dialog>;
}
