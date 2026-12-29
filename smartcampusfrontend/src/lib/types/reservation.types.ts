import type { Programme } from "@/lib/students/studies";
import type { ClassroomEquipment, ClassroomType } from "@/lib/types/classroom.types";

export type ReservationStatus = "PENDING_APPROVAL" | "APPROVED" | "REJECTED" | "CANCELLED";
export type ReservationType = "COURSE" | "EXAM" | "STUDY" | "CLUB_MEETING" | "EVENT";
export const RESERVATION_TYPE_LABELS: Record<ReservationType, string> = {
  COURSE: "Course", EXAM: "Exam", STUDY: "Study", CLUB_MEETING: "Club meeting", EVENT: "Event",
};
export type InvitationStatus = "PENDING" | "ACCEPTED" | "DECLINED";

export interface ReservationAttendee {
  invitationId: string;
  userId: string;
  fullName: string;
  status: InvitationStatus;
}

export interface Reservation {
  id: string;
  classroomId: string;
  classroomName: string;
  classroomType: ClassroomType;
  reservationType: ReservationType;
  clubId: string | null;
  clubName: string | null;
  title: string;
  reason: string | null;
  organizerId: string;
  organizerName: string;
  startTime: string;
  endTime: string;
  status: ReservationStatus;
  reviewedById: string | null;
  reviewedAt: string | null;
  reviewComment: string | null;
  attendees: ReservationAttendee[];
}

export interface MoveReservation {
  classroomId: string;
  startTime: string;
  endTime: string;
}

export interface ReservationDecision {
  approved: boolean;
  comment?: string;
}

export interface ReservationInvitation {
  invitationId: string;
  reservationId: string;
  title: string;
  classroomName: string;
  startTime: string;
  endTime: string;
  status: InvitationStatus;
  respondedAt: string | null;
}

export interface CreateReservation {
  reservationType: Extract<ReservationType, "STUDY" | "CLUB_MEETING" | "EVENT">;
  classroomId: string;
  clubId?: string;
  title: string;
  reason?: string;
  startTime: string;
  endTime: string;
  attendeeIds: string[];
}

export interface ReservationClassroomOption {
  id: string;
  name: string;
  department: string;
  type: ClassroomType;
  capacity: number;
  equipment: ClassroomEquipment[];
}

export interface ReservationAttendeeOption {
  id: string;
  fullName: string;
  role: "STUDENT" | "TEACHER";
  /** Only sent to teachers. */
  programme: Programme | null;
  studyYear: number | null;
}
