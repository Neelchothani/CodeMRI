import React from "react";
import { LucideIcon } from "lucide-react";

interface EmptyStateProps {
  icon: LucideIcon;
  title: string;
  description: string;
  action?: React.ReactNode;
}

export function EmptyState({
  icon: Icon,
  title,
  description,
  action,
}: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-[#2b364d] bg-[#0a0e14] px-6 py-10 text-center">
      <div className="flex h-10 w-10 items-center justify-center rounded-lg border border-[#1e2636] bg-[#121822] text-cyan-400">
        <Icon className="h-5 w-5" />
      </div>
      <h3 className="mt-3 text-sm font-medium text-[#eef2f8]">{title}</h3>
      <p className="mt-1 max-w-md text-xs leading-relaxed text-[#9aa7bd]">
        {description}
      </p>
      {action ? <div className="mt-4">{action}</div> : null}
    </div>
  );
}
