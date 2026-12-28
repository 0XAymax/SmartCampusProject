import type { DayOfWeek, HourUsage } from "@/services/statistics.service";

export const DAY_LABELS: Record<DayOfWeek, string> = {
  MONDAY: "Monday", TUESDAY: "Tuesday", WEDNESDAY: "Wednesday", THURSDAY: "Thursday",
  FRIDAY: "Friday", SATURDAY: "Saturday", SUNDAY: "Sunday",
};

const hoursFormat = new Intl.NumberFormat("en-GB", { maximumFractionDigits: 2 });

export function formatHours(hours: number) {
  return hoursFormat.format(hours);
}

export function formatHour(hour: number) {
  return `${String(hour).padStart(2, "0")}:00`;
}

export function formatSlot({ hour }: Pick<HourUsage, "hour">) {
  return `${formatHour(hour)}–${formatHour((hour + 1) % 24)}`;
}
