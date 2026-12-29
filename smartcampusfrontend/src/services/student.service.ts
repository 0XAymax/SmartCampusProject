import { api } from "@/lib/api/client";
import type { ImportReport, ImportResult, StudentImportRow, UpdateStudiesRequest } from "@/lib/types/student.types";
import type { User } from "@/lib/types/user.types";

const BASE = "/api/students";

export const studentService = {
  updateStudies: (id: string, data: UpdateStudiesRequest) => api.put<User>(`${BASE}/${encodeURIComponent(id)}/studies`, data),
  previewImport: (rows: StudentImportRow[]) => api.post<ImportReport>(`${BASE}/import/preview`, { rows }),
  applyImport: (rows: StudentImportRow[], confirmedExpelled: number) => api.post<ImportResult>(`${BASE}/import`, { rows, confirmedExpelled }),
};
