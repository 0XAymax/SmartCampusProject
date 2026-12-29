"use client";

import { useMemo, useState } from "react";
import { Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { groupLabel, isInGroups, lastYear, normalizeFilter, searchKey, type AttendeeGroup, type GroupFilter } from "@/lib/reservations/groups";
import { PROGRAMMES, YEAR_LABELS } from "@/lib/students/studies";
import type { ReservationAttendeeOption } from "@/lib/types/reservation.types";
import { cn } from "@/lib/utils";

/** Long lists stay responsive; the search reaches everyone. */
const VISIBLE_PEOPLE = 80;
const CHIP = "rounded-full px-3.5 aria-pressed:border-primary aria-pressed:bg-clay-muted aria-pressed:text-primary";

interface GroupAttendeePickerProps {
  people: ReservationAttendeeOption[];
  selected: ReservationAttendeeOption[];
  onChange: (selected: ReservationAttendeeOption[]) => void;
  /** Seats of the chosen classroom, if any. */
  capacity?: number;
  classroomName?: string;
  disabled?: boolean;
}

function toggle<T>(values: T[], value: T): T[] {
  return values.includes(value) ? values.filter((item) => item !== value) : [...values, value];
}

/** Lets a teacher choose groups first, then people from these groups only. */
export function GroupAttendeePicker({ people, selected, onChange, capacity, classroomName, disabled }: GroupAttendeePickerProps) {
  const [filter, setFilter] = useState<GroupFilter>({ groups: [], years: [] });
  const [search, setSearch] = useState("");
  const [removed, setRemoved] = useState(0);
  const last = lastYear(filter.groups);
  const members = useMemo(() => people.filter((person) => isInGroups(person, filter)), [people, filter]);
  const found = useMemo(() => {
    const key = searchKey(search);
    return key ? members.filter((person) => searchKey(person.fullName).includes(key)) : members;
  }, [members, search]);
  const selectedIds = useMemo(() => new Set(selected.map((person) => person.id)), [selected]);
  const allSelected = found.length > 0 && found.every((person) => selectedIds.has(person.id));
  const total = selected.length + 1;
  const over = capacity === undefined ? 0 : Math.max(0, total - capacity);

  function changeFilter(next: GroupFilter) {
    const normalized = normalizeFilter(next);
    const kept = selected.filter((person) => isInGroups(person, normalized));
    setFilter(normalized);
    setSearch("");
    setRemoved(selected.length - kept.length);
    if (kept.length !== selected.length) onChange(kept);
  }

  function changeSelection(next: ReservationAttendeeOption[]) {
    setRemoved(0);
    onChange(next);
  }

  function selectAll(checked: boolean) {
    const foundIds = new Set(found.map((person) => person.id));
    const others = selected.filter((person) => !foundIds.has(person.id));
    changeSelection(checked ? [...others, ...found] : others);
  }

  const groups: { value: AttendeeGroup; label: string; name: string }[] = [
    ...PROGRAMMES.map(({ code, name }) => ({ value: code, label: code, name })),
    { value: "TEACHERS", label: "Teachers", name: "Teachers" },
  ];

  return <fieldset disabled={disabled} className="min-w-0 space-y-4 rounded-xl border bg-muted/50 p-4">
    <legend className="sr-only">Attendees</legend>
    <div><p aria-hidden="true" className="font-heading text-lg font-medium">Attendees (optional)</p><p className="text-sm text-muted-foreground">Choose the groups, then the people. Only people from these groups are listed.</p></div>
    <div className="space-y-2"><p className="text-sm font-medium">Programme</p><div role="group" aria-label="Programme" className="flex flex-wrap gap-2">
      {groups.map(({ value, label, name }) => <Button key={value} type="button" variant="outline" size="sm" title={name} aria-label={name === label ? name : `${label}, ${name}`} aria-pressed={filter.groups.includes(value)} className={CHIP}
        onClick={() => changeFilter({ ...filter, groups: toggle(filter.groups, value) })}>{label}</Button>)}
    </div></div>
    <div className="space-y-2"><p className="text-sm font-medium">Year</p><div role="group" aria-label="Year" className="flex flex-wrap gap-2">
      <Button type="button" variant="outline" size="sm" disabled={!last} aria-pressed={last > 0 && !filter.years.length} className={CHIP} onClick={() => changeFilter({ ...filter, years: [] })}>All years</Button>
      {YEAR_LABELS.map((label, index) => <Button key={label} type="button" variant="outline" size="sm" disabled={index + 1 > last} aria-pressed={filter.years.includes(index + 1)} className={CHIP}
        onClick={() => changeFilter({ ...filter, years: toggle(filter.years, index + 1) })}>{label}</Button>)}
    </div></div>
    {removed > 0 && <p role="status" className="rounded-lg bg-secondary px-3 py-2 text-sm">{removed === 1 ? "1 person" : `${removed} people`} removed, because their group is no longer chosen.</p>}

    {!filter.groups.length ? <div className="rounded-lg border border-dashed border-input px-4 py-8 text-center text-sm"><p className="font-medium">Choose a programme to see its students</p><p className="mt-1 text-muted-foreground">You can choose several programmes and years.</p></div>
      : <div className="overflow-hidden rounded-lg border border-input bg-card">
        <div className="relative p-3"><Search aria-hidden="true" className="absolute top-1/2 left-5.5 size-4 -translate-y-1/2 text-muted-foreground" /><Input type="search" aria-label="Search in these groups" placeholder="Search in these groups" className="pl-8.5" value={search} onChange={(event) => setSearch(event.target.value)} onKeyDown={(event) => { if (event.key === "Enter") event.preventDefault(); }} /></div>
        {found.length === 0 ? <p className="border-t px-4 py-5 text-sm text-muted-foreground">{members.length ? "No one in these groups matches your search." : "No one in these groups has an active account."}</p> : <>
          <label className="flex min-h-11 cursor-pointer items-center gap-3 border-t bg-muted px-4 text-sm"><Checkbox checked={allSelected} onCheckedChange={(checked) => selectAll(checked === true)} /><span className="flex-1 font-semibold">{search.trim() ? `Select these ${found.length}` : `Select all ${found.length}`}</span><span className="text-muted-foreground tabular-nums">{selected.length} selected</span></label>
          <ul aria-label="People in the chosen groups" className="max-h-72 divide-y overflow-y-auto border-t">
            {found.slice(0, VISIBLE_PEOPLE).map((person) => <li key={person.id}><label className="flex min-h-11 cursor-pointer items-center gap-3 px-4 text-sm hover:bg-muted/60"><Checkbox checked={selectedIds.has(person.id)} onCheckedChange={() => changeSelection(selectedIds.has(person.id) ? selected.filter((item) => item.id !== person.id) : [...selected, person])} /><span className="min-w-0 flex-1 break-words">{person.fullName}</span><span className="shrink-0 text-xs text-muted-foreground">{groupLabel(person)}</span></label></li>)}
          </ul>
          {found.length > VISIBLE_PEOPLE && <p className="border-t px-4 py-2 text-xs text-muted-foreground">Showing the first {VISIBLE_PEOPLE} of {found.length}. Search to find someone else.</p>}
        </>}
      </div>}

    <div className="space-y-2 text-sm">
      <div className="flex flex-wrap justify-between gap-x-4 gap-y-1"><span className="font-semibold tabular-nums">{selected.length} selected + you = {total}</span><span className="text-muted-foreground">{capacity === undefined ? "Choose a classroom to check its seats" : `${classroomName} has ${capacity} seats`}</span></div>
      {capacity !== undefined && <div aria-hidden="true" className="h-2 overflow-hidden rounded-full bg-border"><div className={cn("h-full rounded-full", over ? "bg-destructive" : "bg-success")} style={{ width: `${Math.min(100, (total / capacity) * 100)}%` }} /></div>}
      {over > 0 && <p role="alert" className="font-medium text-destructive">Too many people for this classroom. Remove {over}, or choose a larger room.</p>}
    </div>
  </fieldset>;
}
