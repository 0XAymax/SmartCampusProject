"use client";

import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { formatHours } from "@/components/Statistics/format";
import { RESERVATION_TYPE_LABELS, type ReservationType } from "@/lib/types/reservation.types";
import type { RoomUsage } from "@/services/statistics.service";

/** Order and colors are fixed so a type looks the same in every period. */
const TYPES: { type: ReservationType; color: string; always: boolean }[] = [
  { type: "COURSE", color: "bg-chart-1", always: false },
  { type: "EXAM", color: "bg-chart-2", always: false },
  { type: "STUDY", color: "bg-chart-3", always: true },
  { type: "CLUB_MEETING", color: "bg-chart-4", always: true },
  { type: "EVENT", color: "bg-chart-5", always: true },
];

function UsageBar({ room, max }: { room: RoomUsage; max: number }) {
  const segments = TYPES.flatMap(({ type, color }) => {
    const hours = room.reservedHoursByType[type] ?? 0;
    return hours > 0 ? [{ type, color, hours }] : [];
  });
  if (segments.length === 0) return <div className="h-3.5 border-l border-input" />;

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <div aria-hidden="true" className="border-l border-input py-2">
          <div className="flex h-3.5 min-w-1 gap-0.5" style={{ width: `${(room.reservedHours / max) * 100}%` }}>
            {segments.map(({ type, color, hours }) => (
              <span key={type} className={`${color} last:rounded-r-sm`} style={{ flex: `${hours} 0 0` }} />
            ))}
          </div>
        </div>
      </TooltipTrigger>
      <TooltipContent>
        <ul className="space-y-1">
          {segments.map(({ type, color, hours }) => (
            <li key={type} className="flex items-center gap-2">
              <span className={`size-2 rounded-xs ${color}`} />
              {RESERVATION_TYPE_LABELS[type]}: {formatHours(hours)} h
            </li>
          ))}
        </ul>
      </TooltipContent>
    </Tooltip>
  );
}

export function RoomUsageTable({ rooms }: { rooms: RoomUsage[] }) {
  const sorted = [...rooms].sort((a, b) => b.reservedHours - a.reservedHours || a.classroomName.localeCompare(b.classroomName));
  const max = Math.max(...rooms.map((room) => room.reservedHours), 0);
  const columns = TYPES.filter(({ type, always }) => always || rooms.some((room) => (room.reservedHoursByType[type] ?? 0) > 0));

  return (
    <div className="rounded-xl border">
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Classroom</TableHead>
            <TableHead className="w-2/5 min-w-48">Reserved hours</TableHead>
            {columns.map(({ type, color }) => (
              <TableHead key={type} className="text-right">
                <span className="inline-flex items-center gap-2">
                  <span aria-hidden="true" className={`size-2.5 rounded-xs ${color}`} />
                  {RESERVATION_TYPE_LABELS[type]}
                </span>
              </TableHead>
            ))}
            <TableHead className="text-right">Total</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {sorted.map((room) => (
            <TableRow key={room.classroomId}>
              <TableCell className="font-medium">{room.classroomName}</TableCell>
              <TableCell className="py-1"><UsageBar room={room} max={max} /></TableCell>
              {columns.map(({ type }) => {
                const hours = room.reservedHoursByType[type] ?? 0;
                return <TableCell key={type} className={`text-right tabular-nums ${hours ? "" : "text-muted-foreground"}`}>{formatHours(hours)}</TableCell>;
              })}
              <TableCell className="text-right font-semibold tabular-nums">{formatHours(room.reservedHours)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
