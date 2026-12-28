import Logo from "@/components/features/Logo";
import React from "react";

export default function AuthLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className="relative flex min-h-screen flex-col bg-background text-foreground">
      {/* Top bar — logo anchored top-left */}
      <header className="absolute top-0 left-0 right-0 flex items-center px-6 py-5">
        <Logo />
      </header>

      {/* Centered form area */}
      <main className="flex flex-1 items-center justify-center px-4 py-24">
        {children}
      </main>

      {/* Footer */}
      <footer className="border-t border-border px-6 py-4">
        <p className="text-center text-xs text-muted-foreground">
          © {new Date().getFullYear()} SmartCampus. All rights reserved.
        </p>
      </footer>
    </div>
  );
}
