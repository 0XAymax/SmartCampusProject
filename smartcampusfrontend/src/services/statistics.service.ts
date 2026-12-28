import { api } from "@/lib/api/client";
import { toApiPeriod, type Period } from "@/lib/statistics/period";
import type { ReservationType } from "@/lib/types/reservation.types";

export type DayOfWeek = "MONDAY" | "TUESDAY" | "WEDNESDAY" | "THURSDAY" | "FRIDAY" | "SATURDAY" | "SUNDAY";

export interface RoomUsage {
  classroomId: string;
  classroomName: string;
  reservedHours: number;
  /** Types without reserved hours are absent. */
  reservedHoursByType: Partial<Record<ReservationType, number>>;
}

export interface HourUsage {
  dayOfWeek: DayOfWeek;
  hour: number;
  reservedHours: number;
}

export interface UsageReport {
  from: string;
  /** Excluded from the report. */
  to: string;
  rooms: RoomUsage[];
  busiestHours: HourUsage[];
  leastUsedRooms: RoomUsage[];
}

export const statisticsService = {
  rooms: (period: Period, signal?: AbortSignal) =>
    api.get<UsageReport>("/api/statistics/rooms", { params: toApiPeriod(period), signal }),
  roomsCsv: (period: Period) =>
    api.get<string>("/api/statistics/rooms.csv", { params: toApiPeriod(period), responseType: "text" }),
};
