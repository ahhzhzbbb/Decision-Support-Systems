interface SkeletonProps {
  rows?: number;
  className?: string;
}

export function Skeleton({ rows = 5, className = '' }: SkeletonProps) {
  return (
    <div className={`rounded-lg border border-[#DADCE0] bg-white p-4 space-y-3 ${className}`}>
      {Array.from({ length: rows }).map((_, index) => (
        <div
          key={index}
          className="h-8 w-full animate-pulse rounded bg-[#F1F3F4]"
        />
      ))}
    </div>
  );
}
