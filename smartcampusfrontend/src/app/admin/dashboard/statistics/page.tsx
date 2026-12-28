"use client";

import { useState } from "react";
import { CalendarCheck, ChartColumn, Clock, Download, School } from "lucide-react";
import { DAY_LABELS, formatHour, formatHours, formatSlot } from "@/components/Statistics/format";
import { PeriodFilter } from "@/components/Statistics/period-filter";
import { RoomUsageTable } from "@/components/Statistics/room-usage-table";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { useCurrentTime } from "@/hooks/use-current-time";
import { useExportRoomStatistics, useRoomStatistics } from "@/hooks/use-statistics";
import { campusToday, lastDays, periodError, type Period } from "@/lib/statistics/period";
import type { UsageReport } from "@/services/statistics.service";

function StatisticsReport({ report }: { report: UsageReport }) {
  const total = report.rooms.reduce((sum, room) => sum + room.reservedHours, 0);
  const used = report.rooms.filter((room) => room.reservedHours > 0).length;
  const unused = report.rooms.length - used;
  const busiest = report.busiestHours[0];

  const highlights = [
    { label: "Reserved hours", icon: CalendarCheck, value: formatHours(total), unit: "h", note: `Across all ${report.rooms.length} classrooms` },
    { label: "Classrooms used", icon: School, value: used, unit: `of ${report.rooms.length}`, note: unused ? `${unused} never reserved in this period` : "Every classroom was reserved" },
    { label: "Busiest hour", icon: Clock, value: busiest ? `${DAY_LABELS[busiest.dayOfWeek].slice(0, 3)} ${formatHour(busiest.hour)}` : "–", unit: "", note: busiest ? `${formatHours(busiest.reservedHours)} h reserved, all classrooms together` : "No reserved hours in this period" },
  ];

  return <>
    <div className="grid gap-4 md:grid-cols-3">
      {highlights.map(({ label, icon: Icon, value, unit, note }) => <Card key={label} size="sm"><CardContent>
        <div className="flex items-start justify-between gap-3"><p className="text-muted-foreground">{label}</p><Icon aria-hidden="true" className="size-5 text-clay" strokeWidth={1.5} /></div>
        <p className="mt-2 font-heading text-4xl leading-none font-medium tabular-nums">{value}{unit && <span className="ml-1.5 text-xl text-muted-foreground">{unit}</span>}</p>
        <p className="mt-3 text-xs text-muted-foreground">{note}</p>
      </CardContent></Card>)}
    </div>

    <section className="space-y-4" aria-labelledby="usage-by-room">
      <div><h3 id="usage-by-room" className="font-heading text-xl font-medium">Reserved hours by classroom</h3><p className="mt-1 text-sm text-muted-foreground">Split by type of reservation. Values are in hours.</p></div>
      <RoomUsageTable rooms={report.rooms} />
    </section>

    <div className="grid items-start gap-5 lg:grid-cols-5">
      <Card className="lg:col-span-3"><CardHeader><CardTitle>Busiest hours</CardTitle><CardDescription>The weekday hours with the most reserved time, all classrooms together.</CardDescription></CardHeader><CardContent>
        {report.busiestHours.length === 0 ? <p className="text-muted-foreground">No reserved hours in this period.</p> : <ol className="space-y-3">
          {report.busiestHours.map((slot) => <li key={`${slot.dayOfWeek}-${slot.hour}`} className="grid grid-cols-[1fr_auto] items-center gap-x-4 gap-y-1.5 sm:grid-cols-[11rem_1fr_3.5rem]">
            <span>{DAY_LABELS[slot.dayOfWeek]} <span className="text-muted-foreground tabular-nums">{formatSlot(slot)}</span></span>
            <span aria-hidden="true" className="order-last col-span-2 border-l border-input sm:order-none sm:col-span-1"><span className="block h-3 rounded-r-sm bg-muted-foreground" style={{ width: `${(slot.reservedHours / busiest.reservedHours) * 100}%` }} /></span>
            <span className="text-right tabular-nums">{formatHours(slot.reservedHours)} h</span>
          </li>)}
        </ol>}
      </CardContent></Card>
      <Card className="lg:col-span-2"><CardHeader><CardTitle>Least used classrooms</CardTitle><CardDescription>The classrooms with the fewest reserved hours.</CardDescription></CardHeader><CardContent>
        <ul className="divide-y">{report.leastUsedRooms.map((room) => <li key={room.classroomId} className="flex min-h-12 items-center justify-between gap-3">
          <span className="min-w-0 font-medium break-words">{room.classroomName}</span>
          {room.reservedHours > 0 ? <span className="tabular-nums">{formatHours(room.reservedHours)} h</span> : <Badge variant="warning">Never reserved</Badge>}
        </li>)}</ul>
      </CardContent></Card>
    </div>
  </>;
}

export default function StatisticsPage() {
  const now = useCurrentTime();
  const [preset, setPreset] = useState<number | null>(30);
  const [custom, setCustom] = useState<Period>({ from: "", to: "" });
  // The clock starts after hydration, so there is no period during the first render.
  const period = preset === null ? custom : now ? lastDays(preset, campusToday(now)) : null;
  const error = period && periodError(period);
  const validPeriod = error ? null : period;
  const report = useRoomStatistics(validPeriod);
  const exportCsv = useExportRoomStatistics();

  return <div className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-start justify-between gap-4">
      <div><h2 className="text-display-sm">Statistics</h2><p className="mt-1 text-sm text-muted-foreground">How classrooms are used, based on approved reservations.</p></div>
      <Button variant="outline" disabled={!validPeriod || exportCsv.isPending} onClick={() => validPeriod && exportCsv.mutate(validPeriod)}><Download /> {exportCsv.isPending ? "Exporting…" : "Export CSV"}</Button>
    </div>
    <PeriodFilter preset={preset} period={period ?? custom} error={error} onPreset={setPreset} onPeriod={(next) => { setCustom(next); setPreset(null); }} />

    {error ? null
      : report.isError ? <div role="alert" className="flex flex-wrap items-center gap-3 rounded-xl border border-destructive/30 p-4 text-sm"><span>Could not load statistics.</span><Button variant="outline" size="sm" onClick={() => report.refetch()} disabled={report.isFetching}>Try again</Button></div>
      : !report.data ? <div role="status" aria-label="Loading statistics" className="space-y-4"><div className="grid gap-4 md:grid-cols-3">{Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className="h-32 rounded-xl" />)}</div><Skeleton className="h-80 rounded-xl" /></div>
      : report.data.rooms.length === 0 ? <div className="flex flex-col items-center rounded-xl border border-dashed py-16 text-center"><ChartColumn className="mb-3 size-6 text-muted-foreground" /><p className="text-sm font-medium">No classrooms yet</p><p className="mt-1 text-xs text-muted-foreground">Statistics appear once classrooms have been added.</p></div>
      : <div aria-busy={report.isPlaceholderData} className={`flex flex-col gap-6 transition-opacity ${report.isPlaceholderData ? "opacity-60" : ""}`}><StatisticsReport report={report.data} /></div>}
  </div>;
}
