export interface TabItem<T extends string> {
  key: T;
  label: string;
  count?: number;
}

interface TabsProps<T extends string> {
  items: readonly TabItem<T>[];
  activeKey: T;
  onChange: (key: T) => void;
}

export function Tabs<T extends string>({ items, activeKey, onChange }: TabsProps<T>) {
  return (
    <div className="mb-5 flex flex-wrap gap-1 border-b border-[#DADCE0]">
      {items.map((item) => {
        const isActive = item.key === activeKey;
        return (
          <button
            key={item.key}
            type="button"
            onClick={() => onChange(item.key)}
            className={`relative px-4 py-2.5 text-sm font-medium transition-colors cursor-pointer ${
              isActive
                ? 'text-[#1A73E8]'
                : 'text-[#5F6368] hover:text-[#202124]'
            }`}
          >
            <span>{item.label}</span>
            {item.count !== undefined && (
              <span className="ml-1.5 text-xs text-[#5F6368]">({item.count})</span>
            )}
            {isActive && (
              <span className="absolute inset-x-0 bottom-0 h-0.5 bg-[#1A73E8]" />
            )}
          </button>
        );
      })}
    </div>
  );
}
