"use client";

import { useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { ArrowRight, Network } from "lucide-react";
import type { EtfBarometerView } from "@/src/entities/barometer/model";
import { buildTurnoverMap } from "@/src/entities/barometer/turnover-map";
import { TurnoverGraph } from "./TurnoverGraph";

function signed(n: number) {
  if (n !== 0 && Math.abs(n) < 0.005) return n.toLocaleString("en-US", { signDisplay: "always", maximumSignificantDigits: 2 });
  return (n > 0 ? "+" : "") + n.toFixed(2);
}

function previousWeek(date: string) {
  const day = new Date(date + "T00:00:00Z");
  day.setUTCDate(day.getUTCDate() - 7);
  return day.toISOString().slice(0, 10);
}

export function TurnoverMap({ data }: { data: EtfBarometerView }) {
  const router = useRouter();
  const [selected, setSelected] = useState<string>();
  const map = useMemo(() => buildTurnoverMap(data.groups.flatMap(group => group.items)), [data]);
  const focus = map.nodes.find(n => n.id === selected) ?? map.arrow?.to ?? map.nodes[0];
  const weekly = data.period === "WEEKLY";
  const previous = data.tradeDates?.at(-2);
  const period = weekly && data.startDate && data.endDate
    ? `${data.startDate} ~ ${data.endDate} · 전주 ${previousWeek(data.startDate)} ~ ${previousWeek(data.endDate)} 대비`
    : [data.tradeDate, previous && `${previous} 대비`].filter(Boolean).join(" · ");
  return <section aria-label="ETF 거래 비중 지도" className="overflow-hidden rounded-xl border border-[#30363c] bg-[#101417]">
    <header className="border-b border-[#2a3035] px-5 py-4">
      <h2 className="flex items-center gap-2 text-base font-semibold text-white"><Network size={18} className="text-[#72d8b9]" /> 전체 거래 비중 지도</h2>
      <p className="mt-1 text-xs text-gray-400">{period}</p>
    </header>
    {focus && <div aria-live="polite" className="flex flex-wrap items-baseline gap-x-5 gap-y-1 px-5 py-3 text-xs text-gray-300">
      <strong className="text-sm text-white">{focus.label}{focus.parent && " · " + focus.name}</strong>
      <span>지도 내 비중 {focus.share.toFixed(2)}%</span>
      {focus.parent && <span>그룹 내 비중 {focus.groupShare.toFixed(2)}%</span>}
      {focus.delta != null && <span>비중 변화 {signed(focus.delta)}%p</span>}
      {focus.changeRate != null && <span>{focus.parent ? "등락률" : "거래대금 가중 등락률"} {signed(focus.changeRate)}%</span>}
    </div>}
    {(map.included < map.count || map.unmapped.length > 0) && <div className="space-y-1 border-y border-[#293037] bg-[#14191d] px-5 py-3 text-xs leading-relaxed text-gray-400">
      {map.included < map.count && <p>집계에 필요한 거래대금이 없는 ETF {map.count - map.included}개를 제외했습니다.</p>}
      {map.unmapped.length > 0 && <p>지도 미분류 · {map.unmapped.join(", ")}</p>}
    </div>}
    {map.nodes.length > 0 ? <>
      <div className="flex flex-wrap items-center justify-between gap-2 px-5 pt-4">
        <div className="flex flex-wrap items-center gap-2 text-sm">
          {map.arrow ? <>
            <span className="text-xs text-gray-400">최대 하락 → 최대 상승</span>
            <strong className="text-gray-100">{map.arrow.from.name} <span className="text-gray-400">{signed(map.arrow.from.changeRate!)}%</span></strong>
            <ArrowRight size={16} className="text-[#65e2bf]" />
            <strong className="text-gray-100">{map.arrow.to.name} <span className="text-[#65e2bf]">{signed(map.arrow.to.changeRate!)}%</span></strong>
          </> : <span className="text-xs text-gray-400">상승 그룹과 하락 그룹이 모두 있을 때 화살표를 표시합니다.</span>}
        </div>
        <span className="text-xs text-gray-400">집계 ETF {map.included}/{map.count}</span>
      </div>
      <TurnoverGraph nodes={map.nodes} arrow={map.arrow} selected={focus?.id} onSelect={setSelected}
        onOpenTicker={ticker => router.push(`/barometer2?${new URLSearchParams({ ticker, period: data.period })}`)} />
    </> : <p className="px-5 py-10 text-center text-sm text-gray-400">지도에 표시할 거래대금이 없습니다.</p>}
  </section>;
}
