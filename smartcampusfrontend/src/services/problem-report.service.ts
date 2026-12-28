import { api } from "@/lib/api/client";

export type ProblemCategory = "EQUIPMENT" | "CLEANLINESS" | "NETWORK" | "OTHER";
export type ProblemStatus = "OPEN" | "IN_PROGRESS" | "RESOLVED";
export type ProblemReport = {
  id: string; classroomId: string; classroomName: string; reporterId: string | null;
  reporterName: string | null; category: ProblemCategory; description: string;
  status: ProblemStatus; createdAt: string; updatedAt: string;
};
export type ProblemClassroom = { id: string; name: string; department: string };
export type CreateProblemReport = { classroomId: string; category: ProblemCategory; description: string };

const base = "/api/problem-reports";
export const problemReportService = {
  classrooms: () => api.get<ProblemClassroom[]>(`${base}/classrooms`),
  mine: () => api.get<ProblemReport[]>(`${base}/mine`),
  all: () => api.get<ProblemReport[]>(base),
  create: (data: CreateProblemReport) => api.post<ProblemReport>(base, data),
  updateStatus: (id: string, status: ProblemStatus) => api.patch<ProblemReport>(`${base}/${encodeURIComponent(id)}/status`, { status }),
};
