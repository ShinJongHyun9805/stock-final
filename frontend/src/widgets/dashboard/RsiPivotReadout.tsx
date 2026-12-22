import { Activity, ChevronDown, TrendingDown, TrendingUp } from "lucide-react";
import { DASHBOARD_PIVOT_WIDTH } from "@/src/entities/dashboard/rsi-pivot/model";
import type { PriceContext, Trendline, BreakdownFollowUp, BreakoutFollowUp, DivergenceSignal, RsiPivotAnalysis, SupportFollowUp, TrendState } from "@/src/entities/dashboard/rsi-pivot/model";
import { latestDivergenceStatus } from "@/src/entities/dashboard/rsi-pivot/divergence";
import { formatCandlePrice } from "@/src/shared/lib/format";
import { barDateFormat, CHART_TIMEFRAMES, type ChartTimeframe } from "@/src/entities/dashboard/timeframe";
import { RSI_COLORS } from "./rsiPivotStudy";

const RSI_STATE_LABELS: Record<TrendState, string> = {
  NO_VALID_TRENDLINE: "저항선 없음",
  TWO_TOUCH: "두 번째 터치 확정",
  APPROACHING_THIRD_TOUCH: "세 번째 터치 직전",
  THIRD_TOUCH_CONTACT: "세 번째 터치",
  THIRD_TOUCH_CONFIRMED: "세 번째 피벗 확정",
  THIRD_TOUCH_REJECTED: "세 번째 터치 후 하락",
  APPROACHING_REPEAT: "접근",
  REPEAT_CONTACT: "접촉",
  REPEAT_REJECTED: "접촉 후 되밀림",
  REPEAT_CONFIRMED: "피벗 확정",
  BREAKOUT_CANDIDATE: "상향 돌파 후보",
  BREAKOUT_CONFIRMED: "상향 돌파 확정",
  INVALIDATED: "저항선 무효",
};

export function rsiStateLabel(state: TrendState, count: number) {
  const label = RSI_STATE_LABELS[state];
  if (state === "APPROACHING_REPEAT") return `${count + 1}차 ${label}`;
  return state.startsWith("REPEAT_") ? `${count}차 ${label}` : label;
}

const SUPPORT_LABELS: Record<SupportFollowUp["state"], string> = {
  TOUCH: "지지선 터치",
  REBOUNDED: "지지선 반등 확인",
  BROKEN: "지지선 하향 이탈",
  RECOVERED: "지지선 복귀",
};
const BREAKOUT_LABELS: Record<BreakoutFollowUp["state"], string> = {
  WAITING: "돌파 유지 확인 대기",
  HOLDING: "돌파 유지",
  FAILED: "돌파 후 재이탈",
  ENDED: "돌파 추적 종료",
};

const BREAKDOWN_LABELS: Record<BreakdownFollowUp["state"], string> = {
  WAITING: "하향 이탈 유지 확인 대기",
  HOLDING: "하향 이탈 유지",
  RECOVERED: "이탈 후 지지선 회복",
  ENDED: "이탈 추적 종료",
};

const NUMBER_FORMAT = new Intl.NumberFormat("ko-KR", { maximumFractionDigits: 2 });
const PERCENT = new Intl.NumberFormat("ko-KR", { style: "percent", maximumFractionDigits: 2 });
const SIGNED_PERCENT = new Intl.NumberFormat("ko-KR", { style: "percent", maximumFractionDigits: 2, signDisplay: "exceptZero" });

export function RsiPivotReadout({ result, currency }: { result: RsiPivotAnalysis; currency: string }) {
  const {
    currentRsi, distance, resistanceValue, state, reasons, signalLine, barTime, barFinalized,
    supportFollowUp, breakoutFollowUp, breakoutStochastic, bearishDivergence, breakdownFollowUp,
  } = result;
  const { timeframe } = result;
  const date = barDateFormat(timeframe);
  const label = CHART_TIMEFRAMES[timeframe];
  const latest = latestDivergenceStatus(result);
  const { higherLow, divergence } = result;
  const lows = result.rsiPivots.confirmed.filter(p => p.kind === "low");
  const candidate = result.rsiPivots.candidates.find(p => p.kind === "low");
  const lastLow = lows.at(-1);
  const supportBreak = latest?.bearish && latest.signal?.confirmedAt && bearishDivergence.supportBreakAt &&
    bearishDivergence.supportBreakAt.time >= latest.signal.confirmedAt.time ? bearishDivergence.supportBreakAt : null;
  const recovery = result.blueSupportRecovery ?? supportFollowUp;
  const supportLine = result.support ?? supportFollowUp?.line;
  const risingStochastic = breakoutStochastic && breakoutStochastic.value > breakoutStochastic.previous ? breakoutStochastic : null;
  const gap = distance === null ? null : Number(Math.abs(distance).toFixed(2));
  return (
    <section className="min-w-0 rounded-xl border border-zinc-800 bg-[#161719] text-xs text-zinc-300 tabular-nums" aria-label="RSI 자동 분석">
      <div className="flex flex-wrap items-center justify-between gap-x-8 gap-y-3 px-3 py-3 sm:px-4">
        <div>
          <div className="mb-1 flex flex-wrap items-center gap-x-2 gap-y-1 text-[11px] text-zinc-400">
            <span className="inline-flex items-center gap-1"><Activity size={13} aria-hidden="true" />RSI 자동 분석 · {DASHBOARD_PIVOT_WIDTH}봉 피벗</span>
            {barTime !== null && <span>{date.format(barTime)} · {barFinalized ? "마감" : "진행"} {label}</span>}
          </div>
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <h3 className="text-base font-semibold text-zinc-100">{rsiStateLabel(state, signalLine?.touches.length ?? 0)}</h3>
            {latest?.bearish && (latest.signal ? (
              <span className="text-rose-300">
                하락 다이버전스 {latest.signal.confirmedAt ? "확정" : "후보"}
              </span>
            ) : <span className="text-zinc-400">하락 다이버전스 무효 · {date.format(latest.time)}</span>)}
          </div>
        </div>
        <dl className="flex flex-wrap gap-x-5 gap-y-2">
          {currentRsi !== null && <div><dt className="text-zinc-400">현재 RSI</dt><dd className="text-base font-semibold text-zinc-100">{NUMBER_FORMAT.format(currentRsi)}</dd></div>}
          {resistanceValue !== null && <div><dt className="text-zinc-400">저항선</dt><dd className="text-base font-semibold text-zinc-100">{NUMBER_FORMAT.format(resistanceValue)}</dd></div>}
          {gap !== null && distance !== null && <div><dt className="text-zinc-400">저항선 대비</dt>
            <dd className="text-base font-semibold text-sky-300">{gap === 0 ? "동일" : `${NUMBER_FORMAT.format(gap)}p ${distance < 0 ? "위" : "아래"}`}</dd>
          </div>}
        </dl>
      </div>
      {(lastLow || candidate) && (
        <div className="flex flex-wrap gap-x-5 gap-y-1 px-3 pb-3 text-zinc-400 sm:px-4">
          {lastLow?.confirmedAt && <span>
            최근 RSI 저점 <b className="text-teal-300">{NUMBER_FORMAT.format(lastLow.value)}</b>
            {" · "}{date.format(lastLow.time)} → {date.format(lastLow.confirmedAt.time)} 확정
          </span>}
          {candidate && <span className="text-amber-300">
            RSI 저점 후보 {NUMBER_FORMAT.format(candidate.value)} · {date.format(candidate.time)} · 확정 대기
          </span>}
        </div>
      )}
      <div className="space-y-1 px-3 pb-3 empty:hidden sm:px-4">
        {[higherLow.candidate, higherLow.confirmed].map(rise => rise && (
          <p key={rise.second.time} className="flex flex-wrap gap-x-2">
            <strong className="text-teal-300">RSI 저점 상승 {rise.second.confirmedAt ? "확정" : "후보"}</strong>
            <span>{NUMBER_FORMAT.format(rise.first.value)} → {NUMBER_FORMAT.format(rise.second.value)}</span>
            <span className="text-zinc-400">{date.format(rise.first.time)} → {date.format(rise.second.time)}</span>
          </p>
        ))}
        {[divergence.candidate, divergence.confirmed].map(signal => signal && (
          <DivergenceBasis key={signal.second.rsi.time} timeframe={timeframe} signal={signal} />
        ))}
        {divergence.invalidatedAt && <p className="text-zinc-400">
          상승 다이버전스 무효 · {date.format(divergence.invalidatedAt.time)} 기준 저점 이탈
        </p>}
      </div>
      <div className="space-y-1 px-3 pb-3 text-zinc-400 empty:hidden sm:px-4">
        {signalLine && <p className="text-sky-300">
          {signalLine.endedAt ? "종료된 저항선" : "저항선"} · 접촉 {signalLine.touches.length}회 · 돌파 시도 {signalLine.attempts}회
          {signalLine.endedAt && ` · ${date.format(signalLine.endedAt.time)} 종료`}
        </p>}
        {supportLine && <p className="text-teal-300">지지선 · 접촉 {supportLine.touches.length}회
          {supportLine.state === "APPROACHING_REPEAT" || supportLine.state === "APPROACHING_THIRD_TOUCH"
            ? ` · L${supportLine.touches.length + 1} 접근` : ""}
        </p>}
        {result.priceContext && <MarketEvidence context={result.priceContext} timeframe={timeframe} currency={currency}
          title={result.breakoutContext?.time === barTime ? "현재 · RSI 돌파 시점" : "현재"} />}
        {result.breakoutContext && result.breakoutContext.time !== barTime &&
          <MarketEvidence context={result.breakoutContext} timeframe={timeframe} currency={currency} title="RSI 돌파 시점" />}
      </div>
      {(breakoutFollowUp || breakdownFollowUp) && (
        <div aria-label="RSI 신호 추적" className={`grid gap-2 px-3 pb-3 sm:px-4 ${breakoutFollowUp && breakdownFollowUp ? "md:grid-cols-2" : ""}`}>
          {breakoutFollowUp && <ProgressCard timeframe={timeframe} followUp={breakoutFollowUp} currency={currency} />}
          {breakdownFollowUp && <ProgressCard timeframe={timeframe} followUp={breakdownFollowUp} currency={currency} />}
        </div>
      )}
      {(recovery || supportBreak || risingStochastic) && (
        <ul aria-label="관련 신호" className="space-y-1.5 px-3 pb-3 sm:px-4">
          {supportFollowUp && <li className="flex flex-wrap items-baseline gap-x-2">
            <strong className={supportFollowUp.state === "BROKEN" ? "text-amber-300" : "text-teal-300"}>{SUPPORT_LABELS[supportFollowUp.state]}</strong>
            <span className="text-zinc-400">{date.format(supportFollowUp.event.time)}{!supportFollowUp.finalized && ` · 진행 ${label}`}</span>
          </li>}
          {recovery?.l3Candidate && <li role="status" className="flex flex-wrap items-baseline gap-x-2">
            <strong className="text-emerald-300">{result.blueSupportRecovery && "파란색 L1·L2 · "}L3 후보 · 지지선 회복</strong>
            <span>저점 {date.format(recovery.l3Candidate.time)} · RSI {NUMBER_FORMAT.format(recovery.l3Candidate.value)}</span>
            <span className="text-emerald-200">{date.format(recovery.event.time)} 마감 · 진입 검토</span>
          </li>}
          {supportBreak && <li className="flex flex-wrap items-baseline gap-x-2">
            <strong className="text-rose-300">하락 다이버전스 확정 + RSI 지지선 하향 이탈</strong>
            <span className="text-zinc-400">{date.format(supportBreak.time)}</span>
          </li>}
          {risingStochastic && <li className="flex flex-wrap items-baseline gap-x-2">
            <strong className="text-lime-300">%K 상승 동행</strong>
            <span>{NUMBER_FORMAT.format(risingStochastic.previous)} → {NUMBER_FORMAT.format(risingStochastic.value)}</span>
            <span className="text-zinc-400">{date.format(risingStochastic.time)}{!risingStochastic.finalized && ` · 진행 ${label}`}</span>
          </li>}
        </ul>
      )}
      <details className="group border-t border-zinc-800">
        <summary className="flex cursor-pointer list-none items-center justify-between rounded-b-xl px-3 py-2.5 font-medium text-zinc-400 hover:bg-white/5 hover:text-zinc-100 focus-visible:outline-sky-400 sm:px-4 [&::-webkit-details-marker]:hidden">
          판단 근거 및 기준점<ChevronDown size={14} aria-hidden="true" className="transition-transform group-open:rotate-180" />
        </summary>
        <div className="space-y-2 px-3 pb-3 leading-relaxed sm:px-4">
          {signalLine && <LineHistory line={signalLine} timeframe={timeframe} upper />}
          {supportLine && <LineHistory line={supportLine} timeframe={timeframe} upper={false} />}
          {result.supportHistory.filter(line => line !== supportLine).map(line =>
            <LineHistory key={`low-${line.start.time}-${line.end.time}`} line={line} timeframe={timeframe} upper={false} />)}
          {result.resistanceHistory.filter(line => line !== signalLine).map(line =>
            <LineHistory key={`${line.start.time}-${line.end.time}`} line={line} timeframe={timeframe} upper />)}
          {lows.length > 0 && <ul aria-label="RSI 저점과 확정 시점" className="max-h-36 overflow-y-auto text-zinc-400">
            {lows.slice().reverse().map(low => (
              <li key={low.time}>
                {date.format(low.time)} 저점 {NUMBER_FORMAT.format(low.value)}
                {low.confirmedAt && ` → ${date.format(low.confirmedAt.time)} 확정`}
              </li>
            ))}
          </ul>}
          {reasons.length > 0 && <ul className="list-disc space-y-1 pl-4 marker:text-zinc-500">{reasons.map(reason => <li key={reason}>{reason}</li>)}</ul>}
          {signalLine && (
            <p style={{ color: RSI_COLORS.resistance }}>
              저항선 {date.format(signalLine.start.time)} ({NUMBER_FORMAT.format(signalLine.start.value)})
              {" → "}{date.format(signalLine.end.time)} ({NUMBER_FORMAT.format(signalLine.end.value)})
              {" · "}{date.format(signalLine.formedAt.time)} 확정 · 독립 터치 {signalLine.touches.length}회
              {signalLine.endedAt && ` · ${date.format(signalLine.endedAt.time)} 종료`}
            </p>
          )}
          {supportLine && (
            <p style={{ color: RSI_COLORS.support }}>
              상승 지지선 {date.format(supportLine.start.time)} → {date.format(supportLine.end.time)}
            </p>
          )}
          {latest?.bearish && latest.signal && <DivergenceBasis timeframe={timeframe} signal={latest.signal} />}
        </div>
      </details>
    </section>
  );
}

function ProgressCard({ followUp, currency, timeframe }: { timeframe: ChartTimeframe; followUp: BreakoutFollowUp | BreakdownFollowUp; currency: string }) {
  const date = barDateFormat(timeframe);
  const label = CHART_TIMEFRAMES[timeframe];
  const { confirmedAt, event, confirmationClose } = followUp;
  const up = "pricePeak" in followUp;
  const extreme = up ? followUp.pricePeak : followUp.priceLow;
  const change = extreme && confirmationClose > 0 ? extreme.value / confirmationClose - 1 : null;
  const Icon = up ? TrendingUp : TrendingDown;
  return (
    <section className="min-w-0 rounded-lg border border-zinc-800 bg-[#101113] px-3 py-2.5">
      <header className="flex flex-wrap items-center justify-between gap-x-2 gap-y-1">
        <h4 className="inline-flex items-center gap-1.5 font-medium text-zinc-200">
          <Icon size={15} aria-hidden="true" className={up ? "text-sky-300" : "text-rose-300"} />
          {up ? "상향 돌파 기록" : "하향 이탈 기록"}
        </h4>
        <span className="text-[11px] text-zinc-400">확정 {date.format(confirmedAt.time)}</span>
      </header>
      <div className="mt-2 flex flex-wrap items-baseline gap-x-2">
        <strong className="font-semibold text-zinc-100">{up ? BREAKOUT_LABELS[followUp.state] : BREAKDOWN_LABELS[followUp.state]}</strong>
        <span className="text-zinc-400">{date.format(event.time)}</span>
      </div>
      {extreme && <div className="mt-2 border-t border-zinc-800 pt-2">
        <div className="flex flex-wrap items-baseline gap-x-2">
          <span className="text-zinc-300">{up ? "돌파 후 주가 최고가" : "이탈 후 주가 최저가"}</span>
          <strong className="text-sm font-semibold text-zinc-100">{formatCandlePrice(extreme.value, currency)}</strong>
        </div>
        <div className="mt-0.5 flex flex-wrap items-baseline gap-x-2 text-[11px] text-zinc-400">
          <span>{date.format(extreme.time)}{!extreme.finalized && ` · 진행 ${label}`}</span>
          {change !== null && <span>확정 봉 종가 대비 <b className={change > 0 ? "text-red-300" : change < 0 ? "text-blue-300" : "text-zinc-300"}>{SIGNED_PERCENT.format(change)}</b></span>}
        </div>
      </div>}
    </section>
  );
}

function DivergenceBasis({ signal, timeframe }: { signal: DivergenceSignal; timeframe: ChartTimeframe }) {
  const date = barDateFormat(timeframe);
  const { first, second } = signal;
  const bearish = first.rsi.kind === "high";
  const pivot = bearish ? "고점" : "저점";
  const priceChange = Math.abs(second.price.value - first.price.value) / first.price.value;
  const rsiChange = Math.abs(second.rsi.value - first.rsi.value);
  return (
    <p style={{ color: bearish ? RSI_COLORS.bearish : RSI_COLORS.divergence }}>
      {bearish ? "하락" : "상승"} 다이버전스 {signal.confirmedAt ? `확정 · ${date.format(signal.confirmedAt.time)}` : "후보 · 피벗 확정 대기"}
      {` · 주가 ${pivot} `}{NUMBER_FORMAT.format(first.price.value)} → {NUMBER_FORMAT.format(second.price.value)}
      {" · "}{date.format(first.price.time)} → {date.format(second.price.time)}
      {" ("}{PERCENT.format(priceChange)} {bearish ? "상승" : "하락"})
      {` · RSI ${pivot} `}{NUMBER_FORMAT.format(first.rsi.value)} → {NUMBER_FORMAT.format(second.rsi.value)}
      {" · "}{date.format(first.rsi.time)} → {date.format(second.rsi.time)}
      {" ("}{NUMBER_FORMAT.format(rsiChange)}p {bearish ? "하락" : "상승"})
    </p>
  );
}

function MarketEvidence({ context, title, timeframe, currency }: {
  context: PriceContext; title: string; timeframe: ChartTimeframe; currency: string;
}) {
  const date = barDateFormat(timeframe);
  const { previousHigh, priceState, traversal, k } = context;
  const status = priceState === "crossed" ? "돌파" : priceState === "above" ? "상회 유지" : "미돌파";
  return (
    <div className="flex flex-wrap gap-x-3 gap-y-1">
      <span>{title} · {date.format(context.time)} {context.finalized ? "마감" : "진행 중"}</span>
      {previousHigh ? (
        <span className={priceState === "crossed" ? "text-lime-300" : "text-zinc-300"}>
          전고점 {status}{!context.finalized && " (잠정)"} · {date.format(previousHigh.time)} 고가 {formatCandlePrice(previousHigh.value, currency)}
          {" / "}{context.finalized ? "종가" : "현재가"} {formatCandlePrice(context.close, currency)}
        </span>
      ) : <span>확정 전고점 없음</span>}
      {k !== null && <span>%K {NUMBER_FORMAT.format(k)}</span>}
      {traversal && <span>최근 %K {traversal.direction === "up" ? "20 이하 → 80 이상" : "80 이상 → 20 이하"}
        {" · "}{date.format(traversal.start)} ~ {date.format(traversal.end)}
        {" · "}{traversal.bars}봉 · 역방향 {traversal.reversals}봉
      </span>}
    </div>
  );
}

function LineHistory({ line, upper, timeframe }: { line: Trendline; upper: boolean; timeframe: ChartTimeframe }) {
  const date = barDateFormat(timeframe);
  const labels = {
    approach: "접근", contact: "접촉", reaction: upper ? "되밀림" : "반등", pivot: "피벗 확정",
    attempt: upper ? "돌파 시도" : "이탈 시도", return: "복귀", break: upper ? "돌파 확정" : "이탈 확정",
  };
  if (!line.events.length) return null;
  return (
    <details>
      <summary className="cursor-pointer text-zinc-300">
        {line.endedAt && "종료된 "}{upper ? "저항선" : "지지선"} {date.format(line.start.time)} → {date.format(line.end.time)} · 사건 {line.events.length}건
      </summary>
      <ol className="max-h-40 overflow-y-auto text-zinc-400">
        {line.events.map(({ time, value, lineValue, ordinal, finalized, kind, ledPreviously }) => (
          <li key={`${time}-${kind}`}>
            {date.format(time)} · {ordinal}차 {labels[kind]}{!finalized && " (잠정)"}
            {" · "}RSI {NUMBER_FORMAT.format(value)} / 선 {NUMBER_FORMAT.format(lineValue)}
            {" · "}{NUMBER_FORMAT.format(value - lineValue)}p
            {ledPreviously && <span className="text-zinc-300"> · 직전 봉 대표선</span>}
          </li>
        ))}
      </ol>
    </details>
  );
}
