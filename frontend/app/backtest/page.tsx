"use client";

import { useEffect, useMemo, useState } from "react";
import { getEtfHistory } from "@/src/entities/barometer/api";
import { simulate, strategies, type Strategy } from "@/src/entities/backtest/engine";
import type { Day } from "@/src/entities/backtest/history";

const card = "rounded-lg border border-zinc-800 bg-[#141414]";
const percent = (n: number | null) => n == null ? "—" : (n * 100).toFixed(2) + "%";
const keys = Object.keys(strategies) as Strategy[];
const colors = ["#34d399", "#a78bfa", "#fbbf24", "#60a5fa", "#d4d4d8"];

// The existing history API returns up to 400 sessions per request.
async function load(signal: AbortSignal) {
  const recent = await getEtfHistory(signal);
  const before = recent.series.find(s => s.ticker === "SOXX")?.bars[0]?.previousDate;
  if (recent.dates.length < 400 || !before) return recent;
  const older = await getEtfHistory(signal, before);
  return { dates: [...older.dates, ...recent.dates], series: recent.series.map(({ticker,bars}) => ({
    ticker, bars: [...(older.series.find(s => s.ticker === ticker)?.bars ?? []), ...bars],
  })) };
}

export default function BacktestPage() {
  const [days, setDays] = useState<Day[]>([]);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState("");
  const [holding, setHolding] = useState(5);
  const [fee, setFee] = useState(5);
  const [selected, setSelected] = useState<Strategy>("top");
  const [asOf, setAsOf] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    const worker = new Worker(new URL("./history.worker.ts", import.meta.url));
    worker.onmessage = ({data}) => {
      if (data.error) setError(data.error);
      else if (data.days) setDays(data.days);
      else setProgress(data.progress);
    };
    worker.onerror = () => setError("과거 이력을 계산하지 못했습니다.");
    load(controller.signal).then(history => {
      if (!controller.signal.aborted) worker.postMessage(history);
    }).catch(e => { if (!controller.signal.aborted) setError(e.message); });
    return () => { controller.abort(); worker.terminate(); };
  }, []);
  const results = useMemo(() => days.length > 199 + holding
    ? keys.map(key => simulate(days, key, holding, fee)) : [], [days, holding, fee]);
  const result = results[keys.indexOf(selected)];
  const day = days.find(d => d.date === asOf) ?? days.at(-1);
  const values = results.flatMap(r => r.curve.map(p => p.equity));
  const low = Math.min(0.99,...values), high = Math.max(1.01,...values);
  const y = (value: number) => 190 - (value-low) * 180 / (high-low);
  return <main className="flex min-w-0 flex-col gap-4 p-5 text-sm tabular-nums text-zinc-200">
    <header className="flex flex-wrap items-center justify-between gap-3">
      <div><h1 className="text-xl font-bold">ETF 백테스트</h1>
        <p className="mt-1 text-xs text-zinc-400">최근 최대 800거래일 · 200일봉 기술 점수 90점 · SPY 제외</p></div>
      <div className="flex gap-4 text-xs">
        <label>보유 기간 <select className={card+" p-2"} value={holding} onChange={e=>setHolding(+e.target.value)}>
          {[1,5,10,20].map(n=><option key={n} value={n}>{n}거래일</option>)}</select></label>
        <label>편도 비용 <select className={card+" p-2"} value={fee} onChange={e=>setFee(+e.target.value)}>
          {[0,5,10,20].map(n=><option key={n} value={n}>{(n/100).toFixed(2)}%</option>)}</select></label>
      </div>
    </header>
    {error ? <p role="alert" className="text-red-400">{error}</p> : !days.length ?
      <p role="status">일봉 조회 및 과거 순위 계산 중 · {progress}%</p> : !result ?
      <p>보유 기간을 채운 구간이 없습니다.</p> : <>
      <section className={card+" overflow-x-auto p-4"}>
        <h2 className="font-semibold">전략 비교 <span className="ml-2 text-xs font-normal text-zinc-400">
          {result.curve[0].date} ~ {result.curve.at(-1)!.date} · {result.blocks}구간</span></h2>
        <table className="mt-3 w-full whitespace-nowrap text-right text-xs">
          <thead className="text-zinc-400"><tr><th className="text-left">전략 선택</th>
            {["누적 수익률","연복리","최대 낙폭","승률","손익비","매매 구간","비용 / 초기자산"].map(h=><th className="p-2" key={h}>{h}</th>)}</tr></thead>
          <tbody>{results.map((r,i)=><tr key={r.strategy} className={r===result?"bg-zinc-800":"border-t border-zinc-800"}>
            <td className="text-left"><button className="p-2 font-semibold" style={{color:colors[i]}} aria-pressed={r===result}
              onClick={()=>setSelected(r.strategy)}>● {strategies[r.strategy]}</button></td>
            {[percent(r.total),percent(r.cagr),percent(r.mdd),percent(r.winRate),r.payoff?.toFixed(2)??"—",r.trades.length,percent(r.costs)]
              .map((value,k)=><td key={k} className="p-2">{value}</td>)}</tr>)}</tbody>
        </table>
        <div className="mt-4 flex gap-3 text-xs text-zinc-400">
          <div className="flex flex-col justify-between py-1"><span>{percent(high-1)}</span><span>{percent(low-1)}</span></div>
          <svg viewBox="0 0 900 200" preserveAspectRatio="none" className="h-48 w-full" role="img" aria-label="전략별 일간 누적 수익률">
            <path d={`M0 ${y(1)} H900`} stroke="#666" strokeDasharray="5 5"/>
            {results.map((r,i)=><polyline key={r.strategy} fill="none" stroke={colors[i]} strokeWidth={r===result?2.5:1.3}
              opacity={r===result?1:0.45} points={r.curve.map((p,j)=>900*j/(r.curve.length-1)+","+y(p.equity)).join(" ")}/>)}
          </svg>
        </div>
        <p className="mt-3 text-xs leading-6 text-zinc-400">각 구간 직전 종가로 선별 후 다음 시가에 동일비중 매수, 마지막 종가에 전량 매도합니다.
          신호가 없으면 해당 구간은 현금으로 유지하며 미완료 구간은 제외합니다. 동점은 티커순으로 정렬합니다.
          화살표는 거래대금과 등락률로 추정하며 도착 섹터 내 ETF를 매수합니다. 승률은 투자 구간 기준이고 낙폭은 일별 종가 기준입니다.
          세금·환율·별도 배당·슬리피지는 반영하지 않습니다.</p>
      </section>
      <div className="grid gap-4 xl:grid-cols-2">
        <section className={card+" p-4"}>
          <h2 className="mb-3 font-semibold">{strategies[selected]} · 매매 내역</h2>
          <div className="max-h-80 overflow-auto text-xs">
            {result.trades.length===0 && <p>매매 내역이 없습니다.</p>}
            {result.trades.slice().reverse().map(t=><button key={t.signal} onClick={()=>setAsOf(t.signal)}
              className="flex w-full justify-between gap-2 border-t border-zinc-800 py-2 text-left hover:bg-zinc-800">
              <span>신호 {t.signal} · {t.entry} ~ {t.exit}<br/><span className="text-zinc-400">{t.picks.join(", ")}</span></span>
              <span className={t.net>0?"text-red-400":"text-blue-400"}>{percent(t.net)}</span></button>)}
          </div>
        </section>
        {day && <section className={card+" p-4"}>
          <label className="font-semibold">과거 순위 및 화살표 <select value={day.date} className={card+" p-1 text-xs"} onChange={e=>setAsOf(e.target.value)}>
            {days.slice().reverse().map(d=><option key={d.date}>{d.date}</option>)}</select></label>
          <p className="my-3 text-emerald-400">{day.rotation ? day.rotation.from.sector+" → "+day.rotation.to.sector : "화살표 없음"}</p>
          <div className="max-h-72 overflow-auto text-xs">
            {!day.ranking.length && "200거래일 미만"}
            {day.ranking.map(r=><div className="flex justify-between border-t border-zinc-800 py-2" key={r.ticker}>
              <span>{r.position}위　{r.ticker}</span><span>{r.total}점</span></div>)}
          </div>
        </section>}
      </div>
    </>}
  </main>;
}
