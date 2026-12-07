import type { BarometerPeriod, EtfBarometerViewGroup, EtfBarometerViewItem } from "@/src/entities/barometer/model";
import { StateMessage } from "@/src/shared/ui/StateMessage";
import { formatCurrency, formatDateTime, formatNumber } from "@/src/shared/lib/format";

function revealTicker(row: HTMLDivElement | null) {
  row?.scrollIntoView({ block: "center", inline: "nearest" });
}

export function BarometerGroups({
  period,
  groups,
  highlightedTicker,
  dailyDateColumns,
  realtimeSnapshotAt,
}: {
  period: BarometerPeriod;
  groups: EtfBarometerViewGroup[];
  highlightedTicker?: string;
  dailyDateColumns: string[];
  realtimeSnapshotAt: string | null;
}) {
  return (
    <div className="flex flex-col gap-4">
      {groups.map((group) => (
        <section key={group.categoryId} className="bg-[#141414] border border-[#2a2a2a] rounded-lg overflow-hidden">
          <div className="flex items-center justify-between px-4 py-3 border-b border-[#2a2a2a]">
            <div>
              <p className="text-sm font-semibold text-white">{group.categoryName}</p>
              <p className="text-xs text-gray-500 mt-0.5">{group.itemLabel}</p>
            </div>
            <span className="rounded-md border border-[#2a2a2a] px-2 py-1 text-xs text-gray-400">
              {group.items.length}개
            </span>
          </div>
          <BarometerHeader period={period} dailyDateColumns={dailyDateColumns} />
          {group.items.length === 0 && <StateMessage message="카테고리에 활성 ETF가 없습니다." />}
          {group.items.map((item) => {
            const highlighted = item.ticker.trim().toUpperCase() === highlightedTicker;
            return (
              <div key={item.etfId} ref={highlighted ? revealTicker : undefined}
                aria-current={highlighted || undefined}
                className={`border-b border-[#202020] last:border-b-0 ${highlighted ? "bg-emerald-400/15 shadow-[inset_3px_0_#4ade80]" : ""}`}>
                <BarometerRow period={period} item={item} dailyDateColumns={dailyDateColumns} realtimeSnapshotAt={realtimeSnapshotAt} />
              </div>
            );
          })}
        </section>
      ))}
    </div>
  );
}

function BarometerHeader({
  period,
  dailyDateColumns,
}: {
  period: BarometerPeriod;
  dailyDateColumns: string[];
}) {
  if (period === "DAILY") {
    return (
      <div
        className="grid items-center gap-3 px-4 py-3 border-b border-[#202020] text-[11px] font-semibold text-gray-500 uppercase"
        style={{ gridTemplateColumns: dailyGridTemplate(dailyDateColumns.length) }}
      >
        <span>티커</span>
        {dailyDateColumns.map((date) => (
          <span key={date} className="text-center">{formatShortDate(date)}</span>
        ))}
      </div>
    );
  }

  const labels = period === "REALTIME"
    ? ["티커", "이름", "현재가", "이전 수집 대비 등락률", "수집 일시", "상태"]
    : ["티커", "이름", "주초 종가", "최근 종가", "등락률"];

  return (
    <div className={`grid ${resolveRowGridClass(period)} px-4 py-3 border-b border-[#202020] text-[11px] font-semibold text-gray-500 uppercase`}>
      {labels.map((label) => (
        <span key={label} className={period === "REALTIME" && label === "수집 일시" ? "text-center" : undefined}>
          {label}
        </span>
      ))}
    </div>
  );
}

function BarometerRow({
  period,
  item,
  dailyDateColumns,
  realtimeSnapshotAt,
}: {
  period: BarometerPeriod;
  item: EtfBarometerViewItem;
  dailyDateColumns: string[];
  realtimeSnapshotAt: string | null;
}) {
  if (period === "REALTIME") {
    return (
      <RowShell period={period} item={item}>
        <ValueText value={formatCurrency(item.price)} unavailable={item.price == null} />
        <ChangeText value={item.changeRate} />
        <CenteredValueText value={formatDateTime(realtimeSnapshotAt)} unavailable={realtimeSnapshotAt == null} />
        <StatusText item={item} />
      </RowShell>
    );
  }

  if (period === "DAILY") {
    return (
      <DailyMatrixRow item={item} dailyDateColumns={dailyDateColumns} />
    );
  }

  return (
    <RowShell period={period} item={item}>
      <ValueText value={formatCurrency(item.basePrice)} unavailable={item.basePrice == null} />
      <ValueText value={formatCurrency(item.price)} unavailable={item.price == null} />
      <ChangeText value={item.changeRate} />
    </RowShell>
  );
}

function resolveRowGridClass(period: BarometerPeriod) {
  return period === "REALTIME"
    ? "grid-cols-[90px_1fr_130px_130px_170px_100px]"
    : "grid-cols-[90px_1fr_130px_130px_130px]";
}

function RowShell({
  period,
  item,
  children,
}: {
  period: BarometerPeriod;
  item: EtfBarometerViewItem;
  children: React.ReactNode;
}) {
  return (
    <div className={`grid ${resolveRowGridClass(period)} items-center px-4 py-3 text-sm`}>
      <span className="font-semibold text-[#4ade80]">{item.ticker}</span>
      <span className="text-white truncate">{item.name}</span>
      {children}
    </div>
  );
}

function DailyMatrixRow({
  item,
  dailyDateColumns,
}: {
  item: EtfBarometerViewItem;
  dailyDateColumns: string[];
}) {
  const dailyValuesByDate = new Map((item.dailyChanges ?? []).map((change) => [change.tradeDate, change]));

  return (
    <div
      className="grid items-center gap-3 px-4 py-3 text-sm"
      style={{ gridTemplateColumns: dailyGridTemplate(dailyDateColumns.length) }}
    >
      <div className="group relative min-w-0 cursor-help">
        <div className="w-fit">
          <p className="cursor-help font-semibold text-[#4ade80]">{item.ticker}</p>
        </div>
        <div className="pointer-events-none absolute bottom-full left-0 z-20 mb-1 hidden w-max max-w-72 rounded-md border border-[#2a2a2a] bg-[#101010] px-2.5 py-1.5 text-xs leading-5 text-gray-200 shadow-xl shadow-black/40 group-hover:block">
          {item.name}
        </div>
      </div>
      {dailyDateColumns.map((date) => {
        const dailyValue = dailyValuesByDate.get(date);
        return (
          <div key={date} className="text-center">
            <DailyPriceText
              closePrice={dailyValue?.closePrice ?? null}
              changeRate={dailyValue?.changeRate ?? null}
            />
          </div>
        );
      })}
    </div>
  );
}

function DailyPriceText({
  closePrice,
  changeRate,
}: {
  closePrice: number | null;
  changeRate: number | null;
}) {
  if (closePrice == null) {
    return <span className="text-gray-600">-</span>;
  }
  if (changeRate == null) {
    return <span className="text-gray-400">{formatCurrency(closePrice)}</span>;
  }

  const positive = changeRate >= 0;
  return (
    <span className="inline-flex items-baseline justify-center gap-1 whitespace-nowrap">
      <span className="text-gray-300">{formatCurrency(closePrice)}</span>
      <span className={positive ? "text-[#4ade80]" : "text-red-400"}>
        ({positive ? "+" : ""}{formatNumber(changeRate)}%)
      </span>
    </span>
  );
}

function ValueText({ value, unavailable }: { value: string; unavailable: boolean }) {
  return <span className={unavailable ? "text-gray-600" : "text-gray-400"}>{value}</span>;
}

function CenteredValueText({ value, unavailable }: { value: string; unavailable: boolean }) {
  return <span className={`text-center ${unavailable ? "text-gray-600" : "text-gray-400"}`}>{value}</span>;
}

function ChangeText({ value }: { value: number | null }) {
  if (value == null) {
    return <span className="text-gray-600">-</span>;
  }
  const positive = value >= 0;
  return (
    <span className={positive ? "text-[#4ade80]" : "text-red-400"}>
      {positive ? "+" : ""}{formatNumber(value)}%
    </span>
  );
}

function StatusText({ item }: { item: EtfBarometerViewItem }) {
  if (item.status === "READY" || item.status === "SUCCESS") {
    return <span className="text-xs text-gray-400">완료</span>;
  }
  return <span className="text-xs text-gray-500">{item.message ?? item.status}</span>;
}

function formatShortDate(value: string): string {
  const [, month, day] = value.split("-");
  return month && day ? `${month}/${day}` : value;
}

function dailyGridTemplate(dateCount: number): string {
  return `110px repeat(${Math.max(dateCount, 1)}, minmax(78px, 1fr))`;
}
