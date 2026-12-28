import type { Metadata } from "next";
import { hankenGrotesk, jetbrainsMono, newsreader } from "@/fonts/fonts";
import "./globals.css";
import { Toaster } from "@/components/ui/sonner";
import { QueryProvider } from "@/lib/query/provider";
import { TooltipProvider } from "@/components/ui/tooltip";

export const metadata: Metadata = {
  title: "SmartCampus",
  description: "Classrooms, reservations and campus resources in one place.",
  icons: {
    icon: "/favicon.png",
    shortcut: "/favicon.png",
    apple: "/favicon.png",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className={`${hankenGrotesk.variable} ${newsreader.variable} ${jetbrainsMono.variable}`}>
      <body className="h-full font-sans antialiased">
        <TooltipProvider>
          <QueryProvider>{children}</QueryProvider>
          <Toaster />
        </TooltipProvider>
      </body>
    </html>
  );
}
