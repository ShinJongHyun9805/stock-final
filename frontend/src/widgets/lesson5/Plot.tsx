import { useState } from "react";
import type { DailyCandle } from "@/src/entities/dashboard/model";
import { milestones, sourceName, stageIndex, stageOf, type DoubleTop, type Source, type projectFive } from "@/src/entities/dashboard/lesson5";
import { formatCandlePrice } from "@/src/shared/lib/format";

export const colors = { 0: "#89caff", 5: "#55e7bc", 20: "#facc65", 60: "#b5a1ff" };
export const stages = { "형성 중": "#ffe359", 후보: "#ffab47", 경계: "#ff7381", 완성: "#ff5869", "경계 해제": "#55e7bc", "기간 만료": "#a3a3a3" };

interface Props {
  candles: DailyCandle[];
  studies: { period: Source; line: number[] }[];
  period: Source;
  top?: DoubleTop;
  start: number;
  end: number;
  assumed: number;
  nextDate: string;
  projection: NonNullable<ReturnType<typeof projectFive>>;
}

export function Plot({ candles, studies, period, top, start, end, assumed, nextDate, projection }: Props) {
  const [hover, setHover] = useState<number | null>(null);
  const index = hover != null && hover >= start && hover <= end ? hover : end;
  const bar = candles[index];
  const format = (value: number) => formatCandlePrice(value, bar.currency);
  const { threshold, current, next } = projection;
  const visible = candles.slice(start, end + 1);
  const line = studies.find(s => s.period === period)!.line;
  const averages = studies.filter(s => s.period !== 0);
  const valley = top ? (period ? line[top.valley] : candles[top.valley].low) : 0;
  const signal = (i: number) => period ? line[i] : candles[i].close;
  const values = [
    ...visible.flatMap(c => [c.low, c.high]), assumed, threshold, next,
    ...averages.flatMap(s => s.line.slice(start, end + 1)).filter(Number.isFinite),
    ...(top ? [valley] : []),
  ];
  const low = Math.min(...values);
  const high = Math.max(...values);
  const span = high - low || Math.max(high * 0.01, 0.01);
  const step = 880 / visible.length;
  const width = Math.min(16, step * 0.67);
  const x = (i: number) => 20 + (i - start + 0.5) * step;
  const y = (value: number) => 386 - (value - low) * 325 / span;
  const future = 943;
  const open = candles[end].close;
  const ghost = assumed > open ? "#ff636f" : assumed < open ? "#61a2ff" : "#e5e7eb";
  const ticks = Math.min(7, visible.length - 1);
  return (
    <div className="rounded-lg bg-[#0c0e11] p-2">
      <div className="flex flex-wrap gap-x-4 gap-y-1 px-2 py-2">
        <b>{bar.tradeDate}</b>
        <span>시 {format(bar.open)}</span><span>고 {format(bar.high)}</span>
        <span>저 {format(bar.low)}</span><span>종 {format(bar.close)}</span>
        {averages.map(s => Number.isFinite(s.line[index]) && <span key={s.period} style={{color: colors[s.period]}}>{s.period}이평 {format(s.line[index])}</span>)}
      </div>
      <div className="overflow-x-auto">
        <svg viewBox="0 0 1120 440" className="block w-full min-w-[750px] touch-pan-y" role="img"
          aria-label={sourceName(period) + " 쌍봉과 다음 거래일 5이평 시나리오"}
          onPointerLeave={() => setHover(null)} onPointerMove={e => {
            const rect = e.currentTarget.getBoundingClientRect();
            const pos = (e.clientX - rect.left) * 1120 / rect.width;
            setHover(start + Math.floor((pos - 20) / step));
          }}>
          <rect x="905" y="12" width="76" height="395" rx="6" fill="#17312e" opacity=".52" />
          <text x={future} y="34" fill={colors[5]} textAnchor="middle">가상</text>
          {Array.from({ length: 6 }, (_, i) => {
            const v = low + span * i / 5;
            return <g key={i}>
              <path d={`M10 ${y(v)}H980`} stroke="#26292f" />
              <text x="1110" y={y(v)+5} textAnchor="end" fill="#9da6b4" fontSize="14">{format(v)}</text>
            </g>;
          })}
          {visible.map((c,k) => {
            const pos = x(k + start);
            const color = c.close >= c.open ? "#f04452" : "#3989ff";
            return <g key={k} fill={color}>
              <path d={`M${pos} ${y(c.high)}V${y(c.low)}`} stroke={color} />
              <rect x={pos-width/2} width={width} y={y(Math.max(c.open,c.close))} height={Math.max(1.3,Math.abs(y(c.open)-y(c.close)))} />
            </g>;
          })}
          {averages.map(s => <polyline key={s.period} fill="none" stroke={colors[s.period]} strokeWidth={period === s.period ? 2.6 : 1.7}
            points={s.line.slice(start,end+1).map((v,i) => Number.isFinite(v) ? x(i+start)+","+y(v) : "").join(" ")} />)}
          {top && <g>
            <path d={`M${x(Math.max(start,top.valley))} ${y(valley)}H${x(top.completed ?? top.invalidated ?? top.expired ?? end)}`} stroke="#ddd" strokeDasharray="5 4" />
            {[top.first,top.second].map((i,k) => i >= start && <g key={i}>
              <circle cx={x(i)} cy={y(line[i])} r="5" fill="#101010" stroke={colors[period]} strokeWidth="3" />
              <text x={x(i)} y={y(line[i])-12} textAnchor="middle" fill="white" fontSize="20">{k ? "②" : "①"}</text>
            </g>)}
            {top.valley >= start && <circle cx={x(top.valley)} cy={y(valley)} r="4" fill="white" />}
            {milestones(top).map(([label,i]) =>
              i != null && i >= start && i !== top.second && <circle key={label} cx={x(i)} cy={y(signal(i))} r="5" fill={stages[label]} stroke="#111" />)}
            {(() => {
              const i = Math.max(start, stageIndex(top));
              const label = stageOf(top);
              const left = x(i) > 800;
              return <text x={x(i)+(left ? -10 : 10)} y={y(signal(i))+20} textAnchor={left ? "end" : "start"}
                stroke="#101010" strokeWidth="4" paintOrder="stroke" fill={stages[label]} fontWeight="bold">{label}</text>;
            })()}
          </g>}
          <g stroke={colors[5]} fill="none">
            <circle cx={x(end-4)} cy={y(threshold)} r="6" strokeWidth="2" />
            <path d={`M${x(end-4)} ${y(threshold)}H980`} strokeDasharray="4 4" />
            <path d={`M${x(end)} ${y(current)}L${future} ${y(next)}`} strokeDasharray="6 3" strokeWidth="3" />
            <circle cx={future} cy={y(next)} r="4" fill={colors[5]} />
          </g>
          <rect x="983" width="137" y={y(threshold)-13} height="26" rx="4" fill="#104038" />
          <text x="1110" y={y(threshold)+5} textAnchor="end" fontSize="14" fill={colors[5]}>{format(threshold)}</text>
          <rect x={future-10} width="20" y={y(Math.max(open,assumed))} height={Math.max(2,Math.abs(y(open)-y(assumed)))}
            fill={ghost} fillOpacity=".17" stroke={ghost} strokeWidth="2" strokeDasharray="4 3" />
          {hover === index && <path d={`M${x(index)} 42V402`} stroke="#ccc" strokeDasharray="3 4" />}
          {Array.from({length:ticks},(_,k) => {
            const i = start + Math.floor(k * visible.length / ticks);
            return <text key={k} x={x(i)} y="428" textAnchor="middle" fill="#9da6b4">{candles[i].tradeDate.slice(5)}</text>;
          })}
          <text x={future} y="428" textAnchor="middle" fill={colors[5]}>{nextDate.slice(5)}</text>
        </svg>
      </div>
    </div>
  );
}
