import {
  School,
  ShieldCheck,
  LayoutDashboard,
  Users,
  Zap,
  CalendarDays,
} from "lucide-react";

const FEATURES = [
  {
    title: "Classroom Management",
    description:
      "Create, edit, and organize classrooms across departments. Track capacity, type, and availability at a glance.",
    icon: School,
  },
  {
    title: "Role-Based Access",
    description:
      "Fine-grained permissions for students, teachers, and administrators. Each role sees exactly what they need.",
    icon: ShieldCheck,
  },
  {
    title: "Clean Dashboard",
    description:
      "A minimal, Vercel-inspired interface that puts information first. No bloat, no learning curve.",
    icon: LayoutDashboard,
  },
  {
    title: "Multi-Department",
    description:
      "Organize rooms by department — Computer Science, Physics, Languages, and more. Filter and find in seconds.",
    icon: Users,
  },
  {
    title: "Fast & Modern",
    description:
      "Built with Next.js, React Query, and Spring Boot. Instant UI updates, optimistic mutations, and real-time data.",
    icon: Zap,
  },
  {
    title: "Schedule Ready",
    description:
      "Infrastructure designed for scheduling from day one. Assign rooms to courses, professors, and time slots.",
    icon: CalendarDays,
  },
];

export default function Features() {
  return (
    <section className="border-t border-border/50">
      <div className="mx-auto max-w-6xl px-6 py-24">
        <div className="mb-12 max-w-lg">
          <h2 className="text-display-md">Everything you need</h2>
          <p className="mt-2 text-muted-foreground">
            All the tools to manage a modern campus — designed for simplicity.
          </p>
        </div>
        <div className="grid grid-cols-1 gap-8 sm:grid-cols-2 lg:grid-cols-3">
          {FEATURES.map((feature) => (
            <div key={feature.title} className="flex flex-col gap-3">
              <div className="flex size-10 items-center justify-center rounded-lg bg-muted">
                <feature.icon className="size-5 text-muted-foreground" />
              </div>
              <h3 className="text-sm font-semibold">{feature.title}</h3>
              <p className="text-sm leading-relaxed text-muted-foreground">
                {feature.description}
              </p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
