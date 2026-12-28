import Link from "next/link";
import { Button } from "@/components/ui/button";
import { ArrowRight } from "lucide-react";

export default function CTA() {
  return (
    <section className="border-t border-border/50">
      <div className="mx-auto flex max-w-6xl flex-col items-center gap-6 px-6 py-28 text-center">
        <h2 className="text-display-md">Ready to modernize your campus?</h2>
        <p className="max-w-md text-muted-foreground">
          Join universities already using SmartCampus to streamline classroom
          management and scheduling.
        </p>
        <Button asChild size="lg">
          <Link href="/sign-in">
            Sign in
            <ArrowRight className="size-4" data-icon="inline-end" />
          </Link>
        </Button>
      </div>
    </section>
  );
}
