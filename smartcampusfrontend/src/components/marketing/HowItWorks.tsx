const STEPS = [
  {
    title: "Get an account",
    description:
      "Administrators create accounts for students and teachers, who sign in with a temporary password.",
  },
  {
    title: "Set up your campus",
    description:
      "Administrators add classrooms with department, type, and capacity. Build your campus map in minutes.",
  },
  {
    title: "Manage and schedule",
    description:
      "Browse rooms, check availability, and assign spaces. Everything stays in sync across the team.",
  },
];

export default function HowItWorks() {
  return (
    <section id="how-it-works" className="scroll-mt-16 border-t bg-muted">
      <div className="mx-auto max-w-6xl px-6 py-20 lg:py-28">
        <h2 className="text-display-lg">How it works</h2>
        <p className="mt-4 text-muted-foreground">Get up and running in three simple steps.</p>
        <ol className="mt-14 grid gap-10 lg:grid-cols-3 lg:gap-12">
          {STEPS.map((step, index) => (
            <li key={step.title} className="border-t border-foreground/20 pt-6">
              <span aria-hidden="true" className="font-heading text-5xl leading-none font-medium text-primary">{index + 1}</span>
              <h3 className="mt-6 font-heading text-2xl font-medium tracking-[-0.01em]">{step.title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-muted-foreground">{step.description}</p>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
