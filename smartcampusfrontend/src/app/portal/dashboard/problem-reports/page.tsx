"use client";

import { useState, type FormEvent } from "react";
import { toast } from "sonner";
import { ReportList } from "@/components/ProblemReport/report-list";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { useProblemClassrooms, useProblemReportActions } from "@/hooks/use-problem-reports";
import { ApiError } from "@/lib/api/client";
import type { ProblemCategory } from "@/services/problem-report.service";

export default function MemberProblemReportsPage() {
  const rooms = useProblemClassrooms();
  const { create } = useProblemReportActions();
  const [classroomId, setClassroomId] = useState("");
  const [category, setCategory] = useState<ProblemCategory>("EQUIPMENT");
  const [description, setDescription] = useState("");
  const [error, setError] = useState("");

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    if (!classroomId || !description.trim()) { setError("Choose a classroom and describe the problem."); return; }
    create.mutate({ classroomId, category, description: description.trim() }, {
      onSuccess: () => { setDescription(""); setClassroomId(""); toast.success("Problem report submitted"); },
      onError: err => setError(err instanceof ApiError ? err.userMessage : "Could not submit the report."),
    });
  }

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div><h2 className="text-display-sm">Problem reports</h2><p className="mt-1 text-sm text-muted-foreground">Report a classroom issue and follow its progress.</p></div>
    <Card><CardHeader><CardTitle>Report a problem</CardTitle></CardHeader><CardContent>
      <form onSubmit={submit} className="grid max-w-2xl gap-4">
        <div className="grid gap-2"><Label htmlFor="report-room">Classroom</Label>
          <select id="report-room" className="h-10 rounded-md border bg-background px-3 text-sm" value={classroomId} onChange={event => setClassroomId(event.target.value)} required disabled={rooms.isPending || rooms.isError || create.isPending}>
            <option value="">{rooms.isPending ? "Loading classrooms…" : "Select a classroom"}</option>
            {rooms.data?.map(room => <option key={room.id} value={room.id}>{room.name} — {room.department}</option>)}
          </select>
          {rooms.isError && <div role="alert" className="flex items-center gap-2 text-sm">Could not load classrooms. <Button type="button" size="sm" variant="outline" onClick={() => rooms.refetch()}>Try again</Button></div>}
          {rooms.data?.length === 0 && <p className="text-sm text-muted-foreground">No classrooms are available to report.</p>}
        </div>
        <div className="grid gap-2"><Label htmlFor="report-category">Category</Label><select id="report-category" className="h-10 rounded-md border bg-background px-3 text-sm" value={category} onChange={event => setCategory(event.target.value as ProblemCategory)}><option value="EQUIPMENT">Equipment</option><option value="CLEANLINESS">Cleanliness</option><option value="NETWORK">Network</option><option value="OTHER">Other</option></select></div>
        <div className="grid gap-2"><Label htmlFor="report-description">Description</Label><Textarea id="report-description" value={description} onChange={event => setDescription(event.target.value)} maxLength={2000} required rows={4} placeholder="Describe the issue" /><p className="text-xs text-muted-foreground">{description.length}/2000 characters</p></div>
        {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
        <div><Button type="submit" disabled={create.isPending || rooms.isPending || rooms.isError || !rooms.data?.length}>{create.isPending ? "Submitting…" : "Submit report"}</Button></div>
      </form>
    </CardContent></Card>
    <ReportList audience="member" />
  </main>;
}
