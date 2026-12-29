"use client";

import { useRef, useState } from "react";
import Link from "next/link";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Check, Download, FileSpreadsheet, Upload } from "lucide-react";
import { ImportGuide } from "@/components/Student/import-guide";
import { ImportReview } from "@/components/Student/import-review";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ApiError } from "@/lib/api/client";
import { downloadCsv, toCsv } from "@/lib/csv";
import { ImportFileError, readImportFile } from "@/lib/students/import-file";
import type { ImportReport, ImportResult, StudentImportRow } from "@/lib/types/student.types";
import { cn } from "@/lib/utils";
import { studentService } from "@/services/student.service";

const STEPS = ["Add the file", "Check the changes", "Done"];

interface Checked {
  fileName: string;
  rows: StudentImportRow[];
  report: ImportReport;
}

function messageOf(error: unknown): string {
  if (error instanceof ImportFileError) return error.message;
  if (error instanceof ApiError) return error.userMessage;
  return "The file could not be read. Try again.";
}

function Done({ result }: { result: ImportResult }) {
  const [saved, setSaved] = useState(false);
  const { counts, skipped, newAccounts } = result;
  const applied = Object.entries(counts).reduce((sum, [change, count]) => (change === "PROBLEM" ? sum : sum + count), 0);
  const parts = ([["NEW", "accounts created"], ["MOVE_UP", "moved up"], ["REPEAT", "repeat"], ["OTHER_CHANGE", "changed"], ["RE_ENROLLED", "re-enrolled"], ["GRADUATED", "graduated"], ["EXPELLED", "expelled"], ["UNCHANGED", "unchanged"]] as const)
    .filter(([change]) => counts[change]).map(([change, label]) => `${counts[change]} ${label}`);

  return <Card><CardContent className="flex flex-col items-center gap-3 py-10 text-center">
    <span className="grid size-14 place-items-center rounded-full bg-success-muted text-success"><Check aria-hidden="true" className="size-7" /></span>
    <h3 className="font-heading text-2xl font-medium">{applied} students up to date</h3>
    <p className="max-w-lg text-sm text-muted-foreground">{parts.join(", ")}.{skipped.length > 0 && ` ${skipped.length} ${skipped.length === 1 ? "row" : "rows"} with a problem ${skipped.length === 1 ? "was" : "were"} skipped.`}</p>
    {newAccounts.length > 0 && <div className="mt-2 max-w-lg rounded-xl border border-warning/40 bg-warning-muted/50 p-4 text-sm"><p className="font-medium">Download the temporary passwords now</p><p className="mt-1 text-muted-foreground">They are shown only once and cannot be read again. Each student must change theirs after signing in.</p>
      <Button className="mt-3" variant={saved ? "outline" : "default"} onClick={() => { downloadCsv(toCsv([["massar_code", "name", "email", "temporary_password"], ...newAccounts.map((account) => [account.massarCode, account.fullName, account.email, account.temporaryPassword])]), "temporary-passwords.csv"); setSaved(true); }}><Download /> Temporary passwords ({newAccounts.length})</Button></div>}
    <div className="mt-2 flex flex-wrap justify-center gap-2">
      {skipped.length > 0 && <Button variant="outline" onClick={() => downloadCsv(toCsv([["line", "massar_code", "name", "problem"], ...skipped.map((line) => [line.line, line.massarCode, line.fullName, line.problem ?? ""])]), "skipped-rows.csv")}><Download /> Skipped rows ({skipped.length})</Button>}
      <Button asChild variant={newAccounts.length > 0 && !saved ? "outline" : "default"}><Link href="/admin/dashboard/users">Back to users</Link></Button>
    </div>
  </CardContent></Card>;
}

export default function ImportStudentsPage() {
  const queryClient = useQueryClient();
  const input = useRef<HTMLInputElement>(null);
  const [checked, setChecked] = useState<Checked | null>(null);
  const [dragging, setDragging] = useState(false);
  const check = useMutation({
    mutationFn: async (file: File): Promise<Checked> => {
      const rows = await readImportFile(file);
      return { fileName: file.name, rows, report: await studentService.previewImport(rows) };
    },
    onSuccess: setChecked,
    // The error is shown on the page.
    meta: { silent: true },
  });
  const apply = useMutation({
    mutationFn: ({ rows, report }: Checked) => studentService.applyImport(rows, report.counts.EXPELLED ?? 0),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["users"] }),
    meta: { silent: true },
  });
  const step = apply.isSuccess ? 2 : checked ? 1 : 0;

  function choose(file: File | undefined) {
    if (file && !check.isPending) check.mutate(file);
  }

  return <div className="flex flex-1 flex-col gap-6 p-6">
    <div><Button asChild variant="ghost" size="sm"><Link href="/admin/dashboard/users"><ArrowLeft /> Back to users</Link></Button></div>
    <div><h2 className="text-display-sm">Update students from a file</h2><p className="mt-1 text-sm text-muted-foreground">Move everyone to their new year and add new students, with one file.</p></div>
    <ol className="flex flex-wrap gap-x-8 gap-y-3 text-sm">{STEPS.map((label, index) => <li key={label} aria-current={index === step ? "step" : undefined} className={cn("flex items-center gap-2.5", index === step ? "font-semibold" : "text-muted-foreground")}>
      <span aria-hidden="true" className={cn("grid size-6.5 place-items-center rounded-full text-xs font-semibold", index === step ? "bg-primary text-primary-foreground" : index < step ? "bg-clay-muted text-primary" : "bg-secondary")}>{index + 1}</span>{label}</li>)}</ol>

    {apply.data ? <Done result={apply.data} />
      : checked ? <>
        <Card size="sm"><CardContent className="flex flex-wrap items-center gap-4"><FileSpreadsheet aria-hidden="true" className="size-6 shrink-0 text-clay" strokeWidth={1.5} /><div className="min-w-0 flex-1"><p className="font-semibold break-words">{checked.fileName}</p><p className="text-sm text-muted-foreground">{checked.rows.length} {checked.rows.length === 1 ? "row" : "rows"}. Nothing has changed yet.</p></div><Button variant="outline" size="sm" disabled={apply.isPending} onClick={() => { setChecked(null); apply.reset(); }}>Choose another file</Button></CardContent></Card>
        <ImportReview report={checked.report} applying={apply.isPending} error={apply.isError ? messageOf(apply.error) : null} onApply={() => apply.mutate(checked)} />
      </>
      : <div className="grid items-start gap-5 xl:grid-cols-2">
        <Card><CardHeader><CardTitle>Add the file</CardTitle><CardDescription>CSV or Excel (.xlsx), up to 5 MB.</CardDescription></CardHeader><CardContent className="space-y-4">
          <input ref={input} type="file" accept=".csv,.xlsx" className="sr-only" tabIndex={-1} aria-hidden="true" onChange={(event) => { choose(event.target.files?.[0]); event.target.value = ""; }} />
          <button type="button" disabled={check.isPending} onClick={() => input.current?.click()}
            onDragOver={(event) => { event.preventDefault(); setDragging(true); }} onDragLeave={() => setDragging(false)}
            onDrop={(event) => { event.preventDefault(); setDragging(false); choose(event.dataTransfer.files[0]); }}
            className={cn("flex min-h-52 w-full flex-col items-center justify-center gap-2 rounded-xl border border-dashed border-input bg-muted/50 p-6 text-sm transition-colors outline-none hover:bg-muted focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50", dragging && "border-primary bg-clay-muted")}>
            <span className="mb-1 grid size-11 place-items-center rounded-xl bg-clay-muted text-primary"><Upload aria-hidden="true" className="size-5" /></span>
            <span className="font-semibold">{check.isPending ? "Checking the file…" : "Drop your file here, or choose one"}</span>
            <span className="text-muted-foreground">Nothing changes until you confirm in the next step.</span>
          </button>
          {check.isError && <p role="alert" className="text-sm text-destructive">{messageOf(check.error)}</p>}
        </CardContent></Card>
        <ImportGuide />
      </div>}
  </div>;
}
