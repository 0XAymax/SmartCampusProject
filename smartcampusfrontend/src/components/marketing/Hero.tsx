import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { CampusArcade } from "@/components/features/CampusArcade";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";

type RoomStatus = "occupied" | "available" | "maintenance";

const ROOMS: { room: string; dept: string; type: string; capacity: number; status: RoomStatus }[] = [
  { room: "A-101", dept: "Computer Science", type: "Lab", capacity: 40, status: "occupied" },
  { room: "B-203", dept: "Mathematics", type: "Amphi", capacity: 250, status: "available" },
  { room: "C-014", dept: "Physics", type: "Lab", capacity: 30, status: "occupied" },
  { room: "D-110", dept: "Languages", type: "Regular", capacity: 60, status: "available" },
  { room: "E-301", dept: "Engineering", type: "Lab", capacity: 35, status: "maintenance" },
];

const STATUS: Record<RoomStatus, { label: string; variant: "warning" | "success" | "destructive" }> = {
  occupied: { label: "Occupied", variant: "warning" },
  available: { label: "Available", variant: "success" },
  maintenance: { label: "Maintenance", variant: "destructive" },
};

function RoomsPreview() {
  return (
    <div className="overflow-hidden rounded-2xl border bg-card shadow-elevation-5">
      <div className="flex items-baseline justify-between gap-4 border-b px-5 py-4">
        <p className="font-heading text-xl font-medium">Rooms today</p>
        <p className="text-xs text-muted-foreground">Sample data</p>
      </div>
      <ul className="divide-y">
        {ROOMS.map((row, index) => (
          <li
            key={row.room}
            style={{ animationDelay: `${250 + index * 90}ms` }}
            className="grid animate-in grid-cols-[3.5rem_1fr_auto] items-center gap-3 px-5 py-3 text-sm fill-mode-both fade-in-0 slide-in-from-bottom-2 duration-500"
          >
            <span className="font-medium tabular-nums">{row.room}</span>
            <span className="min-w-0">
              <span className="block truncate">{row.dept}</span>
              <span className="block text-xs text-muted-foreground">
                {row.type} · {row.capacity} seats
              </span>
            </span>
            <Badge variant={STATUS[row.status].variant}>{STATUS[row.status].label}</Badge>
          </li>
        ))}
      </ul>
    </div>
  );
}

export default function Hero() {
  return (
    <section className="mx-auto max-w-6xl px-6 pt-16 pb-20 lg:pt-24 lg:pb-28">
      <div className="grid items-end gap-x-16 gap-y-8 lg:grid-cols-[2fr_1fr]">
        <h1 className="text-display-xl">
          Smart campus.
          <br />
          Simple management.
        </h1>
        <div className="flex flex-col items-start gap-6 lg:pb-2">
          <p className="text-lg leading-relaxed text-muted-foreground">
            SmartCampus gives universities full control over classrooms,
            schedules, and resources, all in one clear dashboard.
          </p>
          <Button asChild size="lg">
            <Link href="/sign-in">
              Sign in
              <ArrowRight data-icon="inline-end" />
            </Link>
          </Button>
        </div>
      </div>

      <div className="relative mt-14 overflow-hidden rounded-[1.5rem] bg-secondary lg:mt-18">
        <CampusArcade className="absolute inset-0" />
        <div className="relative p-4 py-10 sm:p-14">
          <div className="max-w-md">
            <RoomsPreview />
          </div>
        </div>
      </div>
    </section>
  );
}
