"use client";

import React, { useEffect, useState } from "react";
import { Menu } from "lucide-react";
import { fetchHealth } from "@/lib/api";
import { HealthResponse } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";

interface TopBarProps {
  onOpenMobileNav: () => void;
}

export function TopBar({ onOpenMobileNav }: TopBarProps) {
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [offline, setOffline] = useState(false);

  useEffect(() => {
    let active = true;
    fetchHealth()
      .then((data) => {
        if (active) {
          setHealth(data);
          setOffline(false);
        }
      })
      .catch(() => {
        if (active) {
          setOffline(true);
        }
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <header className="flex h-14 items-center justify-between border-b border-[#1e2636] bg-[#090c12] px-4 lg:px-6">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onOpenMobileNav}
          className="rounded-md border border-[#1e2636] bg-[#0d1118] p-1.5 text-[#9aa7bd] hover:text-[#eef2f8] lg:hidden"
          aria-label="Open navigation"
        >
          <Menu className="h-4 w-4" />
        </button>
        <div className="hidden items-center gap-2 sm:flex">
          <span className="font-mono text-xs text-[#667389]">SYSTEM</span>
          <span className="text-xs text-[#2b364d]">/</span>
          <span className="text-xs font-medium text-[#eef2f8]">
            Software Intelligence Workbench
          </span>
        </div>
      </div>

      <div className="flex items-center gap-2">
        {offline ? (
          <Badge variant="danger">
            <span className="h-1.5 w-1.5 rounded-full bg-rose-400" />
            Spring API Offline
          </Badge>
        ) : health ? (
          <>
            <Badge variant={health.database.status === "UP" ? "success" : "warning"}>
              <span
                className={`h-1.5 w-1.5 rounded-full ${
                  health.database.status === "UP" ? "bg-emerald-400" : "bg-amber-400"
                }`}
              />
              API &amp; DB {health.database.status}
            </Badge>
            <Badge
              variant={health.analysisEngine.status === "UP" ? "cyan" : "warning"}
            >
              <span
                className={`h-1.5 w-1.5 rounded-full ${
                  health.analysisEngine.status === "UP"
                    ? "bg-cyan-400"
                    : "bg-amber-400"
                }`}
              />
              Engine {health.analysisEngine.status}
            </Badge>
          </>
        ) : (
          <Badge variant="neutral">Checking Services...</Badge>
        )}
      </div>
    </header>
  );
}
