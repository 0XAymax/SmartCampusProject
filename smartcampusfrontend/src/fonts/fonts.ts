import { Geist, Hanken_Grotesk, JetBrains_Mono } from "next/font/google";

export const hankenGrotesk = Hanken_Grotesk({
  weight: ["400","500", "600", "700"],
  subsets: ["latin"],
  display: "swap",
  variable: "--font-hanken-grotesk",
  preload: true,
});

export const jetbrainsMono = JetBrains_Mono({
  weight: ["300", "400", "500", "700"],
  subsets: ["latin"],
  display: "swap",
  variable: "--font-jetbrains-mono",
  preload: true,
});

export const geistSans = Geist({
  weight: ["400", "500", "600", "700"],
  subsets: ["latin"],
  display: "swap",
  variable: "--font-geist-sans",
  preload: true,
});