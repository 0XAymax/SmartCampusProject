"use client";

import { ReportList } from "@/components/ProblemReport/report-list";

export default function AdminProblemReportsPage() {
  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div><h2 className="text-display-sm">Problem reports</h2><p className="mt-1 text-sm text-muted-foreground">Review classroom issues and update their progress.</p></div>
    <ReportList audience="admin" />
  </main>;
}
