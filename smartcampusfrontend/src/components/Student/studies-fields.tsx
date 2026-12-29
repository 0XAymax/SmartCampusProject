"use client";

import { GraduationCap } from "lucide-react";
import { ChoiceGroup } from "@/components/Student/choice-group";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectGroup, SelectItem, SelectLabel, SelectTrigger, SelectValue } from "@/components/ui/select";
import { CYCLE_LABELS, MASSAR_PATTERN, PROGRAMMES, programmeInfo, yearLabel, type Cycle, type Programme } from "@/lib/students/studies";

export interface StudiesForm {
  massarCode: string;
  cycle: Cycle | null;
  programme: Programme | null;
  studyYear: number | null;
}

export const emptyStudies: StudiesForm = { massarCode: "", cycle: null, programme: null, studyYear: null };

const CYCLES = (Object.keys(CYCLE_LABELS) as Cycle[]).map((value) => ({ value, label: CYCLE_LABELS[value] }));
const ENGINEERING = PROGRAMMES.filter((programme) => programme.cycle === "ENGINEERING");
const DEPARTMENTS = [...new Set(ENGINEERING.map((programme) => programme.department!))];

export function StudiesFields({ value, onChange }: { value: StudiesForm; onChange: (value: StudiesForm) => void }) {
  const programme = value.programme && programmeInfo(value.programme);

  function changeCycle(cycle: Cycle) {
    if (cycle === value.cycle) return;
    const options = PROGRAMMES.filter((item) => item.cycle === cycle);
    // Cycles with a single programme need no choice.
    onChange({ ...value, cycle, programme: options.length === 1 ? options[0].code : null, studyYear: null });
  }

  return <fieldset className="min-w-0 space-y-4 rounded-xl border bg-muted/50 p-4">
    <legend className="sr-only">Studies</legend>
    <p aria-hidden="true" className="flex items-center gap-2 font-heading text-lg font-medium"><GraduationCap className="size-5 text-clay" strokeWidth={1.5} /> Studies</p>
    <div className="space-y-1.5"><Label htmlFor="massar-code">Massar code</Label>
      <Input id="massar-code" required pattern={MASSAR_PATTERN} title="One letter followed by 9 digits" maxLength={10} autoComplete="off" value={value.massarCode} onChange={(event) => onChange({ ...value, massarCode: event.target.value.toUpperCase() })} />
      <p className="text-xs text-muted-foreground">One letter and 9 digits. It identifies the student in files.</p></div>
    <ChoiceGroup label="Cycle" options={CYCLES} value={value.cycle} onChange={changeCycle} className="grid-flow-row grid-cols-2" />
    {value.cycle === "ENGINEERING" && <div className="space-y-1.5"><Label htmlFor="programme">Programme</Label>
      <Select value={value.programme ?? ""} onValueChange={(code) => onChange({ ...value, programme: code as Programme })}>
        <SelectTrigger id="programme" className="w-full min-w-0 [&>span]:truncate"><SelectValue placeholder="Select a programme">{programme && `${programme.code} · ${programme.name}`}</SelectValue></SelectTrigger>
        <SelectContent>{DEPARTMENTS.map((department) => <SelectGroup key={department}><SelectLabel>{department}</SelectLabel>
          {ENGINEERING.filter((item) => item.department === department).map((item) => <SelectItem key={item.code} value={item.code}><span className="w-12 shrink-0 font-semibold">{item.code}</span> {item.name}</SelectItem>)}
        </SelectGroup>)}</SelectContent>
      </Select></div>}
    {(value.cycle === "MASTER" || value.cycle === "DOCTORATE") && programme && <p className="text-sm"><span className="font-semibold">{programme.code}</span> · {programme.name}</p>}
    {programme && <ChoiceGroup label="Year" value={value.studyYear} onChange={(studyYear) => onChange({ ...value, studyYear })}
      options={Array.from({ length: programme.years }, (_, index) => ({ value: index + 1, label: yearLabel(programme.code, index + 1) }))} />}
  </fieldset>;
}

/** Null until every field is chosen. The Massar code format is checked by the browser and the server. */
export function completeStudies({ massarCode, programme, studyYear }: StudiesForm) {
  return massarCode && programme && studyYear ? { massarCode, programme, studyYear } : null;
}
