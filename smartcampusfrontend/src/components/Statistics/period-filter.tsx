"use client";

import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import type { Period } from "@/lib/statistics/period";

const PRESETS = [
  { days: 7, label: "7 days" },
  { days: 30, label: "30 days" },
  { days: 90, label: "90 days" },
  { days: 365, label: "12 months" },
];

interface PeriodFilterProps {
  /** Null while custom dates are used. */
  preset: number | null;
  period: Period;
  error: string | null;
  onPreset: (days: number) => void;
  onPeriod: (period: Period) => void;
}

export function PeriodFilter({ preset, period, error, onPreset, onPeriod }: PeriodFilterProps) {
  return (
    <div className="space-y-2">
      <div className="flex flex-wrap items-center gap-x-5 gap-y-3">
        <div role="group" aria-label="Period" className="flex gap-0.5 rounded-lg bg-secondary p-1">
          {PRESETS.map(({ days, label }) => (
            <Button
              key={days}
              type="button"
              variant="ghost"
              size="sm"
              aria-pressed={preset === days}
              className="px-3 text-muted-foreground aria-pressed:bg-card aria-pressed:text-foreground aria-pressed:shadow-xs"
              onClick={() => onPreset(days)}
            >
              {label}
            </Button>
          ))}
        </div>
        <div className="flex items-center gap-2">
          <Label htmlFor="statistics-from" className="w-9 font-normal text-muted-foreground sm:w-auto">From</Label>
          <Input id="statistics-from" type="date" className="w-38" value={period.from} aria-invalid={!!error}
            onChange={(event) => onPeriod({ ...period, from: event.target.value })} />
        </div>
        <div className="flex items-center gap-2">
          <Label htmlFor="statistics-to" className="w-9 font-normal text-muted-foreground sm:w-auto">To</Label>
          <Input id="statistics-to" type="date" className="w-38" value={period.to} aria-invalid={!!error}
            onChange={(event) => onPeriod({ ...period, to: event.target.value })} />
        </div>
      </div>
      {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
    </div>
  );
}
