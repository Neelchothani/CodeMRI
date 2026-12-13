"use client";

import React, { useCallback, useEffect, useState } from "react";
import { RefreshCw, Server, Sliders } from "lucide-react";
import { API_BASE_URL, fetchHealth } from "@/lib/api";
import { HealthResponse } from "@/lib/types";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { StatusBanner } from "@/components/ui/StatusBanner";

export default function SettingsPage() {
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const checkConnectivity = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchHealth();
      setHealth(data);
    } catch (err) {
      setHealth(null);
      setError(
        err instanceof Error ? err.message : "Unable to connect to Spring Boot API."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    checkConnectivity();
  }, [checkConnectivity]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-[#eef2f8]">
          Settings
        </h1>
        <p className="mt-1 text-sm text-[#9aa7bd]">
          Environment configuration, service connectivity diagnostics, and
          workspace preferences.
        </p>
      </div>

      <Card>
        <CardHeader
          title="Service Connectivity Diagnostics"
          description="Live health status across the Spring Boot backend, PostgreSQL database, and Python FastAPI analysis engine."
          action={
            <Button
              variant="secondary"
              size="sm"
              onClick={checkConnectivity}
              disabled={loading}
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`}
              />
              Test Connections
            </Button>
          }
        />
        <CardContent className="space-y-4">
          {error ? (
            <StatusBanner
              tone="error"
              title="Backend Health Check Failed"
              message={error}
            />
          ) : null}

          <div className="grid gap-3 sm:grid-cols-3">
            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-4">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                Spring Boot API
              </p>
              <div className="mt-2 flex items-center justify-between">
                <span className="font-mono text-xs text-[#eef2f8]">
                  {API_BASE_URL}
                </span>
                <Badge variant={health ? "success" : "danger"}>
                  {health ? health.status : "OFFLINE"}
                </Badge>
              </div>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-4">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                PostgreSQL Database
              </p>
              <div className="mt-2 flex items-center justify-between">
                <span className="text-xs text-[#eef2f8]">
                  {health?.database.provider ?? "PostgreSQL"}
                </span>
                <Badge
                  variant={
                    health?.database.status === "UP" ? "success" : "warning"
                  }
                >
                  {health?.database.status ?? "UNKNOWN"}
                </Badge>
              </div>
            </div>

            <div className="rounded-lg border border-[#1e2636] bg-[#0a0e14] p-4">
              <p className="font-mono text-[10px] uppercase text-[#667389]">
                Python Analysis Engine
              </p>
              <div className="mt-2 flex items-center justify-between">
                <span className="truncate font-mono text-xs text-[#eef2f8]">
                  {health?.analysisEngine.url ?? "http://localhost:8000"}
                </span>
                <Badge
                  variant={
                    health?.analysisEngine.status === "UP" ? "cyan" : "warning"
                  }
                >
                  {health?.analysisEngine.status ?? "UNKNOWN"}
                </Badge>
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

      <div className="grid gap-6 md:grid-cols-2">
        <Card>
          <CardHeader
            title="Frontend Configuration"
            description="Environment variables injected at build/runtime."
          />
          <CardContent className="space-y-3">
            <div className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5">
              <span className="flex items-center gap-2 font-mono text-xs text-[#9aa7bd]">
                <Server className="h-3.5 w-3.5 text-cyan-400" />
                NEXT_PUBLIC_API_BASE_URL
              </span>
              <span className="font-mono text-xs text-[#eef2f8]">
                {API_BASE_URL}
              </span>
            </div>
            <div className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5">
              <span className="flex items-center gap-2 font-mono text-xs text-[#9aa7bd]">
                <Sliders className="h-3.5 w-3.5 text-blue-400" />
                Theme Mode
              </span>
              <Badge variant="blue">Dark (Near-Black)</Badge>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader
            title="Analysis Preferences"
            description="Pipeline options to be unlocked in Phase 1+."
          />
          <CardContent className="space-y-2.5 text-xs text-[#9aa7bd]">
            <div className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5">
              <span>Default Clone Depth</span>
              <Badge variant="neutral">Full History (Phase 1)</Badge>
            </div>
            <div className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5">
              <span>AST Language Grammars</span>
              <Badge variant="neutral">Tree-sitter (Phase 1)</Badge>
            </div>
            <div className="flex items-center justify-between rounded-lg border border-[#1e2636] bg-[#0a0e14] px-3.5 py-2.5">
              <span>Impact Prediction Threshold</span>
              <Badge variant="neutral">Scikit-learn (Phase 4)</Badge>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
