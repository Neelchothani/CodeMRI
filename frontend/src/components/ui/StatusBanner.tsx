import React from "react";
import { AlertCircle, CheckCircle2, Info } from "lucide-react";

interface StatusBannerProps {
  tone: "info" | "success" | "warning" | "error";
  title: string;
  message: string;
}

const TONE_MAP = {
  info: {
    container: "border-cyan-500/30 bg-cyan-500/5 text-cyan-100",
    iconColor: "text-cyan-400",
    Icon: Info,
  },
  success: {
    container: "border-emerald-500/30 bg-emerald-500/5 text-emerald-100",
    iconColor: "text-emerald-400",
    Icon: CheckCircle2,
  },
  warning: {
    container: "border-amber-500/30 bg-amber-500/5 text-amber-100",
    iconColor: "text-amber-400",
    Icon: AlertCircle,
  },
  error: {
    container: "border-rose-500/30 bg-rose-500/5 text-rose-100",
    iconColor: "text-rose-400",
    Icon: AlertCircle,
  },
};

export function StatusBanner({ tone, title, message }: StatusBannerProps) {
  const { container, iconColor, Icon } = TONE_MAP[tone];
  return (
    <div className={`flex items-start gap-3 rounded-lg border px-4 py-3 ${container}`}>
      <Icon className={`mt-0.5 h-4 w-4 shrink-0 ${iconColor}`} />
      <div className="text-xs leading-relaxed">
        <p className="font-semibold">{title}</p>
        <p className="mt-0.5 opacity-90">{message}</p>
      </div>
    </div>
  );
}
