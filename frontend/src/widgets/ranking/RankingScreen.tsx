"use client";

import Link from "next/link";
import { ChevronDown, RefreshCw, Search } from "lucide-react";
import { Fragment, useEffect, useMemo, useState } from "react";
import { getEtfHistory, getSpyCloses } from "@/src/entities/barometer/api";
import { analyzeMarket } from "@/src/entities/ranking/analysis";
import { criteria, rank, type Ranked } from "@/src/entities/ranking/score";

const signed = (n: number) => (n > 0 ? "+" : "") + n.toFixed(2);
const tone = (n: number) => n > 0 ? "text-red-400" : n < 0 ? "text-blue-400" : "text-zinc-400";
const pct = (n: number) => <span className={tone(n)}>{signed(n)}%</span>;
const divergence = (x: Ranked) => x.rsi.divergence > 0 ? "상승 다이버전스" : x.rsi.divergence < 0 ? "하락 다이버전스" : "다이버전스 없음";
const stoch = (x: Ranked) => x.cross > 0 ? "골든크로스" : x.cross < 0 ? "데드크로스" : x.k > x.d ? "K 우세" : x.k < x.d ? "D 우세" : "중립";
const trend = (x: Ranked) => x.ma20 > x.ma60 && x.ma60 > x.ma200 ? "정배열" : x.ma20 < x.ma60 && x.ma60 < x.ma200 ? "역배열" : "혼조";
const card = "rounded-lg border border-[#2a2a2a] bg-[#141414]";
const keys = Object.keys(criteria) as (keyof typeof criteria)[];

async function loadRanking(signal: AbortSignal) {
  const history = await getEtfHistory(signal);
  const sample = history.series.find(s => s.bars.length)?.bars[0];
  if (sample && !("high" in sample)) throw new Error("일봉 API에 고가 정보가 없습니다. 변경된 백엔드를 재시작한 뒤 새로고침해 주세요.");
  const latest = history.dates.at(-1);
  const spy = latest && history.dates.length >= 200 ? await getSpyCloses(latest, signal).catch(() => []) : [];
  return { history, spy };
}

export function RankingScreen() {
  const [refresh, setRefresh] = useState(0);
  const [data, setData] = useState<Awaited<ReturnType<typeof loadRanking>>>();
  const [error, setError] = useState("");
  const [asOf, setAsOf] = useState("");
  const [query, setQuery] = useState("");
  const [expanded, setExpanded] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    loadRanking(signal).then(result => {
      if (!signal.aborted) setData(result);
    }).catch(e => {
      if (!signal.aborted) setError(e.message || "일봉 조회에 실패했습니다.");
    });
    return () => controller.abort();
  }, [refresh]);

  const market = useMemo(() => {
    if (!data) return null;
    const result = analyzeMarket(data.history, data.spy, asOf);
    return { ...result, rows: rank(result.rows) };
  }, [data, asOf]);
  const rows = market?.rows ?? [];
  const visible = rows.filter(x => (x.ticker + " " + x.sector).toLowerCase().includes(query.trim().toLowerCase()));
  const max = market?.spyReturn == null ? 90 : 100;
  const loading = !error && !data;

  return (
    <div className="flex min-w-0 flex-col gap-4 p-4 text-zinc-200 md:p-6">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-white">ETF 랭킹</h1>
          <p className="mt-1 text-xs text-zinc-400">미국 종가 기준 · 최근 200거래일 · 기술적 강도 순위</p>
        </div>
        <div className="flex items-center gap-2 text-xs">
          <select className={card + " h-9 px-3"} aria-label="분석 기준일" value={asOf} disabled={!data}
            onChange={e => { setAsOf(e.target.value); setExpanded(""); }}>
            <option value="">최신 {data?.history.dates.at(-1)}</option>
            {data?.history.dates.slice(199).slice(-180, -1).reverse().map(date => <option key={date}>{date}</option>)}
          </select>
          <button type="button" disabled={loading} className={card + " flex h-9 items-center gap-2 px-3 hover:bg-zinc-800"}
            onClick={() => { setData(undefined); setError(""); setAsOf(""); setExpanded(""); setRefresh(n => n + 1); }}>
            <RefreshCw size={14} className={loading ? "animate-spin" : ""} />새로고침
          </button>
        </div>
      </header>
      {loading && <p role="status" className="text-sm text-zinc-400">일봉과 SPY 비교 데이터를 조회하고 있습니다.</p>}
      {error && <p role="alert" className="text-sm text-red-400">{error}</p>}
      {market && <>
        <section className={card + " grid grid-cols-2 gap-y-4 py-4 text-xs text-zinc-400 lg:grid-cols-4"}>
          {[
            ["분석 완료", rows.length + " / " + data!.history.series.length + "개"],
            ["종가가 20일선 위", rows.filter(x => x.close > x.ma20).length + "개"],
            ["상승 다이버전스", rows.filter(x => x.rsi.divergence > 0).length + "개"],
            ["SPY 20일 수익률", market.spyReturn === null ? "비교 불가" : pct(market.spyReturn)],
          ].map(([name, value]) => <div key={String(name)} className="border-l border-zinc-800 px-5 first:border-0">
            {name}<div className="mt-1 text-lg font-semibold tabular-nums text-white">{value}</div>
          </div>)}
        </section>
        {market.spyReturn === null && rows.length > 0 && <p className="text-xs text-amber-300" role="status">
          같은 기간의 SPY 종가를 확인할 수 없어 상대강도 10점을 제외했습니다. 현재 순위는 90점 만점입니다.
        </p>}
        <section className={card + " overflow-hidden"}>
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-zinc-800 px-4 py-3 text-xs">
            <label className="flex items-center gap-2 text-zinc-400"><Search size={15} />
              <input type="search" value={query} onChange={e => setQuery(e.target.value)} aria-label="티커 또는 섹터 검색"
                placeholder="티커 또는 섹터 검색" className="w-44 bg-transparent py-1 text-white placeholder:text-zinc-500" />
            </label>
            <span className="text-zinc-400">행을 선택하면 항목별 점수가 표시됩니다 · 동점은 공동 순위</span>
          </div>
          <div className="max-h-[65vh] overflow-auto">
            <table className="w-full whitespace-nowrap text-left text-xs tabular-nums">
              <thead className="sticky top-0 z-10 bg-[#1c1c1c] text-zinc-400">
                <tr>{["순위", "ETF · 섹터", "점수 / " + max, "종가 · 등락률", "거래대금 증감", "RSI 14", "Stochastic", "DMI · ADX", "이동평균", "SPY 대비"].map(h =>
                  <th key={h} className="px-3 py-3 font-medium">{h}</th>)}</tr>
              </thead>
              <tbody>
                {visible.map(x => {
                  const open = expanded === x.ticker;
                  const toggle = () => setExpanded(open ? "" : x.ticker);
                  return <Fragment key={x.ticker}>
                    <tr onClick={toggle} className={"cursor-pointer border-t border-zinc-800 hover:bg-white/5 [&>td]:px-3 [&>td]:py-3 [&_small]:mt-1 [&_small]:block [&_small]:text-[11px] [&_small]:text-zinc-400 " + (open ? "bg-emerald-500/10" : "")}>
                      <td className={x.position <= 3 ? "font-bold text-emerald-400" : "text-zinc-400"}>{x.position}</td>
                      <td><button type="button" aria-expanded={open} className="flex items-center gap-2 font-bold text-white">
                        {x.ticker}<ChevronDown size={13} className={open ? "rotate-180" : ""} />
                      </button><small>{x.sector}</small></td>
                      <td><strong className="text-base text-emerald-300">{x.total}</strong>
                        <div className="mt-1 h-1 w-16 rounded bg-zinc-700"><div className="h-full rounded bg-emerald-500" style={{ width: x.total / max * 100 + "%" }} /></div>
                      </td>
                      <td>{x.close.toFixed(2)}<small>{pct(x.change)}</small></td>
                      <td>{pct(x.turnover)}<small>거래량 {x.volumeRatio.toFixed(2)}배</small></td>
                      <td>{x.rsi.value.toFixed(1)} · {x.rsi.signal}<small>{divergence(x)}</small></td>
                      <td>{stoch(x)}<small>K {x.k.toFixed(1)} / D {x.d.toFixed(1)}</small></td>
                      <td>{x.plus > x.minus ? "+DI 우세" : x.minus > x.plus ? "−DI 우세" : "중립"}<small>ADX {x.adx.toFixed(1)}</small></td>
                      <td>{trend(x)}<small>20일선 {x.close > x.ma20 ? "위" : x.close < x.ma20 ? "아래" : "일치"}</small></td>
                      <td>{x.excess === null ? "—" : <span className={tone(x.excess)}>{signed(x.excess)}%p</span>}<small>20일 {pct(x.performance)}</small></td>
                    </tr>
                    {open && <tr><td colSpan={10}><ScoreDetails row={x} date={market.date!} /></td></tr>}
                  </Fragment>;
                })}
              </tbody>
            </table>
            {!visible.length && <p className="p-8 text-center text-sm text-zinc-400">{rows.length ? "검색 결과가 없습니다." : "분석 가능한 ETF가 없습니다."}</p>}
          </div>
        </section>
        {market.excluded.length > 0 && <details className={card + " p-4 text-xs text-amber-300"}>
          <summary className="cursor-pointer">순위 제외 {market.excluded.length}개 · 일봉 확인 필요</summary>
          {market.excluded.map(x => <p className="mt-2" key={x.ticker}>{x.ticker} · {x.reason}</p>)}
        </details>}
        <details className={card + " p-4 text-xs text-zinc-400"}>
          <summary className="cursor-pointer text-zinc-300">배점 기준 · 백테스트 전 초기안</summary>
          {keys.map(key => <p key={key} className="mt-3"><b className="text-white">{criteria[key].name} {criteria[key].max}점</b> · {criteria[key].rule}</p>)}
          <p className="mt-3">거래대금은 종가 × 거래량으로 추정합니다. 점수는 상승 확률이나 실제 자금 순유입액을 나타내지 않습니다.</p>
        </details>
      </>}
    </div>
  );
}

function ScoreDetails({ row: x, date }: { row: Ranked; date: string }) {
  const details = {
    rsi: divergence(x) + " · " + x.rsi.signal,
    flow: "등락 " + signed(x.change) + "% · 거래량 " + x.volumeRatio.toFixed(2) + "배",
    trend: "20 / 60 / 200일 · " + [x.ma20, x.ma60, x.ma200].map(n => n.toFixed(2)).join(" / "),
    stoch: stoch(x) + " · K " + x.k.toFixed(1) + " / D " + x.d.toFixed(1),
    dmi: "+DI " + x.plus.toFixed(1) + " · −DI " + x.minus.toFixed(1) + " · ADX " + x.adx.toFixed(1),
    spy: x.excess === null ? "비교 제외" : "20일 초과 수익률 " + signed(x.excess) + "%p",
  };
  return <div className="bg-[#101511] p-4">
    <div className="mb-3 flex gap-5 font-semibold text-emerald-400">
      <span className="text-white">{x.ticker} · {date}</span>
      <Link href={"/dashboard?ticker=" + encodeURIComponent(x.ticker) + "#stock-analysis-title"} prefetch={false}>최신 차트 ↗</Link>
      <Link href={"/barometer2?ticker=" + encodeURIComponent(x.ticker) + "&asOf=" + date}>시세 추이 ↗</Link>
    </div>
    <div className="grid grid-cols-3 gap-3">
      {keys.map(key => <div key={key} className={card + " p-3"}>
        {criteria[key].name}<strong className="float-right text-emerald-300">{x.parts[key] ?? "—"} / {criteria[key].max}</strong>
        <div className="mt-2 text-zinc-400">{details[key]}</div>
      </div>)}
    </div>
  </div>;
}
