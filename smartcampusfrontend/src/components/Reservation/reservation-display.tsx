import { Badge } from "@/components/ui/badge";
import type { InvitationStatus, ReservationStatus } from "@/lib/types/reservation.types";

const statusLabels: Record<ReservationStatus | InvitationStatus, string> = {
  PENDING_APPROVAL: "Pending approval",
  APPROVED: "Approved",
  REJECTED: "Rejected",
  CANCELLED: "Cancelled",
  PENDING: "Pending",
  ACCEPTED: "Accepted",
  DECLINED: "Declined",
};

export function StatusBadge({ status }: { status: ReservationStatus | InvitationStatus }) {
  const variant = status === "REJECTED" || status === "CANCELLED" || status === "DECLINED"
    ? "destructive" : status === "APPROVED" || status === "ACCEPTED" ? "success" : "warning";
  return <Badge variant={variant}><span aria-hidden="true" className="size-1.5 rounded-full bg-current" />{statusLabels[status]}</Badge>;
}

const dateFormatter = new Intl.DateTimeFormat("en-GB", {
  dateStyle: "medium",
  timeStyle: "short",
  timeZone: "Africa/Casablanca",
});

export function formatReservationDate(value: string) {
  return dateFormatter.format(new Date(value));
}
