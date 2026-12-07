interface IndexCardProps {
  name: string;
  value: string;
  change?: string;
  isPositive?: boolean;
  caption?: string;
  unavailable?: boolean;
}

export default function IndexCard({
  name,
  value,
  change,
  isPositive = true,
  caption,
  unavailable = false,
}: IndexCardProps) {
  return (
    <div className="bg-[#141414] border border-[#2a2a2a] rounded-lg p-4 flex flex-col gap-2">
      <p className="text-xs text-gray-500 font-medium">{name}</p>
      <p className={`text-2xl font-bold tracking-tight ${unavailable ? "text-gray-600" : "text-white"}`}>
        {value}
      </p>
      {change && (
        <p className={`text-sm font-medium ${isPositive ? "text-[#4ade80]" : "text-red-400"}`}>
          {isPositive ? "▲" : "▼"} {change}
        </p>
      )}
      {caption && <p className="text-[11px] text-gray-600">{caption}</p>}
    </div>
  );
}
