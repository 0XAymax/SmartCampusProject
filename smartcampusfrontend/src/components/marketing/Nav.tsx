import Link from "next/link";
import { Button } from "@/components/ui/button";
import Logo from "../features/Logo";

export default function Nav() {
  return (
    <header className="sticky top-0 z-40 border-b bg-background/90 backdrop-blur-sm">
      <nav aria-label="Main" className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6">
        <Logo />
        <div className="flex items-center gap-1 sm:gap-6">
          <a href="#features" className="hidden text-sm text-muted-foreground transition-colors hover:text-foreground sm:block">
            Features
          </a>
          <a href="#how-it-works" className="hidden text-sm text-muted-foreground transition-colors hover:text-foreground sm:block">
            How it works
          </a>
          <Button asChild>
            <Link href="/sign-in">Sign in</Link>
          </Button>
        </div>
      </nav>
    </header>
  );
}
