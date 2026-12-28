"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useSession } from "next-auth/react";
import { problemReportService, type CreateProblemReport, type ProblemStatus } from "@/services/problem-report.service";

export function useProblemReports(audience: "admin" | "member") {
  const { data: session, status } = useSession();
  return useQuery({
    queryKey: ["problem-reports", audience, session?.user?.email],
    queryFn: audience === "admin" ? problemReportService.all : problemReportService.mine,
    enabled: status === "authenticated" && Boolean(session?.user?.email),
    staleTime: 0, refetchOnWindowFocus: true,
  });
}

export function useProblemClassrooms() {
  const { data: session, status } = useSession();
  return useQuery({
    queryKey: ["problem-report-classrooms", session?.user?.email],
    queryFn: problemReportService.classrooms,
    enabled: status === "authenticated" && Boolean(session?.user?.email),
    staleTime: 0, refetchOnWindowFocus: true,
  });
}

export function useClassroomProblems(classroomId: string) {
  const { data: session, status } = useSession();
  return useQuery({
    queryKey: ["problem-reports", "classroom", classroomId, session?.user?.email],
    queryFn: () => problemReportService.unresolvedForClassroom(classroomId),
    enabled: status === "authenticated" && Boolean(session?.user?.email) && !!classroomId,
    staleTime: 0, refetchOnWindowFocus: true,
  });
}

export function useProblemReportActions() {
  const client = useQueryClient();
  const refresh = () => client.invalidateQueries({ queryKey: ["problem-reports"] });
  return {
    create: useMutation({ mutationFn: (data: CreateProblemReport) => problemReportService.create(data), onSettled: refresh }),
    update: useMutation({ mutationFn: ({ id, status }: { id: string; status: ProblemStatus }) => problemReportService.updateStatus(id, status), onSettled: refresh }),
  };
}
