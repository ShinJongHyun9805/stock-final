import { ChevronRight } from "lucide-react";
import { useState } from "react";
import type { EtfBarometerItem } from "@/src/entities/barometer/model";
import { EtfStocksDialog } from "./EtfStocksDialog";
import type { DailyTable } from "@/src/entities/barometer/daily-table";
import { formatCandlePrice } from "@/src/shared/lib/format";

function revealTicker(row: HTMLTableRowElement | null) {
  row?.scrollIntoView({ block: "center", inline: "nearest" });
}

const weekday = new Intl.DateTimeFormat("ko-KR", { weekday: "short", timeZone: "UTC" });

export function BarometerGroups({ table, highlightedTicker, search }: {
  table: DailyTable;
  highlightedTicker?: string;
  search: string;
}) {
  const [selected, setSelected] = useState<EtfBarometerItem | null>(null);
  const { dates, groups, rows } = table;
  const columns = dates.map((date, index) => ({ date, index })).reverse();
  const query = search.trim().toLowerCase();
  const items = groups.flatMap(group => group.items
    .filter(item => [item.ticker, item.name, group.name].some(value => value.toLowerCase().includes(query)))
    .map(item => ({ item, group: group.name })));

  if (!items.length) {
    return <p role="status" className="py-12 text-center text-sm text-gray-400">
      {query ? "검색과 일치하는 ETF가 없습니다." : "표시할 ETF가 없습니다."}
    </p>;
  }

  return (
    <div className="max-h-[max(320px,calc(100dvh-174px))] overflow-auto rounded-xl border border-[#303438] bg-[#131517]">
      <table aria-label="ETF별 종가와 전 거래일 대비 등락률" className="w-full border-separate border-spacing-0 whitespace-nowrap text-right text-sm tabular-nums">
        <thead className="sticky top-0 z-20 text-xs text-gray-300">
          <tr>
            <th scope="col" className="sticky left-0 z-10 border-b border-r border-[#303438] bg-[#1b1e21] px-4 py-3.5 text-left">
              ETF · 그룹
            </th>
            {columns.map(({ date }, position) => (
              <th scope="col" key={date} className={`min-w-24 border-b border-[#303438] px-3 py-3.5 xl:px-5 ${position === 0 ? "bg-[#19312b] text-emerald-300" : "bg-[#1b1e21]"}`}>
                <time dateTime={date} title={date}>{date.slice(5).replace("-", "/")} {weekday.format(new Date(date))}</time>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {items.map(({ item, group }) => {
            const ticker = item.ticker.trim().toUpperCase();
            const highlighted = ticker === highlightedTicker;
            const cells = rows.get(ticker);
            return (
              <tr key={item.etfId} ref={highlighted ? revealTicker : undefined} aria-current={highlighted || undefined}
                className={highlighted ? "bg-[#16392e]" : "bg-[#131517] hover:bg-[#202428]"}>
                <th scope="row" title={item.name}
                  className={`sticky left-0 z-10 border-b border-r border-[#292d30] bg-inherit px-4 py-2.5 text-left ${highlighted ? "shadow-[inset_3px_0_#4ade80]" : ""}`}>
                  <button type="button" aria-haspopup="dialog" aria-label={`${ticker} 구성종목 보기`}
                    onClick={() => setSelected(item)}
                    className="group flex w-full cursor-pointer items-center justify-between gap-2 rounded text-left outline-offset-4 hover:text-emerald-300 focus-visible:outline-emerald-300">
                    <span className="flex flex-col xl:flex-row xl:items-center xl:gap-3">
                      <span className={`min-w-14 font-semibold ${highlighted ? "text-emerald-300" : ""}`}>{ticker}</span>
                      <span className="text-xs font-normal text-gray-400">{group}</span>
                    </span>
                    <ChevronRight size={14} className="text-gray-500 group-hover:text-emerald-300" />
                  </button>
                </th>
                {columns.map(({ date, index }, position) => {
                  const cell = cells?.[index];
                  const rate = cell?.changeRate;
                  const color = rate == null || rate === 0 ? "text-gray-500" : rate > 0 ? "text-[#ff858b]" : "text-[#83afff]";
                  return (
                    <td key={date} className={`border-b border-[#292d30] px-3 py-2.5 xl:px-5 ${position === 0 ? "bg-emerald-400/5 font-semibold text-white" : "text-gray-300"}`}>
                      {cell ? formatCandlePrice(cell.close, "USD") : "—"}
                      <div className={`mt-0.5 text-xs font-medium ${color}`}>
                        {rate == null ? "—" : `${rate > 0 ? "+" : ""}${rate.toFixed(2)}%`}
                      </div>
                    </td>
                  );
                })}
              </tr>
            );
          })}
        </tbody>
      </table>
      {selected && <EtfStocksDialog etf={selected} onDismiss={() => setSelected(null)} />}
    </div>
  );
}
