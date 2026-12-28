export const CLASSROOM_TYPES = ["SPORT", "LAB", "REGULAR", "AMPHI", "THEATRE"] as const;
export type ClassroomType = (typeof CLASSROOM_TYPES)[number];

export const CLASSROOM_TYPE_LABELS: Record<ClassroomType, string> = {
  SPORT: "Sport",
  LAB: "Lab",
  REGULAR: "Regular",
  AMPHI: "Amphitheatre",
  THEATRE: "Theatre",
};

export const CLASSROOM_EQUIPMENT = [
  "PROJECTOR",
  "INTERACTIVE_SCREEN",
  "TELEVISION",
  "WHITEBOARD",
  "COMPUTERS",
  "SOUND_SYSTEM",
  "MICROPHONE",
  "VIDEO_CONFERENCING",
  "AIR_CONDITIONING",
  "LAB_EQUIPMENT",
  "SPORTS_EQUIPMENT",
  "STAGE_LIGHTING",
] as const;
export type ClassroomEquipment = (typeof CLASSROOM_EQUIPMENT)[number];

export const CLASSROOM_EQUIPMENT_LABELS: Record<ClassroomEquipment, string> = {
  PROJECTOR: "Projector",
  INTERACTIVE_SCREEN: "Interactive screen",
  TELEVISION: "Television",
  WHITEBOARD: "Whiteboard",
  COMPUTERS: "Computers",
  SOUND_SYSTEM: "Sound system",
  MICROPHONE: "Microphone",
  VIDEO_CONFERENCING: "Video conferencing",
  AIR_CONDITIONING: "Air conditioning",
  LAB_EQUIPMENT: "Lab equipment",
  SPORTS_EQUIPMENT: "Sports equipment",
  STAGE_LIGHTING: "Stage lighting",
};

export interface Classroom {
  id: string;
  name: string;
  department: string;
  type: ClassroomType;
  capacity: number;
  description: string | null;
  equipment: ClassroomEquipment[];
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
  equipment: ClassroomEquipment[];
}
