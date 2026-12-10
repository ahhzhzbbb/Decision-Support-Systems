import type { ButtonHTMLAttributes, ReactNode } from 'react';

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'dangerGhost';
type ButtonSize = 'sm' | 'md';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  children: ReactNode;
}

const VARIANT_CLASSES: Record<ButtonVariant, string> = {
  primary:
    'bg-[#1A73E8] text-white border border-[#1A73E8] hover:bg-[#1765CC] shadow-xs disabled:opacity-50',
  secondary:
    'bg-white text-[#202124] border border-[#DADCE0] hover:bg-[#F1F3F4] disabled:opacity-50',
  ghost:
    'bg-transparent text-[#5F6368] border border-transparent hover:bg-[#F1F3F4] hover:text-[#202124] disabled:opacity-50',
  danger:
    'bg-[#D93025] text-white border border-[#D93025] hover:bg-[#B3261E] shadow-xs disabled:opacity-50',
  dangerGhost:
    'bg-transparent text-[#C5221F] border border-transparent hover:bg-[#FCE8E6] hover:text-[#A50E0E] disabled:opacity-50',
};

const SIZE_CLASSES: Record<ButtonSize, string> = {
  sm: 'h-8 px-2.5 text-xs',
  md: 'h-9 px-3.5 text-sm',
};

export function Button({
  variant = 'secondary',
  size = 'md',
  type = 'button',
  className = '',
  children,
  ...props
}: ButtonProps) {
  return (
    <button
      type={type}
      className={`inline-flex items-center justify-center gap-1.5 rounded-md font-medium transition-colors cursor-pointer disabled:cursor-not-allowed whitespace-nowrap ${VARIANT_CLASSES[variant]} ${SIZE_CLASSES[size]} ${className}`}
      {...props}
    >
      {children}
    </button>
  );
}
