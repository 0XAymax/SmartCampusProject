"use client";

import { useState } from "react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { studiesLabel } from "@/lib/students/studies";
import type { ImportChange, ImportLine, ImportReport, ImportSituation } from "@/lib/types/student.types";

const PAGE_SIZE = 25;
const CHANGES: { value: ImportChange; label: string; badge: React.ComponentProps<typeof Badge>["variant"] }[] = [
  { value: "NEW", label: "New student", badge: "accent" },
  { value: "MOVE_UP", label: "Move up", badge: "success" },
  { value: "REPEAT", label: "Repeat the year", badge: "warning" },
  { value: "OTHER_CHANGE", label: "Other change", badge: "accent" },
  { value: "RE_ENROLLED", label: "Re-enrolled", badge: "accent" },
  { value: "GRADUATED", label: "Graduated", badge: "secondary" },
  { value: "EXPELLED", label: "Expelled", badge: "destructive" },
  { value: "UNCHANGED", label: "No change", badge: "outline" },
  { value: "PROBLEM", label: "Problem", badge: "outline" },
];

function situation(value: ImportSituation | null): string {
  if (!value) return "–";
  if (value.enrolment === "GRADUATED") return "Graduated";
  if (value.enrolment === "EXPELLED") return "Expelled";
  return studiesLabel(value.programme, value.studyYear);
}

function outcome(line: ImportLine): string {
  if (line.change === "PROBLEM") return line.problem ?? "";
  if (line.change === "GRADUATED") return "Leaves the school";
  if (line.change === "EXPELLED") return "Loses access";
  return situation(line.after);
}

interface ImportReviewProps {
  report: ImportReport;
  applying: boolean;
  error: string | null;
  onApply: () => void;
}

export function ImportReview({ report, applying, error, onApply }: ImportReviewProps) {
  const [filter, setFilter] = useState<ImportChange | null>(null);
  const [page, setPage] = useState(0);
  const [showMissing, setShowMissing] = useState(false);
  const [confirmed, setConfirmed] = useState(false);
  const expelled = report.counts.EXPELLED ?? 0;
  const applicable = report.lines.length - (report.counts.PROBLEM ?? 0);
  const lines = filter ? report.lines.filter((line) => line.change === filter) : report.lines;
  const visible = lines.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE);
  const missing = report.notInFile;

  return <>
    <div role="group" aria-label="Filter by change" className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-[repeat(auto-fit,minmax(9.5rem,1fr))]">
      {CHANGES.filter(({ value }) => report.counts[value]).map(({ value, label }) => <button key={value} type="button" aria-pressed={filter === value} onClick={() => { setFilter(filter === value ? null : value); setPage(0); }}
        className="rounded-xl border bg-card p-4 text-left text-sm transition-colors outline-none hover:bg-muted/50 focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-pressed:border-primary aria-pressed:bg-clay-muted/50">
        <span className="block">{label}</span><span className="mt-1.5 block font-heading text-3xl leading-none font-medium tabular-nums">{report.counts[value]}</span></button>)}
    </div>
    <section className="space-y-3" aria-labelledby="import-lines">
      <div className="flex flex-wrap items-baseline justify-between gap-2"><h3 id="import-lines" className="font-heading text-xl font-medium">{filter ? CHANGES.find(({ value }) => value === filter)!.label : "All rows"}</h3><p role="status" className="text-sm text-muted-foreground tabular-nums">Showing {page * PAGE_SIZE + 1}–{page * PAGE_SIZE + visible.length} of {lines.length}</p></div>
      <div className="rounded-xl border"><Table><TableHeader><TableRow><TableHead>Student</TableHead><TableHead>Now</TableHead><TableHead>After</TableHead><TableHead>Change</TableHead></TableRow></TableHeader>
        <TableBody>{visible.map((line) => { const change = CHANGES.find(({ value }) => value === line.change)!; return <TableRow key={line.line}>
          <TableCell><span className="font-medium">{line.fullName || "No name"}</span><span className="block text-xs text-muted-foreground tabular-nums">{line.massarCode || "No code"} · row {line.line}</span></TableCell>
          <TableCell className="text-muted-foreground">{situation(line.before)}</TableCell><TableCell className="font-medium whitespace-normal">{outcome(line)}</TableCell><TableCell><Badge variant={change.badge}>{change.label}</Badge></TableCell></TableRow>; })}</TableBody></Table></div>
      {lines.length > PAGE_SIZE && <div className="flex justify-end gap-2"><Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button><Button variant="outline" size="sm" disabled={(page + 1) * PAGE_SIZE >= lines.length} onClick={() => setPage(page + 1)}>Next</Button></div>}
    </section>
    {missing.length > 0 && <div className="rounded-xl bg-secondary p-4 text-sm"><div className="flex flex-wrap items-center justify-between gap-2"><p><span className="font-semibold">{missing.length === 1 ? "1 enrolled student is" : `${missing.length} enrolled students are`} not in the file.</span> They stay as they are now.</p><Button variant="outline" size="sm" aria-expanded={showMissing} onClick={() => setShowMissing(!showMissing)}>{showMissing ? "Hide" : "Show"}</Button></div>
      {showMissing && <ul className="mt-3 max-h-60 divide-y divide-border overflow-y-auto">{missing.map((student, index) => <li key={student.massarCode ?? index} className="flex flex-wrap justify-between gap-x-4 py-2"><span>{student.fullName}</span><span className="text-muted-foreground tabular-nums">{studiesLabel(student.programme, student.studyYear)} · {student.massarCode ?? "No code"}</span></li>)}</ul>}</div>}
    <Card size="sm"><CardContent className="flex flex-wrap items-center gap-4 text-sm">
      {expelled > 0 ? <label className="flex min-w-60 flex-1 cursor-pointer items-start gap-3"><Checkbox className="mt-0.5" checked={confirmed} onCheckedChange={(value) => setConfirmed(value === true)} /><span><span className="block font-medium">{expelled === 1 ? "I checked the student marked as expelled." : `I checked the ${expelled} students marked as expelled.`}</span><span className="text-muted-foreground">They will lose access and their upcoming reservations will be cancelled.</span></span></label>
        : <p className="min-w-60 flex-1 text-muted-foreground">Rows with a problem are skipped.</p>}
      <Button disabled={applying || !applicable || (expelled > 0 && !confirmed)} onClick={onApply}>{applying ? "Applying…" : `Apply ${applicable} ${applicable === 1 ? "change" : "changes"}`}</Button>
      {error && <p role="alert" className="w-full text-destructive">{error}</p>}
    </CardContent></Card>
  </>;
}
