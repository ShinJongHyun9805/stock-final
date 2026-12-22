"use client";

import { useEffect, useMemo, useState } from "react";
import { createLiveChartFeed } from "../dashboard/liveChartFeed";
import type { DailyCandle, LiveChartState } from "@/src/entities/dashboard/model";
import { detectTops, nextWeekday, periods, projectFive, sma, stageOf, stageIndex, sourceName, milestones, type Source } from "@/src/entities/dashboard/lesson5";
import { formatCandlePrice } from "@/src/shared/lib/format";
import { Plot, colors, stages } from "./Plot";

const button = "rounded-md border border-neutral-700 bg-neutral-900 px-3 py-1.5 hover:border-emerald-500 disabled:opacity-40";

const messages = {
  "형성 중": "중간 저점에서 반등 중입니다. ②는 고점이 높아지면 이동합니다.",
  후보: "비중 축소·대피 검토 · 두 번째 봉우리가 형성될 수 있습니다.",
  경계: "하락 전환 · 중간 저점 이탈 전에도 비중 축소·대피를 검토하는 구간입니다.",
  완성: "중간 저점 이탈을 확인했습니다.",
  "경계 해제": "반등이 이어져 기존 쌍봉 경계를 해제했습니다.",
  "기간 만료": "관찰 기간이 끝났습니다.",
};

export function LessonChart({ candles: history, symbol }: { candles: DailyCandle[]; symbol: string }) {
  const [candles, setCandles] = useState(history);
  const [status, setStatus] = useState<LiveChartState>("CONNECTING");
  useEffect(() => {
    const live = createLiveChartFeed(symbol, history, {
      onState: setStatus, onTrade() {}, onCandle() {}, onFinalization() {},
    });
    return live.feed.subscribe({ symbol, timeframe: "1D" }, bar => {
      const candle = live.candleAt(bar.time)?.candle;
      if (!candle) return;
      setCandles(rows => {
        if (candle.tradeDate > rows[rows.length - 1].tradeDate) return [...rows, candle];
        return rows.map(row => row.tradeDate === candle.tradeDate ? candle : row);
      });
    });
  }, [symbol, history]);
  const [cursor, setCursor] = useState<number | null>(null);
  const end = cursor ?? candles.length - 1;
  const [count, setCount] = useState(90);
  const [focus, setFocus] = useState<Source | null>(null);
  const [scenario, setScenario] = useState({ day: "", value: "" });
  const input = scenario.day === candles[end].tradeDate ? scenario.value : "";
  const setInput = (value: string) => setScenario({ day: candles[end].tradeDate, value });
  const closes = useMemo(() => candles.slice(0, end + 1).map(c => c.close), [candles, end]);
  const studies = useMemo(() => {
    const bars = candles.slice(0, end + 1);
    return ([0, ...periods] as const).map(period => {
      const line = period ? sma(closes, period) : bars.map(c => c.high);
      const history = detectTops(line, period ? undefined : bars);
      return { period, line, history, top: history.at(-1) };
    });
  }, [candles, closes, end]);
  const today = candles[end];
  const price = (n: number) => formatCandlePrice(n, today.currency);
  const date = (i: number) => candles[i].tradeDate;
  const assumed = Number(input) > 0 && Number.isFinite(Number(input)) ? Number(input) : today.close;
  const projection = projectFive(closes, assumed);
  if (!projection) return <p className="p-5 text-sm text-gray-300">5이평 계산에는 일봉이 5개 이상 필요합니다.</p>;

  const { threshold, current, next, direction } = projection;
  const delta = (threshold / today.close - 1) * 100;
  const nextDate = candles[end + 1]?.tradeDate ?? nextWeekday(date(end));
  const start = Math.max(0, end - count + 1);
  const selected = studies.find(s => s.period === focus)
    ?? studies.filter(s => s.top).sort((a, b) => stageIndex(b.top!) - stageIndex(a.top!))[0]
    ?? studies[0];
  const { top, line, period } = selected;
  const visible = top && (top.completed ?? top.invalidated ?? top.expired ?? end) >= start;
  const longer = studies[studies.indexOf(selected) + 1];
  const change = longer && longer.line[end] - longer.line[end - 1];
  function move(i: number) {
    setCursor(i === candles.length - 1 ? null : i);
    setInput("");
  }

  return (
    <div className="space-y-4 p-4 text-xs text-gray-300 tabular-nums sm:p-5">
      <div className="flex flex-wrap items-center gap-2">
        <strong className="mr-auto text-sm text-white">{date(end)} · {end >= history.length ? "시세" : "종가"} {price(today.close)}</strong>
        <span className="text-gray-400">{cursor != null ? "과거 복습" : status === "LIVE" ? "실시간 연결 · 장중 잠정" : status === "CONNECTING" ? "연결 중…" : "실시간 미연결 · 마지막 수신 기준"}</span>
        <select aria-label="표시할 일봉 수" className={button} value={count} onChange={e => setCount(+e.target.value)}>
          {[30, 60, 90, 120, 180].map(n => <option key={n} value={n}>{n}봉</option>)}
        </select>
        <button className={button} disabled={end <= 4} onClick={() => move(end - 1)}>‹ 전일</button>
        <button className={button} disabled={end === candles.length - 1} onClick={() => move(end + 1)}>다음 날 ›</button>
        <button className={button} onClick={() => move(candles.length - 1)}>최근 봉</button>
      </div>
      <input type="range" className="w-full accent-emerald-400" aria-label="분석 기준일" min={4} max={candles.length - 1}
        value={end} onChange={e => move(+e.target.value)} />
      <div className="grid gap-2 sm:grid-cols-2 xl:grid-cols-4">
        {studies.map(s => (
          <button key={s.period} aria-pressed={s === selected} onClick={() => setFocus(s.period)}
            className="flex flex-wrap items-center gap-2 rounded-lg border border-neutral-700 bg-[#101010] p-3 text-left aria-pressed:border-emerald-500">
            <b style={{ color: colors[s.period] }}>{sourceName(s.period)}</b>
            <span>{s.period > end + 1 ? "일봉 부족" : price(s.period ? s.line[end] : today.close)}</span>
            {s.top ? <span className="ml-auto" style={{ color: stages[stageOf(s.top)] }}>
              {date(stageIndex(s.top)).slice(5)} {stageOf(s.top)}
            </span> : <span className="ml-auto text-neutral-400">감지 없음</span>}
            {s.top && (stageOf(s.top) === "후보" || stageOf(s.top) === "경계") &&
              <span className="w-full" style={{color: stages[stageOf(s.top)]}}>비중 축소·대피 검토</span>}
          </button>
        ))}
      </div>
      {visible && <div className="flex flex-wrap items-center gap-2 rounded-lg bg-neutral-900 p-3 leading-5">
        <strong style={{color: stages[stageOf(top)]}}>{sourceName(period)} · {stageOf(top)}</strong>
        <span>{messages[stageOf(top)]}</span>
        {longer && change != null && Number.isFinite(change) &&
          <span className="ml-auto" style={{color: colors[longer.period]}}>기준일 {sourceName(longer.period)} {change > 0 ? "상승 ↑" : change < 0 ? "하락 ↓" : "수평 →"}</span>}
      </div>}
      <Plot {...{ candles, studies, start, end, assumed, nextDate, projection, period }} top={visible ? top : undefined} />
      <div className="flex flex-wrap items-center gap-3">
        <strong style={{ color: colors[period] }}>{sourceName(period)}</strong>
        {visible ? <>
          <span>① {date(top.first).slice(5)} · {price(line[top.first])}</span>
          <span>중간 저점 {date(top.valley).slice(5)} · {price(period ? line[top.valley] : candles[top.valley].low)}</span>
          <span>② {date(top.second).slice(5)} · {price(line[top.second])}</span>
          {milestones(top).map(([label,i]) =>
            i != null && <button key={label} className={button} style={{color: stages[label]}} onClick={() => { setFocus(period); move(i); }}>{label} {date(i).slice(5)}</button>)}
        </> : <span>표시 구간에 진행 중이거나 최근 완성된 쌍봉이 없습니다.</span>}
        <select aria-label="쌍봉 감지 이력" className={button + " ml-auto max-w-full"} value="" onChange={e => {
          const [p, i] = e.target.value.split("/").map(Number);
          setFocus(p as Source);
          setCount(120);
          move(i);
        }}>
          <option value="" disabled>과거 쌍봉으로 이동</option>
          {studies.map(s => <optgroup key={s.period} label={sourceName(s.period)}>
            {s.history.slice().reverse().map(t => {
              const i = stageIndex(t);
              return <option key={i} value={s.period + "/" + i}>{date(i)} · {stageOf(t)} · {date(t.first).slice(5)} → {date(t.second).slice(5)}</option>;
            })}
          </optgroup>)}
        </select>
      </div>
      <section className="space-y-3 rounded-lg border border-emerald-900/70 bg-emerald-950/20 p-4">
        <h3 className="font-semibold text-emerald-300">{nextDate} · 다음 거래일 가상 캔들 {end === candles.length - 1 && "(주말 제외, 휴장일 미반영)"}</h3>
        <div className="flex flex-wrap items-center gap-x-8 gap-y-3">
          <div>빠지는 종가 · {date(end - 4)}<p className="mt-1 text-base font-bold text-white">{price(threshold)} <small>({delta > 0 ? "+" : ""}{delta.toFixed(2)}%)</small></p></div>
          <label>가상 종가
            <input className="mt-1 block w-36 rounded border border-neutral-600 bg-black/40 px-2 py-1 text-base text-white"
              type="number" min="0" step="any" placeholder={String(today.close)} value={input} onChange={e => setInput(e.target.value)} />
          </label>
          <div className="flex gap-1">
            <button className={button} onClick={() => setInput(String(today.close))}>종가 유지</button>
            <button className={button} onClick={() => setInput(String(threshold))}>수평 기준</button>
          </div>
          <div>5이평 변화<p className="mt-1 text-base font-semibold text-white">{price(current)} → {price(next)} <span style={{color: colors[5]}}>{direction}</span></p></div>
        </div>
        <p className="leading-5 text-gray-400">가상 종가가 {price(threshold)}보다 높으면 상승, 같으면 수평, 낮으면 하락합니다. 점선 몸통은 기준일 종가를 시가로 가정하며 고가와 저가는 추정하지 않습니다. 입력값이 없거나 0 이하면 기준일 종가를 사용합니다.</p>
      </section>
      <details className="text-gray-400">
        <summary className="cursor-pointer">쌍봉 판정과 차트 읽는 법</summary>
        <div className="mt-2 space-y-1 leading-6">
          <p>카드에서 캔들 또는 이평선을 선택하세요. 캔들은 고가로 두 봉우리를 찾고 중간 저가를 종가로 이탈하면 완성입니다. 이평선은 해당 선의 값만 비교합니다.</p>
          <p>형성 중 · 고점에서 조정 후 반등하면 추적합니다. 작은 굴곡을 거르는 기준은 캔들 3%, 이평선 0.8%입니다. 두 봉우리 높이는 달라도 됩니다.</p>
          <p>후보 · 하락 폭의 75% 이상을 회복하거나 저점 이후 3봉 연속 오르면 표시합니다. 후보 이후 첫 하락 또는 형성 중 큰 하락은 경계입니다.</p>
          <p>경계 이후 ②를 넘거나 반등 폭이 첫 하락 폭의 두 배를 넘으면 해제합니다. 봉우리 간격은 최대 60봉, ② 이후 관찰 기간은 30봉입니다.</p>
          <p>수치는 학습용 설정입니다. 장중 신호는 바뀔 수 있습니다. 단계별 날짜를 누르면 그날까지의 데이터로 다시 그립니다.</p>
        </div>
      </details>
    </div>
  );
}
