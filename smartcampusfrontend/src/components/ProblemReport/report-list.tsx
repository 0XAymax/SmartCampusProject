"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { NativeSelect } from "@/components/ui/native-select";
import { formatReservationDate } from "@/components/Reservation/reservation-display";
import { useProblemReportActions, useProblemReports } from "@/hooks/use-problem-reports";
import { ApiError } from "@/lib/api/client";
import { PROBLEM_CATEGORY_LABELS, PROBLEM_STATUS_LABELS as labels, type ProblemStatus } from "@/services/problem-report.service";

const statusVariant: Record<ProblemStatus, "warning" | "accent" | "success"> = { OPEN: "warning", IN_PROGRESS: "accent", RESOLVED: "success" };

export function ReportList({ audience }: { audience: "admin" | "member" }) {
  const reports = useProblemReports(audience);
  const { update } = useProblemReportActions();
  const [filter, setFilter] = useState<ProblemStatus | "ALL">("ALL");
  const filtered = reports.data?.filter(report => filter === "ALL" || report.status === filter);

  function changeStatus(id: string, status: ProblemStatus) {
    update.mutate({ id, status }, {
      onSuccess: () => toast.success("Report status updated"),
      onError: error => toast.error(error instanceof ApiError ? error.userMessage : "Could not update report"),
    });
  }

  return <section className="space-y-4" aria-label="Problem reports">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h3 className="font-heading text-xl font-medium">{audience === "member" ? "My reports" : "Reports"}</h3>
      <label className="flex items-center gap-2 text-sm">Status
        <NativeSelect className="w-40" value={filter} onChange={event => setFilter(event.target.value as ProblemStatus | "ALL")}>
          <option value="ALL">All</option>{Object.entries(labels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </NativeSelect>
      </label>
    </div>
    {reports.isError && <div role="alert" className="flex items-center gap-3 text-sm"><span>Could not load reports.{reports.data && " The list may be out of date."}</span><Button size="sm" variant="outline" onClick={() => reports.refetch()}>Try again</Button></div>}
    {reports.isPending ? <p className="text-sm">Loading reports…</p> : filtered?.length === 0 ? <p className="rounded-xl border border-dashed p-10 text-center text-sm text-muted-foreground">No reports found.</p> :
      <div className="space-y-3">{filtered?.map(report => <Card key={report.id} size="sm"><CardContent className="space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3"><div><h4 className="font-semibold">{report.classroomName}</h4><p className="text-sm text-muted-foreground">{PROBLEM_CATEGORY_LABELS[report.category]} · {formatReservationDate(report.createdAt)}{audience === "admin" && ` · ${report.reporterName ?? "Deleted user"}`}</p></div><Badge variant={statusVariant[report.status]}>{labels[report.status]}</Badge></div>
        <p className="whitespace-pre-wrap break-words text-sm">{report.description}</p>
        {audience === "admin" && <label className="flex flex-wrap items-center gap-2 text-sm">Update status
          <NativeSelect aria-label={`Update status for ${report.classroomName} report from ${formatReservationDate(report.createdAt)}`} className="w-40" value={report.status} disabled={update.isPending} onChange={event => changeStatus(report.id, event.target.value as ProblemStatus)}>
            {Object.entries(labels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </NativeSelect>
        </label>}
      </CardContent></Card>)}</div>}
  </section>;
}
