import { CampusArcade } from "@/components/features/CampusArcade";
import Logo from "@/components/features/Logo";

export default function AuthLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className="grid min-h-svh bg-background text-foreground lg:grid-cols-2">
      <div className="flex flex-col px-6 py-6 sm:px-10">
        <header>
          <Logo />
        </header>
        <main className="flex flex-1 items-center justify-center py-12">
          {children}
        </main>
        <footer>
          <p className="text-xs text-muted-foreground">
            © {new Date().getFullYear()} SmartCampus. All rights reserved.
          </p>
        </footer>
      </div>
      <aside className="relative m-3 hidden overflow-hidden rounded-[1.5rem] bg-secondary lg:block">
        <CampusArcade arches={3} className="absolute inset-x-0 bottom-0 h-3/5" />
        <p className="text-display-lg relative text-pretty max-w-lg p-12">
          Every room on campus, in one place.
        </p>
      </aside>
    </div>
  );
}
