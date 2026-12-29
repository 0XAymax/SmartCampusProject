"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ArrowLeft, ChevronDown, X } from "lucide-react";
import { ClassroomDetails } from "@/components/Reservation/classroom-details";
import { GroupAttendeePicker } from "@/components/Reservation/group-attendee-picker";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useMyClubs } from "@/hooks/use-clubs";
import { usePersonalActions, useReservationOptions } from "@/hooks/use-personal-reservations";
import { useCurrentTime } from "@/hooks/use-current-time";
import { availabilityWindow } from "@/lib/reservations/availability";
import { ApiError } from "@/lib/api/client";
import { CLASSROOM_EQUIPMENT_LABELS, CLASSROOM_TYPE_LABELS } from "@/lib/types/classroom.types";
import type { ReservationAttendeeOption, ReservationClassroomOption, ReservationType } from "@/lib/types/reservation.types";

export default function NewReservationPage() {
  const router = useRouter();
  const { data: user } = useCurrentUser();
  const clubs = useMyClubs(user?.id ?? "", user?.role === "STUDENT");
  const { create } = usePersonalActions(user?.id ?? "");
  const [classroomId, setClassroomId] = useState("");
  const [reservationType, setReservationType] = useState<Extract<ReservationType, "STUDY" | "CLUB_MEETING" | "EVENT">>("STUDY");
  const [clubId, setClubId] = useState("");
  const [title, setTitle] = useState("");
  const [reason, setReason] = useState("");
  const [start, setStart] = useState("");
  const [end, setEnd] = useState("");
  const [attendees, setAttendees] = useState<ReservationAttendeeOption[]>([]);
  const [attendeeSearch, setAttendeeSearch] = useState("");
  const [error, setError] = useState("");
  const maxHours = user?.role === "TEACHER" ? 4 : 2;
  const now = useCurrentTime();
  const window = availabilityWindow(start, end, maxHours, now);
  const options = useReservationOptions(user?.id ?? "", window.kind === "ready" ? window.startTime : "", window.kind === "ready" ? window.endTime : "");
  const roomsReady = window.kind === "ready" && options.classrooms.isSuccess && !options.classrooms.isFetching;
  const selectedClassroom = options.classrooms.data?.find(room => room.id === classroomId);
  const roomNameCounts = useMemo(() => {
    const counts = new Map<string, number>();
    for (const room of options.classrooms.data ?? []) {
      const key = `${room.name}\u0000${room.department}\u0000${room.type}\u0000${room.capacity}`.toLocaleLowerCase();
      counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    return counts;
  }, [options.classrooms.data]);
  const nameCounts = useMemo(() => {
    const counts = new Map<string, number>();
    for (const person of options.attendees.data ?? []) {
      const key = person.fullName.toLocaleLowerCase();
      counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    return counts;
  }, [options.attendees.data]);
  const visibleAttendees = options.attendees.data?.filter(person =>
    person.fullName.toLocaleLowerCase().includes(attendeeSearch.trim().toLocaleLowerCase()));

  function classroomLabel(room: ReservationClassroomOption) {
    const key = `${room.name}\u0000${room.department}\u0000${room.type}\u0000${room.capacity}`.toLocaleLowerCase();
    return `${room.name} · ${room.department} · ${CLASSROOM_TYPE_LABELS[room.type]} · ${room.capacity} seats${(roomNameCounts.get(key) ?? 0) > 1 ? ` · ${room.id}` : ""}`;
  }

  function attendeeLabel(person: ReservationAttendeeOption) {
    const role = person.role === "TEACHER" ? "Teacher" : "Student";
    return `${person.fullName} · ${role}${(nameCounts.get(person.fullName.toLocaleLowerCase()) ?? 0) > 1 ? ` · ${person.id}` : ""}`;
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const currentWindow = availabilityWindow(start, end, maxHours, Date.now());
    if (currentWindow.kind !== "ready") return setError(currentWindow.message);
    if (!roomsReady) return setError("Wait for current classroom availability before submitting.");
    if (!selectedClassroom) return setError("Select a classroom from the list.");
    if (!title.trim()) return setError("Enter a title.");
    if (reservationType === "CLUB_MEETING" && !clubId) return setError("Select your club.");
    if (clubId && !clubs.data?.some(club => club.id === clubId)) return setError("The selected club is no longer available.");
    const availableAttendees = options.attendees.data;
    if (availableAttendees && attendees.some(person => !availableAttendees.some(option => option.id === person.id))) {
      return setError("Some selected attendees are no longer available. Remove them before submitting.");
    }
    if (attendees.length + 1 > selectedClassroom.capacity) return setError("The number of attendees exceeds this classroom's capacity.");
    const duration = new Date(currentWindow.endTime).getTime() - new Date(currentWindow.startTime).getTime();
    if (duration > maxHours * 60 * 60 * 1000) return setError(`Your maximum session duration is ${maxHours} hours.`);
    try {
      const reservation = await create.mutateAsync({ classroomId, reservationType, ...(clubId && reservationType !== "STUDY" ? { clubId } : {}), title: title.trim(), ...(reason.trim() ? { reason: reason.trim() } : {}), startTime: currentWindow.startTime, endTime: currentWindow.endTime, attendeeIds: attendees.map(person => person.id) });
      router.push(`/portal/dashboard/reservations/${reservation.id}`);
    } catch (failure) {
      if (failure instanceof ApiError && failure.status === 409) {
        const refreshed = await options.classrooms.refetch();
        if (refreshed.isSuccess && !refreshed.data.some(room => room.id === classroomId)) setClassroomId("");
      }
      setError(failure instanceof ApiError && failure.message && !failure.message.startsWith("Request failed") ? failure.message : "Could not create your request. Please try again.");
    }
  }

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div><Button asChild variant="ghost" size="sm"><Link href="/portal/dashboard/reservations"><ArrowLeft /> Back to reservations</Link></Button></div>
    <div><h2 className="text-display-sm">Request a room</h2><p className="mt-1 text-sm text-muted-foreground">Your request will be reviewed by an administrator.</p></div>
    <Card className="max-w-2xl"><CardHeader><CardTitle>Reservation details</CardTitle><CardDescription>Choose a time, select an available classroom, and optionally invite other students or teachers.</CardDescription></CardHeader><CardContent>
      <form onSubmit={submit} className="space-y-5">
        <div className="grid gap-4 sm:grid-cols-2"><div className="space-y-1.5"><Label htmlFor="start">Start</Label><Input id="start" type="datetime-local" required step={60} value={start} disabled={create.isPending} onChange={e => { setStart(e.target.value); setClassroomId(""); setError(""); }} /></div><div className="space-y-1.5"><Label htmlFor="end">End</Label><Input id="end" type="datetime-local" required step={60} value={end} disabled={create.isPending} onChange={e => { setEnd(e.target.value); setClassroomId(""); setError(""); }} /></div></div>
        <p className="text-xs text-muted-foreground">Enter times in your device&apos;s local time.</p>
        <div className="space-y-1.5"><Label htmlFor="classroom">Classroom</Label>
          <Select value={classroomId} onValueChange={setClassroomId} disabled={!roomsReady || !options.classrooms.data?.length || create.isPending}>
            <SelectTrigger id="classroom" className="w-full"><SelectValue placeholder={options.classrooms.isFetching ? "Checking availability…" : "Select a classroom"}>{selectedClassroom && classroomLabel(selectedClassroom)}</SelectValue></SelectTrigger>
            <SelectContent>{roomsReady && options.classrooms.data?.map(room =>
              <SelectItem key={room.id} value={room.id} textValue={room.name}><span className="flex flex-col"><span>{classroomLabel(room)}</span><span className="text-xs text-muted-foreground">{room.equipment.map(item => CLASSROOM_EQUIPMENT_LABELS[item]).join(", ") || "No equipment listed"}</span></span></SelectItem>
            )}</SelectContent>
          </Select>
          {window.kind !== "ready" ? <p className="text-xs text-muted-foreground">{window.message}</p> : options.classrooms.isFetching ? <p role="status" className="text-xs text-muted-foreground">Checking classroom availability…</p> : options.classrooms.isError ? <div role="alert" className="flex items-center gap-2 text-xs text-destructive"><span>Could not check classroom availability.</span><Button type="button" variant="outline" size="sm" onClick={() => options.classrooms.refetch()}>Retry</Button></div> : options.classrooms.data?.length === 0 ? <p className="text-xs text-muted-foreground">No classrooms allowed for your role are available for this time. Try another time.</p> : null}
          <p className="text-xs text-muted-foreground">Availability reflects existing reservations only; course and exam schedules are not included. Availability is checked again when you submit.</p>
          {selectedClassroom && <ClassroomDetails key={selectedClassroom.id} classroom={selectedClassroom} />}
        </div>
        <div className="space-y-1.5"><Label htmlFor="reservation-type">Reservation type</Label>
          <Select value={reservationType} onValueChange={value => { setReservationType(value as typeof reservationType); setClubId(""); }} disabled={create.isPending}>
            <SelectTrigger id="reservation-type" className="w-full"><SelectValue /></SelectTrigger>
            <SelectContent><SelectItem value="STUDY">Study</SelectItem>{!!clubs.data?.length && <SelectItem value="CLUB_MEETING">Club meeting</SelectItem>}<SelectItem value="EVENT">Event</SelectItem></SelectContent>
          </Select>
        </div>
        {(reservationType === "CLUB_MEETING" || (reservationType === "EVENT" && !!clubs.data?.length)) && <div className="space-y-1.5"><Label htmlFor="club">Club{reservationType === "EVENT" && " (optional)"}</Label><Select value={clubId || "none"} onValueChange={value => setClubId(value === "none" ? "" : value)} disabled={create.isPending || clubs.isFetching}><SelectTrigger id="club" className="w-full"><SelectValue /></SelectTrigger><SelectContent><SelectItem value="none">{reservationType === "EVENT" ? "Personal event" : "Select a club"}</SelectItem>{clubs.data?.map(club => <SelectItem key={club.id} value={club.id}>{club.name}</SelectItem>)}</SelectContent></Select></div>}
        {user?.role === "STUDENT" && clubs.isError && <div role="alert" className="text-sm text-destructive">Could not load your clubs. <Button type="button" variant="outline" size="sm" onClick={() => clubs.refetch()}>Retry</Button></div>}
        <div className="space-y-1.5"><Label htmlFor="title">Title</Label><Input id="title" required maxLength={150} value={title} onChange={e => setTitle(e.target.value)} /></div>
        <div className="space-y-1.5"><Label htmlFor="reason">Reason (optional)</Label><Textarea id="reason" maxLength={1000} value={reason} onChange={e => setReason(e.target.value)} /></div>
        {user?.role === "TEACHER" && options.attendees.data ? <GroupAttendeePicker people={options.attendees.data} selected={attendees} onChange={setAttendees} capacity={selectedClassroom?.capacity} classroomName={selectedClassroom?.name} disabled={create.isPending} /> : <div className="space-y-2"><Label htmlFor="attendee-selector">Attendees (optional)</Label>
          <Popover><PopoverTrigger asChild><Button id="attendee-selector" type="button" variant="outline" className="w-full justify-between" disabled={!options.attendees.data?.length || create.isPending}><span>{options.attendees.isPending ? "Loading attendees…" : attendees.length ? `${attendees.length} selected` : "Select attendees"}</span><ChevronDown className="size-4" /></Button></PopoverTrigger>
            <PopoverContent align="start" className="w-(--radix-popover-trigger-width) p-3">
              <Label htmlFor="attendee-search" className="sr-only">Search attendees</Label><Input id="attendee-search" placeholder="Search by name" value={attendeeSearch} onChange={e => setAttendeeSearch(e.target.value)} />
              <div className="max-h-56 space-y-1 overflow-y-auto">{visibleAttendees?.length ? visibleAttendees.slice(0, 80).map(person => <div key={person.id} className="flex items-center gap-2 rounded-md p-2 hover:bg-muted"><Checkbox id={`attendee-${person.id}`} checked={attendees.some(selected => selected.id === person.id)} onCheckedChange={checked => setAttendees(current => checked === true ? [...current, person] : current.filter(selected => selected.id !== person.id))} /><Label htmlFor={`attendee-${person.id}`} className="min-w-0 cursor-pointer break-all text-sm">{attendeeLabel(person)}</Label></div>) : <p className="p-2 text-sm text-muted-foreground">No matching attendees.</p>}{(visibleAttendees?.length ?? 0) > 80 && <p className="p-2 text-xs text-muted-foreground">Showing the first 80. Search to find someone else.</p>}</div>
            </PopoverContent>
          </Popover>
          {options.attendees.isError ? <div role="alert" className="flex items-center gap-2 text-xs text-destructive"><span>Could not load attendees.{options.attendees.data && " The list may be out of date."}</span><Button type="button" variant="outline" size="sm" onClick={() => options.attendees.refetch()}>Retry</Button></div> : options.attendees.data?.length === 0 ? <p className="text-xs text-muted-foreground">No eligible attendees are available.</p> : <p className="text-xs text-muted-foreground">You are included automatically. Select any additional attendees.</p>}
          {attendees.length > 0 && <ul className="flex flex-wrap gap-2">{attendees.map(person => <li key={person.id} className="flex max-w-full items-center gap-1 rounded-md bg-muted px-2 py-1 text-xs"><span className="break-all">{attendeeLabel(person)}</span><Button type="button" variant="ghost" size="icon-sm" className="size-6 shrink-0" aria-label={`Remove ${attendeeLabel(person)}`} onClick={() => setAttendees(current => current.filter(selected => selected.id !== person.id))}><X className="size-3" /></Button></li>)}</ul>}
        </div>}
        <p className="text-sm text-muted-foreground">{user?.role === "TEACHER" ? "Teachers may request any classroom type for up to 4 hours per session." : user?.clubManager ? "Student club managers may request regular rooms, sports rooms, amphitheatres and theatres for up to 2 hours per session and 6 hours per week." : "Students may request regular rooms for up to 2 hours per session and 2 hours per week."}</p>
        {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
        <Button type="submit" disabled={create.isPending || !roomsReady || !selectedClassroom}>{create.isPending ? "Submitting…" : "Submit request"}</Button>
      </form>
    </CardContent></Card>
  </main>;
}
