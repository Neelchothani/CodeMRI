import React from "react";

interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "primary" | "secondary" | "ghost";
  size?: "sm" | "md";
}

const VARIANT_STYLES: Record<NonNullable<ButtonProps["variant"]>, string> = {
  primary:
    "border border-blue-500/50 bg-blue-600 text-white hover:bg-blue-500 disabled:bg-blue-600/40 disabled:text-white/60",
  secondary:
    "border border-[#2b364d] bg-[#121822] text-[#eef2f8] hover:border-[#3b4b6b] hover:bg-[#172030] disabled:opacity-50",
  ghost:
    "border border-transparent bg-transparent text-[#9aa7bd] hover:bg-[#121822] hover:text-[#eef2f8] disabled:opacity-50",
};

const SIZE_STYLES: Record<NonNullable<ButtonProps["size"]>, string> = {
  sm: "px-3 py-1.5 text-xs",
  md: "px-4 py-2 text-sm",
};

export function Button({
  children,
  variant = "primary",
  size = "md",
  className = "",
  ...props
}: ButtonProps) {
  return (
    <button
      className={`inline-flex items-center justify-center gap-2 rounded-lg font-medium transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-cyan-500/40 disabled:cursor-not-allowed ${VARIANT_STYLES[variant]} ${SIZE_STYLES[size]} ${className}`}
      {...props}
    >
      {children}
    </button>
  );
}
