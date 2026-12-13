"use client";

import React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  Activity,
  Dna,
  GitBranch,
  LayoutDashboard,
  Network,
  ScanSearch,
  Settings,
  X,
} from "lucide-react";

const NAV_ITEMS = [
  { href: "/", label: "Dashboard", icon: LayoutDashboard },
  { href: "/analysis", label: "Repository Analysis", icon: ScanSearch },
  { href: "/architecture", label: "Architecture", icon: Network },
  { href: "/dna", label: "Software DNA", icon: Dna },
  { href: "/impact", label: "Change Impact", icon: GitBranch },
  { href: "/settings", label: "Settings", icon: Settings },
];

interface SidebarProps {
  mobileOpen: boolean;
  onCloseMobile: () => void;
}

export function Sidebar({ mobileOpen, onCloseMobile }: SidebarProps) {
  const pathname = usePathname();

  const navContent = (
    <div className="flex h-full flex-col justify-between bg-[#090c12] px-3 py-4">
      <div>
        <div className="flex items-center justify-between px-2 pb-5">
          <Link href="/" className="flex items-center gap-2.5" onClick={onCloseMobile}>
            <div className="flex h-8 w-8 items-center justify-center rounded-lg border border-cyan-500/30 bg-[#0d1522] text-cyan-400">
              <Activity className="h-4 w-4" />
            </div>
            <div>
              <span className="block text-sm font-semibold tracking-tight text-[#eef2f8]">
                CodeMRI
              </span>
              <span className="block font-mono text-[10px] text-[#667389]">
                SOFTWARE INTELLIGENCE
              </span>
            </div>
          </Link>
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-md p-1 text-[#9aa7bd] hover:bg-[#121822] hover:text-[#eef2f8] lg:hidden"
            aria-label="Close navigation"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="px-2 pb-2">
          <p className="font-mono text-[10px] uppercase tracking-wider text-[#667389]">
            Workspace
          </p>
        </div>

        <nav className="space-y-1">
          {NAV_ITEMS.map((item) => {
            const isActive =
              item.href === "/"
                ? pathname === "/"
                : pathname.startsWith(item.href);
            const Icon = item.icon;
            return (
              <Link
                key={item.href}
                href={item.href}
                onClick={onCloseMobile}
                className={`flex items-center gap-2.5 rounded-lg border px-3 py-2 text-xs font-medium transition-colors duration-150 ${
                  isActive
                    ? "border-blue-500/30 bg-[#111928] text-[#eef2f8]"
                    : "border-transparent text-[#9aa7bd] hover:border-[#1e2636] hover:bg-[#0d1118] hover:text-[#eef2f8]"
                }`}
              >
                <Icon
                  className={`h-4 w-4 ${
                    isActive ? "text-cyan-400" : "text-[#667389]"
                  }`}
                />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>
      </div>

      <div className="rounded-lg border border-[#1e2636] bg-[#0d1118] p-3">
        <p className="font-mono text-[10px] uppercase tracking-wider text-cyan-400">
          Architecture Stack
        </p>
        <p className="mt-1.5 text-[11px] leading-relaxed text-[#9aa7bd]">
          Next.js UI &rarr; Spring Boot API &rarr; FastAPI Engine &rarr; PostgreSQL
        </p>
      </div>
    </div>
  );

  return (
    <>
      <aside className="hidden w-64 shrink-0 border-r border-[#1e2636] lg:block">
        {navContent}
      </aside>

      {mobileOpen ? (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/70"
            onClick={onCloseMobile}
            aria-hidden="true"
          />
          <aside className="relative z-10 w-64 border-r border-[#1e2636]">
            {navContent}
          </aside>
        </div>
      ) : null}
    </>
  );
}
