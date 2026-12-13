import type { Metadata } from "next";
import "./globals.css";
import { AppShell } from "@/components/layout/AppShell";

export const metadata: Metadata = {
  title: "CodeMRI — Intelligent Software Evolution & Change-Impact Analysis",
  description:
    "Unified Software DNA profiling, architecture intelligence, and change-impact analysis workbench.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark">
      <body className="min-h-screen bg-[#07090d] text-[#eef2f8] antialiased">
        <AppShell>{children}</AppShell>
      </body>
    </html>
  );
}
