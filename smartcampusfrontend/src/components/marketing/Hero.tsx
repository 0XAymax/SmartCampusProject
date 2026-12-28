"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import {
  School,
  Users,
  CalendarCheck,
  ArrowRight,
  CheckCircle2,
} from "lucide-react";

const SCHEDULE_ROWS = [
  { room: "A-101", dept: "Computer Science", type: "Lab", capacity: 40, status: "occupied" },
  { room: "B-203", dept: "Mathematics", type: "Amphi", capacity: 250, status: "available" },
  { room: "C-014", dept: "Physics", type: "Lab", capacity: 30, status: "occupied" },
  { room: "D-110", dept: "Languages", type: "Regular", capacity: 60, status: "available" },
  { room: "E-301", dept: "Engineering", type: "Lab", capacity: 35, status: "maintenance" },
];

function CampusDashboard() {
  const [visibleRows, setVisibleRows] = useState(0);

  useEffect(() => {
    const timers: ReturnType<typeof setTimeout>[] = [];
    function animate() {
      setVisibleRows(0);
      SCHEDULE_ROWS.forEach((_, i) => {
        timers.push(setTimeout(() => setVisibleRows(i + 1), 400 + i * 350));
      });
    }
    animate();
    const loop = setInterval(animate, 6000);
    return () => {
      timers.forEach(clearTimeout);
      clearInterval(loop);
    };
  }, []);

  const statusColor: Record<string, string> = {
    occupied: "bg-amber-500/20 text-amber-400",
    available: "bg-emerald-500/20 text-emerald-400",
    maintenance: "bg-red-500/20 text-red-400",
  };

  return (
    <div className="w-full overflow-hidden rounded-xl border border-border/60 bg-card">
      <div className="flex items-center gap-2 border-b border-border/60 px-4 py-2.5">
        <span className="size-2.5 rounded-full bg-muted-foreground/30" />
        <span className="size-2.5 rounded-full bg-muted-foreground/30" />
        <span className="size-2.5 rounded-full bg-muted-foreground/30" />
        <span className="ml-3 text-xs text-muted-foreground">
          SmartCampus Dashboard
        </span>
      </div>

      <div className="flex items-center gap-6 border-b border-border/60 px-4 py-3">
        <div className="flex items-center gap-2">
          <School className="size-4 text-muted-foreground" />
          <span className="text-sm font-medium">5</span>
          <span className="text-xs text-muted-foreground">Rooms</span>
        </div>
        <div className="flex items-center gap-2">
          <Users className="size-4 text-muted-foreground" />
          <span className="text-sm font-medium">415</span>
          <span className="text-xs text-muted-foreground">Capacity</span>
        </div>
        <div className="flex items-center gap-2">
          <CalendarCheck className="size-4 text-muted-foreground" />
          <span className="text-sm font-medium">2</span>
          <span className="text-xs text-muted-foreground">Available</span>
        </div>
      </div>

      <div className="divide-y divide-border/40">
        <div className="grid grid-cols-[1fr_1fr_0.7fr_0.5fr_0.7fr] gap-2 px-4 py-2 text-xs font-medium text-muted-foreground">
          <span>Room</span>
          <span>Department</span>
          <span>Type</span>
          <span className="text-right">Cap.</span>
          <span className="text-right">Status</span>
        </div>
        {SCHEDULE_ROWS.slice(0, visibleRows).map((row) => (
          <div
            key={row.room}
            className="grid grid-cols-[1fr_1fr_0.7fr_0.5fr_0.7fr] gap-2 px-4 py-2.5 text-sm animate-in fade-in-0 slide-in-from-bottom-1 duration-200"
          >
            <span className="font-medium">{row.room}</span>
            <span className="text-muted-foreground">{row.dept}</span>
            <span className="text-muted-foreground">{row.type}</span>
            <span className="text-right tabular-nums">{row.capacity}</span>
            <span className="flex justify-end">
              <span
                className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${statusColor[row.status]}`}
              >
                {row.status}
              </span>
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}

export default function Hero() {
  return (
    <section className="mx-auto max-w-6xl px-6 py-24 lg:py-32">
      <div className="grid grid-cols-1 items-center gap-16 lg:grid-cols-2">
        <div className="flex flex-col gap-6">
          <Badge variant="outline" className="w-fit gap-1.5 px-3 py-1">
            <CheckCircle2 className="size-3" />
            Open Source Campus Management
          </Badge>
          <h1 className="text-display-xl tracking-tight lg:text-5xl">
            Smart campus.
            <br />
            <span className="text-muted-foreground">Simple management.</span>
          </h1>
          <p className="max-w-md text-base leading-relaxed text-muted-foreground">
            SmartCampus gives universities full control over classrooms,
            schedules, and resources — in one clean dashboard. No complexity, no
            clutter.
          </p>
          <div className="flex items-center gap-3">
            <Button asChild size="lg">
              <Link href="/sign-in">
                Sign in
                <ArrowRight className="size-4" data-icon="inline-end" />
              </Link>
            </Button>
          </div>
        </div>

        <div>
          <CampusDashboard />
        </div>
      </div>
    </section>
  );
}
