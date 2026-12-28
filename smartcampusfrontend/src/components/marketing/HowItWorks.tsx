const STEPS = [
  {
    number: "01",
    title: "Get an account",
    description:
      "Administrators create accounts for students and teachers, who sign in with a temporary password.",
  },
  {
    number: "02",
    title: "Set up your campus",
    description:
      "Administrators add classrooms with department, type, and capacity. Build your campus map in minutes.",
  },
  {
    number: "03",
    title: "Manage & schedule",
    description:
      "Browse rooms, check availability, and assign spaces. Everything stays in sync across the team.",
  },
];

export default function HowItWorks() {
  return (
    <section className="border-t border-border/50">
      <div className="mx-auto max-w-6xl px-6 py-24">
        <div className="mb-12 max-w-lg">
          <h2 className="text-display-md">How it works</h2>
          <p className="mt-2 text-muted-foreground">
            Get up and running in three simple steps.
          </p>
        </div>
        <div className="grid grid-cols-1 divide-y divide-border/50 lg:grid-cols-3 lg:divide-x lg:divide-y-0">
          {STEPS.map((step) => (
            <div
              key={step.number}
              className="flex flex-col gap-4 py-10 first:pt-0 last:pb-0 lg:px-10 lg:py-0 first:lg:pl-0 last:lg:pr-0"
            >
              <span className="font-mono text-sm text-muted-foreground">
                {step.number}
              </span>
              <h3 className="text-base font-semibold">{step.title}</h3>
              <p className="text-sm leading-relaxed text-muted-foreground">
                {step.description}
              </p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
