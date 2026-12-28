export const queryKeys = {
  reservations: {
    all: ["reservations", "all"] as const,
    pending: ["reservations", "pending"] as const,
    detail: (id: string) => ["reservations", "detail", id] as const,
    personal: (userId: string) => ["personal-reservations", userId] as const,
    mine: (userId: string) => ["personal-reservations", userId, "mine"] as const,
    invitations: (userId: string) => ["personal-reservations", userId, "invitations"] as const,
    personalDetail: (userId: string, id: string) => ["personal-reservations", userId, "detail", id] as const,
    classroomOptions: (userId: string) => ["reservation-options", userId, "classrooms"] as const,
    availableClassrooms: (userId: string, start: string, end: string) => ["reservation-options", userId, "available-classrooms", start, end] as const,
    attendeeOptions: (userId: string) => ["reservation-options", userId, "attendees"] as const,
  },
  classrooms: {
    all: ["classrooms"] as const,
    detail: (id: string) => ["classrooms", id] as const,
  },
} as const;
