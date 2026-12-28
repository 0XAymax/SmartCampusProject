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
    title: "Classroom management",
    description:
      "Create, edit, and organize classrooms across departments. Track capacity, type, and availability at a glance.",
    icon: School,
  },
  {
    title: "Role-based access",
    description:
      "Fine-grained permissions for students, teachers, and administrators. Each role sees exactly what they need.",
    icon: ShieldCheck,
  },
  {
    title: "Clean dashboard",
    description:
      "A calm interface that puts information first. No bloat, no learning curve.",
    icon: LayoutDashboard,
  },
  {
    title: "Multi-department",
    description:
      "Organize rooms by department: Computer Science, Physics, Languages, and more. Filter and find in seconds.",
    icon: Users,
  },
  {
    title: "Fast and modern",
    description:
      "Built with Next.js, React Query, and Spring Boot, so updates show up right away.",
    icon: Zap,
  },
  {
    title: "Schedule ready",
    description:
      "Designed for scheduling from day one. Assign rooms to courses, professors, and time slots.",
    icon: CalendarDays,
  },
];

export default function Features() {
  return (
    <section id="features" className="scroll-mt-16 border-t">
      <div className="mx-auto grid max-w-6xl gap-12 px-6 py-20 lg:grid-cols-[1fr_2fr] lg:gap-16 lg:py-28">
        <div className="lg:sticky lg:top-28 lg:self-start">
          <h2 className="text-display-lg">Everything you need</h2>
          <p className="mt-4 max-w-sm leading-relaxed text-muted-foreground">
            All the tools to manage a modern campus, designed for simplicity.
          </p>
        </div>
        <div className="grid gap-x-12 sm:grid-cols-2">
          {FEATURES.map((feature) => (
            <div key={feature.title} className="border-t py-8">
              <feature.icon aria-hidden="true" className="size-6 text-clay" strokeWidth={1.5} />
              <h3 className="mt-5 font-heading text-2xl font-medium tracking-[-0.01em]">{feature.title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-muted-foreground">{feature.description}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
