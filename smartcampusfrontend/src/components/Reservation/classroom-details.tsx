"use client";

import { useState } from "react";
import { ChevronDown, TriangleAlert } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { formatReservationDate } from "@/components/Reservation/reservation-display";
import { useClassroomProblems } from "@/hooks/use-problem-reports";
import { CLASSROOM_EQUIPMENT_LABELS } from "@/lib/types/classroom.types";
import type { ReservationClassroomOption } from "@/lib/types/reservation.types";
import { PROBLEM_CATEGORY_LABELS, PROBLEM_STATUS_LABELS } from "@/services/problem-report.service";

/** Informational only: reported problems never prevent a reservation. */
export function ClassroomDetails({ classroom }: { classroom: ReservationClassroomOption }) {
  const problems = useClassroomProblems(classroom.id);
  const [expanded, setExpanded] = useState(false);
  const count = problems.data?.length ?? 0;

  return (
    <div className="space-y-3 rounded-lg border bg-muted/50 p-4 text-sm">
      <div className="space-y-1.5">
        <p className="font-medium">Equipment</p>
        {classroom.equipment.length > 0 ? (
          <ul className="flex flex-wrap gap-1">
            {classroom.equipment.map((item) => (
              <li key={item}>
                <Badge variant="secondary">{CLASSROOM_EQUIPMENT_LABELS[item]}</Badge>
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-xs text-muted-foreground">No equipment listed for this classroom.</p>
        )}
      </div>

      {problems.isError && (
        <div role="status" className="flex items-center gap-2 text-xs text-muted-foreground">
          <span>Could not check for reported problems. You can still submit your request.</span>
          <Button type="button" variant="outline" size="sm" onClick={() => problems.refetch()}>
            Retry
          </Button>
        </div>
      )}

      {count > 0 && (
        <div className="rounded-md border border-warning/30 bg-warning-muted/60">
          <button
            type="button"
            className="flex w-full items-center gap-2 rounded-md p-2.5 text-left outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
            aria-expanded={expanded}
            aria-controls="classroom-problems"
            onClick={() => setExpanded((current) => !current)}
          >
            <TriangleAlert className="size-4 shrink-0 text-warning" />
            <span role="status" className="flex-1 font-medium">
              {count} {count === 1 ? "problem" : "problems"} reported on this classroom
            </span>
            <span className="text-xs text-muted-foreground">{expanded ? "Hide details" : "See details"}</span>
            <ChevronDown className={`size-4 shrink-0 transition-transform ${expanded ? "rotate-180" : ""}`} />
          </button>
          {expanded && (
            <ul id="classroom-problems" className="max-h-64 divide-y divide-warning/20 overflow-y-auto border-t border-warning/20 px-2.5">
              {problems.data?.map((problem) => (
                <li key={problem.id} className="space-y-1 py-2.5">
                  <div className="flex items-center justify-between gap-2">
                    <p className="text-xs text-muted-foreground">
                      {PROBLEM_CATEGORY_LABELS[problem.category]} · {formatReservationDate(problem.createdAt)}
                    </p>
                    <Badge variant="outline">{PROBLEM_STATUS_LABELS[problem.status]}</Badge>
                  </div>
                  <p className="break-words whitespace-pre-wrap">{problem.description}</p>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
}
