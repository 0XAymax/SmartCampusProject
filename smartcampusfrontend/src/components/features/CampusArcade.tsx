import { cn } from "@/lib/utils";

const WIDTH = 1152;
const HEIGHT = 540;
const GROUND = 22;
const ARCH_WIDTH = 190;
const ARCH_GAP = 30;
const SPRING = 250;
const FIRST_ARCH = 50;

/** Horseshoe arch outline, narrowed by `inset` on each side. */
function archPath(x: number, inset: number) {
  const left = x + inset;
  const right = x + ARCH_WIDTH - inset;
  const radius = (right - left) / 2 + ARCH_WIDTH * 0.03;
  const base = HEIGHT - GROUND;
  return `M${left} ${base}V${SPRING}A${radius} ${radius} 0 1 1 ${right} ${SPRING}V${base}Z`;
}

/** Decorative campus colonnade. Colours come from the theme tokens. */
export function CampusArcade({ className, arches = 5 }: { className?: string; arches?: number }) {
  const span = FIRST_ARCH * 2 + arches * ARCH_WIDTH + (arches - 1) * ARCH_GAP;
  const width = arches === 5 ? WIDTH : span;
  // Rises behind the second arch from the right.
  const sunX = FIRST_ARCH + (arches - 2) * (ARCH_WIDTH + ARCH_GAP) + 125;

  return (
    <svg
      viewBox={`0 0 ${width} ${HEIGHT}`}
      preserveAspectRatio="xMaxYMax slice"
      aria-hidden="true"
      className={cn("block size-full", className)}
    >
      <circle cx={sunX} cy={158} r={80} fill="var(--clay)" />
      {Array.from({ length: arches }, (_, index) => {
        const x = FIRST_ARCH + index * (ARCH_WIDTH + ARCH_GAP);
        return (
          <g key={x}>
            <path d={archPath(x, 0)} fill="var(--card)" />
            <path d={archPath(x, ARCH_WIDTH * 0.1)} fill="var(--clay-muted)" />
            <path
              d={archPath(x, ARCH_WIDTH * 0.22)}
              fill={index % 2 === 0 ? "var(--foreground)" : "color-mix(in oklab, var(--foreground), var(--card) 13%)"}
            />
          </g>
        );
      })}
      <rect y={HEIGHT - GROUND} width={width} height={GROUND} fill="var(--foreground)" />
    </svg>
  );
}
