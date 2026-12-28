export const CLASSROOM_TYPES = ["SPORT", "LAB", "REGULAR", "AMPHI", "THEATRE"] as const;
export type ClassroomType = (typeof CLASSROOM_TYPES)[number];

export const CLASSROOM_TYPE_LABELS: Record<ClassroomType, string> = {
  SPORT: "Sport",
  LAB: "Lab",
  REGULAR: "Regular",
  AMPHI: "Amphitheatre",
  THEATRE: "Theatre",
};

export interface Classroom {
  id: string;
  name: string;
  department: string;
  type: ClassroomType;
  capacity: number;
  description: string | null;
  createdById: string;
  createdByEmail: string;
  createdAt: string;
  updatedAt: string;
}

export interface ClassroomRequest {
  name: string;
  department: string;
  type: ClassroomType;
  capacity: number;
  description: string | null;
}
