import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";

export default function CTA() {
  return (
    <section className="bg-foreground text-background">
      <div className="mx-auto flex max-w-6xl flex-col gap-10 px-6 py-20 lg:flex-row lg:items-end lg:justify-between lg:py-28">
        <div>
          <h2 className="text-display-lg max-w-xl">Ready to modernize your campus?</h2>
          <p className="mt-4 max-w-md leading-relaxed text-background/70">
            Streamline classroom management and scheduling with SmartCampus.
          </p>
        </div>
        <Button asChild size="lg" variant="secondary" className="self-start lg:self-auto">
          <Link href="/sign-in">
            Sign in
            <ArrowRight data-icon="inline-end" />
          </Link>
        </Button>
      </div>
    </section>
  );
}
