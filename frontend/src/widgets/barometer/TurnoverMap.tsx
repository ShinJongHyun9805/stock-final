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

export function TurnoverMap({ data, historical }: { data: EtfBarometerView; historical: boolean }) {
  const router = useRouter();
  const [selected, setSelected] = useState<string>();
  const weekly = data.period === "WEEKLY";
  const dates = data.tradeDates ?? [];
  const ready = dates.length === (weekly ? 10 : 2);
  const map = useMemo(() => buildTurnoverMap(data.groups.flatMap(group => group.items)), [data]);
  const focus = map.nodes.find(n => n.id === selected) ?? map.arrow?.to ?? map.nodes[0];
  const priceLabel = weekly ? "평균 종가" : "종가";
  const valueLabel = weekly ? "일평균 거래대금" : "거래대금";
  const period = weekly
    ? `직전 5거래일 ${dates[0]} ~ ${dates[4]} 대비 최근 5거래일 ${dates[5]} ~ ${dates[9]}`
    : `${dates[0]} 대비 ${dates[1]}`;
  if (!ready) return <p className="text-sm text-gray-400">비교 기간을 확인할 수 없습니다. 백엔드 업데이트 후 다시 조회해 주세요.</p>;
  return <section aria-label="ETF 거래 비중 지도" className="overflow-hidden rounded-xl border border-[#30363c] bg-[#101417]">
    <header className="border-b border-[#2a3035] px-5 py-4">
      <h2 className="flex items-center gap-2 text-base font-semibold text-white"><Network size={18} className="text-[#72d8b9]" /> 전체 거래 비중 지도</h2>
      <p className="mt-1 text-xs text-gray-400">{period}</p>
    </header>
    {focus && <div aria-live="polite" className="flex flex-wrap items-baseline gap-x-5 gap-y-1 px-5 py-3 text-xs text-gray-300">
      <strong className="text-sm text-white">{focus.label}{focus.parent && " · " + focus.name}</strong>
      <span>지도 내 비중 {focus.share.toFixed(2)}%</span>
      {focus.parent && <span>그룹 내 비중 {focus.groupShare.toFixed(2)}%</span>}
      {focus.delta != null && <span>{weekly ? "직전 5거래일" : "직전 거래일"} 대비 비중 변화 {signed(focus.delta)}%p</span>}
      {focus.changeRate != null && <span>{priceLabel} 등락률 {signed(focus.changeRate)}%</span>}
      {focus.growth != null && <span>{valueLabel} 증감률 {signed(focus.growth)}%</span>}
    </div>}
    {(map.included < map.count || map.unmapped.length > 0) && <div className="space-y-1 border-y border-[#293037] bg-[#14191d] px-5 py-3 text-xs leading-relaxed text-gray-400">
      {map.included < map.count && <p>집계에 필요한 거래대금이 없는 ETF {map.count - map.included}개를 제외했습니다.</p>}
      {map.unmapped.length > 0 && <p>지도 미분류 · {map.unmapped.join(", ")}</p>}
    </div>}
    {map.nodes.length > 0 ? <>
      <div className="flex flex-wrap items-center justify-between gap-2 px-5 pt-4">
        <div className="flex flex-wrap items-center gap-2 text-sm">
          {map.arrow ? <>
            <strong>{map.arrow.from.name} <span className="text-[#87adf8]">{priceLabel} {signed(map.arrow.from.changeRate!)}%</span> · {valueLabel} {signed(map.arrow.from.growth!)}%</strong>
            <ArrowRight size={16} className="text-[#65e2bf]" />
            <strong>{map.arrow.to.name} <span className="text-[#ee8b90]">{priceLabel} {signed(map.arrow.to.changeRate!)}%</span> · {valueLabel} {signed(map.arrow.to.growth!)}%</strong>
          </> : <span className="text-xs text-gray-400">하락·상승 양쪽에 {valueLabel}이 증가한 그룹이 있어야 화살표가 표시됩니다.</span>}
        </div>
        <span className="text-xs text-gray-400">비교 ETF {map.included}/{map.count}</span>
      </div>
      {map.arrow && <p className="px-5 pt-2 text-xs text-gray-400">
        {valueLabel}이 증가한 그룹 중 |{priceLabel} 등락률| × {valueLabel} 증가율이 가장 높은 하락 그룹과 상승 그룹을 연결합니다.
      </p>}
      <TurnoverGraph nodes={map.nodes} arrow={map.arrow} selected={focus?.id} onSelect={setSelected}
        onOpenTicker={ticker => router.push(`/barometer2?${new URLSearchParams({ ticker, ...(historical && data.tradeDate ? { asOf: data.tradeDate } : {}) })}`)} />
    </> : <p className="px-5 py-10 text-center text-sm text-gray-400">지도에 표시할 거래대금이 없습니다.</p>}
  </section>;
}
