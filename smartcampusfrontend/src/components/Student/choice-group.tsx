"use client";

import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

interface ChoiceGroupProps<T extends string | number> {
  label: string;
  options: { value: T; label: string }[];
  value: T | null;
  onChange: (value: T) => void;
  className?: string;
  disabled?: boolean;
}

/** A single choice between a few visible options. */
export function ChoiceGroup<T extends string | number>({ label, options, value, onChange, className, disabled }: ChoiceGroupProps<T>) {
  return <div className="space-y-1.5">
    <p className="text-sm font-medium">{label}</p>
    <div role="group" aria-label={label} className={cn("grid grid-flow-col auto-cols-fr gap-2", className)}>
      {options.map((option) => <Button key={option.value} type="button" variant="outline" disabled={disabled} aria-pressed={value === option.value}
        className="h-10 px-2 aria-pressed:border-primary aria-pressed:bg-clay-muted aria-pressed:text-primary"
        onClick={() => onChange(option.value)}>{option.label}</Button>)}
    </div>
  </div>;
}
