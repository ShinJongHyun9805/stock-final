"use client";

import { useEffect, useMemo, useState } from "react";
import { getEtfHistory } from "@/src/entities/barometer/api";
import { compare, dayTradeReport, simulate, strategies, type Strategy } from "@/src/entities/backtest/engine";
import { touchStudy } from "@/src/entities/backtest/touch-study";
import { rotationStudy } from "@/src/entities/backtest/rotation-study";
import type { Day } from "@/src/entities/backtest/history";

const card = "rounded-lg border border-zinc-800 bg-[#141414]";
const percent = (n: number | null) => n == null ? "—" : (n * 100).toFixed(2) + "%";
const keys = Object.keys(strategies) as Strategy[];
const colors = ["#fb923c", "#fb7185", "#22d3ee", "#34d399", "#a78bfa", "#fbbf24", "#60a5fa", "#d4d4d8"];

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
  const [holding, setHolding] = useState(1);
  const [fee, setFee] = useState(5);
  const [selected, setSelected] = useState<Strategy>("breakout");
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
  const touches = useMemo(() => touchStudy(days,fee), [days,fee]);
  const study = useMemo(() => rotationStudy(days,fee), [days,fee]);
  const comparison = useMemo(() => compare(days,fee), [days,fee]);
  const report = dayTradeReport(results);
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
        <p className="mt-2 text-xs text-zinc-400">원금 1,000만 원 · 연복리 20% 이상 · 종가 기준 최대 낙폭 10% 이내 · 손실 한도는 평가 기준이며 자동 손절은 없습니다.</p>
        <p className="mt-1 text-xs text-zinc-400">RSI 25점은 상승 다이버전스와 지지 반등·회복 또는 저항 돌파가 겹친 경우입니다. 상승 추세 중 반등은 이동평균 정배열, 20일선 위 종가, 스토캐스틱 골든크로스가 조건입니다.</p>
        <p className="mt-1 text-xs text-zinc-400">돌파 전략은 종가가 직전 20거래일 최고가를 넘고 거래대금(종가 × 거래량)이 같은 기간 평균의 1.5배 이상인 ETF를 선택합니다.</p>
        <table className="mt-3 w-full whitespace-nowrap text-right text-xs">
          <thead className="text-zinc-400"><tr><th className="text-left">전략 선택</th>
            {["목표","누적 손익","누적 수익률","연복리","최대 낙폭","승률","손익비","매매 구간","비용 / 초기자산"].map(h=><th className="p-2" key={h}>{h}</th>)}</tr></thead>
          <tbody>{results.map((r,i)=><tr key={r.strategy} className={r===result?"bg-zinc-800":"border-t border-zinc-800"}>
            <td className="text-left"><button className="p-2 font-semibold" style={{color:colors[i]}} aria-pressed={r===result}
              onClick={()=>setSelected(r.strategy)}>● {strategies[r.strategy]}</button></td>
            <td className="p-2">{report[i].status}</td>
            <td className="p-2">{report[i].profit.toLocaleString("ko-KR")}원</td>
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
      {touches.length > 0 && <section className={card+" overflow-x-auto p-4"}>
        <h2 className="font-semibold">RSI 바닥 접촉 횟수별 성과</h2>
        <p className="mt-2 text-xs leading-5 text-zinc-400">상승 다이버전스는 유효한 두 RSI 저점을 이은 지지선을 추적합니다. 차트 지지선은 다이버전스와 무관하게 선택된 선으로 두 집계는 겹칠 수 있습니다.<br/>
          2차는 두 저점과 신호가 확정된 날, 3·4차는 같은 선에 다시 닿은 첫날입니다. 다음 시가에 같은 금액씩 매수하고 해당 일수의 마지막 종가에 매도합니다.</p>
        <table className="my-3 w-full whitespace-nowrap text-right text-xs">
          <thead className="text-zinc-400"><tr><th className="text-left">신호</th>
            {["ETF 건수","거래일","당일 승률","당일 평균","3일 평균","5일 평균","당일 매매 누적 손익","연복리","최대 낙폭","2026년 이후 누적"].map(h=><th key={h} className="p-2">{h}</th>)}</tr></thead>
          <tbody>{touches.map(r=><tr className="border-t border-zinc-800" key={r.kind+r.count}>
            <td className="text-left">{r.kind==="divergence"?"상승 다이버전스":"차트 지지선"} · {r.count}차</td>
            <td>{r.signals}</td><td>{r.sessions}</td><td>{percent(r.winRate)}</td>
            {r.horizons.map(h=><td className="p-2" key={h.n}>{percent(h.mean)} <span className="text-zinc-500">({h.size})</span></td>)}
            <td>{r.sessions?r.profit.toLocaleString("ko-KR")+"원":"—"}</td>
            <td>{percent(r.sessions?r.cagr:null)}</td><td>{percent(r.sessions?r.mdd:null)}</td>
            <td>{percent(r.later?.sessions?r.later.total:null)}</td>
          </tr>)}</tbody>
        </table>
        <p className="text-xs text-zinc-400">괄호는 매도까지 완료된 진입일 수입니다. 3·5일 평균은 보유 기간이 겹칠 수 있습니다. 누적 손익과 낙폭은 당일 매매 기준입니다. 사례가 적으면 결과가 크게 달라질 수 있습니다.</p>
        <details className="mt-3 text-xs"><summary className="cursor-pointer">상승 다이버전스 4차 접촉 전후 고점 비교</summary>
          <p className="my-2 text-zinc-400">2~3차 사이 최고가와 3~4차 사이 최고가를 비교합니다. 접촉 당일은 제외합니다.</p>
          {days.map(d=>d.touches.map(t=>t.fourth && <div key={d.date+t.ticker} className="py-1">
            {t.ticker} · 3차 {t.fourth.thirdDate} → 4차 {d.date} · {t.fourth.priorHigh} → {t.fourth.reboundHigh} 달러 · {t.fourth.reboundHigh>t.fourth.priorHigh?"돌파":"미돌파"}
          </div>))}
        </details>
      </section>}
      {study && <section className={card+" overflow-x-auto p-4"}>
        <h2 className="font-semibold">화살표 도착 섹터 · 당일 매매 조건별 성과</h2>
        <p className="mt-2 text-xs leading-5 text-zinc-400">선정 기간 {study.trainStart} ~ {study.trainEnd} · 검증 기간 {study.testStart} ~ {study.testEnd}<br/>
          전일 신호로 다음 시가에 도착 섹터 전체를 동일 비중으로 사서 당일 종가에 매도합니다. 각 기간은 1,000만 원으로 새로 시작합니다.</p>
        <table className="my-3 w-full whitespace-nowrap text-right text-xs">
          <thead className="text-zinc-400"><tr><th className="text-left">도착 섹터 조건</th>
            {["선정기 거래일","선정기 수익률","선정기 낙폭","검증 거래일","검증 손익","검증 수익률","검증 낙폭","검증 최고 수익일 제외","전체 연복리","전체 낙폭"].map(h=><th className="p-2" key={h}>{h}</th>)}</tr></thead>
          <tbody>{study.rows.map(({label,selected,train,test,full}) =>
            <tr key={label} className={selected?"bg-zinc-800":"border-t border-zinc-800"}>
              <td className="text-left">{label}{selected && <strong className="ml-2 text-emerald-300">선정</strong>}</td>
              {[train.count,percent(train.total),percent(train.mdd),test.count,test.profit.toLocaleString("ko-KR")+"원",
                percent(test.total),percent(test.mdd),percent(test.withoutBest),percent(full.cagr),percent(full.mdd)]
                .map((v,i)=><td className="p-2" key={i}>{v}</td>)}
            </tr>)}</tbody>
        </table>
        <p className="text-xs leading-5 text-zinc-400">전체 화살표를 제외하고 선정 기간에 30일 이상 거래해 수익이 나고 최대 낙폭이 10% 이내인 조건 중 수익률 1위를 표시합니다. 해당 조건이 없으면 표시하지 않습니다.<br/>
          거래대금과 상승률은 전일 대비입니다. 각 조건은 따로 계산하므로 서로 겹칠 수 있습니다. 검증 최고 수익일 제외는 가장 많이 번 하루를 현금으로 보낸 경우입니다.</p>
      </section>}
      {comparison.length > 0 && <section className={card+" overflow-x-auto p-4"}>
        <h2 className="font-semibold">강한 ETF만 골랐다면 단순 보유보다 더 벌었을까?</h2>
        <p className="mt-2 text-xs text-zinc-400">27개를 같은 금액으로 사서 보유하거나, 20거래일마다 200일 평균가보다 높고 최근 126거래일 수익률이 양수인 ETF 중 상위 5개에 각각 20%씩 투자합니다. 빈자리는 현금으로 둡니다.</p>
        <table className="my-3 w-full whitespace-nowrap text-right text-xs">
          <thead className="text-zinc-400"><tr><th className="text-left">투자 기간</th>
            {["단순 보유 수익률","선별 수익률","단순 보유 최대 낙폭","선별 최대 낙폭","선별이 앞선 시작일"].map(h=><th key={h} className="p-2">{h}</th>)}</tr></thead>
          <tbody>{comparison.map(({start,end,hold,trend,wins,starts})=>
            <tr className="border-t border-zinc-800" key={start+end}><td className="text-left">{start} ~ {end}</td>
              {[hold.total,trend.total,hold.mdd,trend.mdd].map((v,i)=><td key={i} className="p-2">{percent(v)}</td>)}
              <td className="p-2">{wins} / {starts}</td></tr>)}</tbody>
        </table>
        <p className="text-xs leading-5 text-zinc-400">각 기간은 새로 시작합니다. 마지막 열은 첫 최대 20거래일 중 시작일을 하루씩 옮겨 같은 종료일까지 비교한 결과입니다. 최대 낙폭은 고점에서 가장 크게 떨어진 비율입니다.<br/>
          전일 종가로 선정 후 다음 시가에 거래 · 마지막 종가에 매도 · 편도 비용만 적용 · 상단 보유 기간 설정과 무관 · 환율, 세금, 별도 분배금 미반영</p>
      </section>}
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
          {selected==="breakout" && <div className="mb-3 text-xs text-orange-300">
            {day.breakouts.filter(b=>b.multiple>=1.5).map(b=><p key={b.ticker}>
              {b.ticker} · 전고점 {b.high} → 종가 {day.prices[b.ticker].close} · 거래대금 {b.multiple.toFixed(2)}배
            </p>)}
          </div>}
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
