"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import type { InputValue, Vela } from "@luxalgo/vela";
import type { DailyCandle, LiveChartState, LiveChartTrade } from "@/src/entities/dashboard/model";
import { getMinuteCandles } from "@/src/entities/dashboard/api";
import { CHART_TIMEFRAMES, barDateFormat, type ChartTimeframe } from "@/src/entities/dashboard/timeframe";
import type { RsiPivotAnalysis } from "@/src/entities/dashboard/rsi-pivot/model";
import { formatCandlePrice } from "@/src/shared/lib/format";
import { FIBONACCI_ANCHORS, type AnchorKey } from "@/src/entities/dashboard/fibonacciAnchors";
import { FIBONACCI_LEVELS } from "@/src/entities/dashboard/fibonacci";
import { bindFibonacciStudy, fibonacciStudy, FIBONACCI_DEFAULTS, type FibonacciOptions, type FibonacciReadout } from "./fibonacciStudy";
import { bindChartDrawingStorage } from "./chartDrawingStorage";
import { bindMidpoint, MIDPOINT_TYPE, midpointStudy } from "./midpointStudy";
import { CHART_STUDIES, registerChartStudies } from "./chartStudies";
import { createLiveChartFeed } from "./liveChartFeed";
import type { DashboardPineEngine } from "./pineEngine";
import { RsiPivotReadout } from "./RsiPivotReadout";
import { bindRsiPivotStudy, RSI_STUDY_TYPE } from "./rsiPivotStudy";
import { ChartControls } from "./ChartControls";

const PRICE_DIRECTION_COLORS = { upColor: "#f04452", downColor: "#3182f6" };
const DEFAULT_LOG_SCALE = true;
const RUN_TIMEOUT_MS = 12_000;
const TRADE_DATE_FORMAT = new Intl.DateTimeFormat("ko-KR", { dateStyle: "long", timeZone: "UTC" });
const TRADE_TIME_FORMAT = new Intl.DateTimeFormat("ko-KR", { timeStyle: "medium", timeZone: "Asia/Seoul" });
const LIVE_STATUS: Record<LiveChartState, string> = {
  CONNECTING: "실시간 연결 중…",
  LIVE: "실시간 연결 · 체결 대기",
  RECONNECTING: "실시간 재연결 중…",
  PAUSED: "다른 화면에서 실시간 조회 중",
  DISABLED: "실시간 사용 안 함",
  REJECTED: "이 종목의 실시간 시세를 사용할 수 없음",
  UNAVAILABLE: "실시간 연결 실패",
};
const PERCENT_FORMAT = new Intl.NumberFormat("ko-KR", {
  style: "percent", minimumFractionDigits: 2, maximumFractionDigits: 2,
});
const FIBONACCI_TOOL = "fibretracement";
const FIBONACCI_GUIDE_COLOR = "#67e8f9";
const PRICE_PANE_HEIGHT = 340;
const STOCHASTIC_PANE_HEIGHT = 100;
const DEFAULT_PANE_HEIGHTS: Partial<Record<string, number>> = {
  price: PRICE_PANE_HEIGHT,
  [RSI_STUDY_TYPE]: 175,
  "dashboard-stochastic-short": STOCHASTIC_PANE_HEIGHT,
  "dashboard-stochastic-medium": STOCHASTIC_PANE_HEIGHT,
  "dashboard-stochastic-long": STOCHASTIC_PANE_HEIGHT,
};
const DEFAULT_STUDY_PANE_HEIGHT = 101;
// These fixed dimensions belong to Vela's native renderer, outside the pane weights.
const TIME_AXIS_HEIGHT = 22;
const COLLAPSED_PANE_HEIGHT = 26;
const PINE_INDICATOR_ID = "dashboard-pine";
const DEFAULT_PINE_SCRIPT = `//@version=6
indicator("지지·저항 재현 후보 v1", overlay = true, precision = 4)

// showS1 = input.bool(true, "저항 · 이중상단", group = "신호 표시")
// showS2 = input.bool(true, "지지 · 이중하단", group = "신호 표시")
// showS3 = input.bool(true, "지지 · 평균상승", group = "신호 표시")
// showS4 = input.bool(true, "저항 · 평균하락", group = "신호 표시")
// confirmedOnly = input.bool(false, "봉 마감 후에만 표시", group = "신호 표시", tooltip = "기본값은 진행 중인 봉도 계산합니다. 원본의 실시간 신호 확정 방식은 아직 미검증입니다.")
showBands = input.bool(false, "계산 밴드와 20일선 표시", group = "비교 도구")

float mean4 = ta.sma(open, 4)
float deviation4 = ta.stdev(open, 4, true)
float mean20 = ta.sma(close, 20)
float deviation20 = ta.stdev(close, 20, true)
float upper4 = mean4 + 4.0 * deviation4
float lower4 = mean4 - 4.0 * deviation4
float upper20 = mean20 + 2.0 * deviation20
float lower20 = mean20 - 2.0 * deviation20
float slope20 = mean20 - mean20[1]
// bool readyBands = not na(upper4) and not na(upper20)
// bool readySlope = not na(lower4) and not na(slope20)

// bool s1 = readyBands and high >= upper4 and high >= upper20
// bool s2 = readyBands and low <= lower4 and low <= lower20
// bool s3 = readySlope and low <= lower4 and slope20 > 0
// bool s4 = readySlope and high >= upper4 and slope20 < 0
// bool timingOK = not confirmedOnly or barstate.isconfirmed

// plotshape(showS1 and timingOK and s1, title = "이중상단 저항 표시", style = shape.labeldown, location = location.abovebar, color = color.red, text = "저항 이중상단", textcolor = color.white, size = size.tiny)
// plotshape(showS2 and timingOK and s2, title = "이중하단 지지 표시", style = shape.labelup, location = location.belowbar, color = color.green, text = "지지 이중하단", textcolor = color.white, size = size.tiny)
// plotshape(showS3 and timingOK and s3, title = "평균상승 지지 표시", style = shape.labelup, location = location.belowbar, color = color.teal, text = "지지 평균상승", textcolor = color.white, size = size.tiny)
// plotshape(showS4 and timingOK and s4, title = "평균하락 저항 표시", style = shape.labeldown, location = location.abovebar, color = color.orange, text = "저항 평균하락", textcolor = color.white, size = size.tiny)

// plot(readyBands ? (s1 ? 1 : 0) : na, "이중상단 원시 신호", display = display.data_window)
// plot(readyBands ? (s2 ? 1 : 0) : na, "이중하단 원시 신호", display = display.data_window)
// plot(readySlope ? (s3 ? 1 : 0) : na, "평균상승 원시 신호", display = display.data_window)
// plot(readySlope ? (s4 ? 1 : 0) : na, "평균하락 원시 신호", display = display.data_window)
plot(upper4, "4봉 시가 상단", display = display.data_window)
plot(lower4, "4봉 시가 하단", display = display.data_window)
plot(upper20, "20봉 종가 상단", display = display.data_window)
plot(lower20, "20봉 종가 하단", display = display.data_window)
plot(mean20, "20봉 종가 평균", display = display.data_window)
plot(slope20, "20봉 평균 변화", display = display.data_window)

plot(showBands ? upper4 : na, "4봉 상단선", color = color.orange)
plot(showBands ? lower4 : na, "4봉 하단선", color = color.teal)
plot(showBands ? upper20 : na, "20봉 상단선", color = color.red)
plot(showBands ? lower20 : na, "20봉 하단선", color = color.green)
plot(showBands ? mean20 : na, "20봉 평균선", color = color.gray)`;

interface StockChartWorkspaceProps {
  symbol: string;
  name?: string;
  candles: DailyCandle[];
}

interface StudyPreferences {
  visible: string[];
  inputs: Map<string, Record<string, InputValue>>;
  rsiAuto: boolean;
  midpoint: boolean;
  waves: FibonacciOptions;
}

export function StockChartWorkspace(props: StockChartWorkspaceProps) {
  const [selection, setSelection] = useState<{
    timeframe: ChartTimeframe; candles: DailyCandle[]; requestedAt?: number; preferences?: StudyPreferences;
  }>({ timeframe: "1D", candles: props.candles });
  const [pending, setPending] = useState<ChartTimeframe | null>(null);
  const [lookupError, setLookupError] = useState("");
  const request = useRef<AbortController | null>(null);
  useEffect(() => () => request.current?.abort(), []);

  async function changeTimeframe(next: ChartTimeframe, preferences: StudyPreferences) {
    request.current?.abort();
    setPending(null);
    setLookupError("");
    if (next === selection.timeframe) return;
    if (next === "1D") {
      setSelection({ timeframe: next, candles: props.candles, preferences });
      return;
    }
    const controller = new AbortController();
    request.current = controller;
    setPending(next);
    try {
      const snapshot = await getMinuteCandles(props.symbol, next, controller.signal);
      if (controller.signal.aborted) return;
      if (!snapshot.candles.length) throw new Error("해당 종목의 분봉 데이터가 없습니다.");
      const candles = snapshot.candles.map(({ timestamp, ...bar }) => ({ ...bar, tradeDate: timestamp }));
      setSelection({ timeframe: next, candles, requestedAt: snapshot.requestedAt, preferences });
    } catch (cause) {
      if (!controller.signal.aborted) setLookupError(formatError(cause, `${CHART_TIMEFRAMES[next]} 조회 실패.`));
    } finally {
      if (!controller.signal.aborted) setPending(null);
    }
  }

  return <ChartView key={selection.timeframe} symbol={props.symbol} name={props.name} {...selection}
    pending={pending} lookupError={lookupError} onTimeframe={changeTimeframe} />;
}

function ChartView({ symbol, name, candles, timeframe, requestedAt, preferences, pending, lookupError, onTimeframe }:
  StockChartWorkspaceProps & {
    timeframe: ChartTimeframe; requestedAt?: number; preferences?: StudyPreferences; pending: ChartTimeframe | null;
    lookupError: string; onTimeframe: (next: ChartTimeframe, preferences: StudyPreferences) => void;
  }) {
  const timeframeLabel = CHART_TIMEFRAMES[timeframe];
  const drawingKey = timeframe === "1D" ? symbol : `${symbol}:${timeframe}m`;
  const host = useRef<HTMLDivElement>(null);
  const chart = useRef<Vela | null>(null);
  const studyInputs = useRef(preferences?.inputs ?? new Map<string, Record<string, InputValue>>());
  const rsiStudy = useRef<ReturnType<typeof bindRsiPivotStudy> | null>(null);
  const fibStudy = useRef<ReturnType<typeof bindFibonacciStudy> | null>(null);
  const fibOptionsRef = useRef(preferences?.waves ?? FIBONACCI_DEFAULTS);
  const [fibOptions, setFibOptions] = useState(preferences?.waves ?? FIBONACCI_DEFAULTS);
  const [midpointText, setMidpointText] = useState("");
  const [manualFib, setManualFib] = useState(false);
  const [fibEditError, setFibEditError] = useState("");
  const [fibTarget, setFibTarget] = useState<AnchorKey | "">("");
  const fibTargetRef = useRef<AnchorKey | "">("");
  const [fibSummary, setFibSummary] = useState<FibonacciReadout>({ points: {}, notice: "", log: DEFAULT_LOG_SCALE });
  const [ready, setReady] = useState(false);
  const [error, setError] = useState("");
  const [drawingStorageError, setDrawingStorageError] = useState("");
  const [hovered, setHovered] = useState<{ candle: DailyCandle; previous?: DailyCandle } | null>(null);
  const [liveState, setLiveState] = useState<LiveChartState>("CONNECTING");
  const [latestTrade, setLatestTrade] = useState<LiveChartTrade | null>(null);
  const [visibleStudies, setVisibleStudies] = useState<string[]>([]);
  const [chartHeight, setChartHeight] = useState(PRICE_PANE_HEIGHT + TIME_AXIS_HEIGHT);
  const [rsiAutoEnabled, setRsiAutoEnabled] = useState(preferences?.rsiAuto ?? true);
  const [rsiAnalysis, setRsiAnalysis] = useState<RsiPivotAnalysis | null>(null);
  const rsiVisible = visibleStudies.includes(RSI_STUDY_TYPE);

  const selectFibTarget = useCallback((target: AnchorKey | "") => {
    if (target) {
      chart.current?.drawings.setMode(null);
      chart.current?.drawings.setTool(null);
    }
    fibTargetRef.current = target;
    setFibTarget(target);
    setFibEditError("");
  }, []);

  useEffect(() => {
    const element = host.current;
    if (!element) return;

    let disposed = false;
    const unsubscribe: Array<() => void> = [];
    let resizeObserver: ResizeObserver | undefined;
    let engine: DashboardPineEngine | undefined;
    let cancelPineRun: (() => void) | undefined;
    let hoveredTime: number | null = null;
    let midpoint: ReturnType<typeof bindMidpoint> | undefined;
    const liveChart = createLiveChartFeed(symbol, candles, {
      onState: (state) => { if (!disposed) setLiveState(state); },
      onTrade: (trade) => { if (!disposed) setLatestTrade(trade); },
      onCandle: () => {
        if (!disposed && hoveredTime !== null) setHovered(liveChart.candleAt(hoveredTime));
      },
      onFinalization: () => {
        if (disposed) return;
        rsiStudy.current?.refresh();
        fibStudy.current?.refresh();
        midpoint?.refresh();
      },
    }, timeframe, requestedAt);

    async function applyPine(instance: Vela) {
      let timer: number | undefined;
      try {
        const { DashboardPineEngine } = await import("./pineEngine");
        if (disposed) return;
        engine = new DashboardPineEngine();
        instance.registerEngine("pine", engine);

        const timeout = new Promise<never>((_, reject) => {
          timer = window.setTimeout(() => reject(new Error("Pine 스크립트 실행 시간이 초과되었습니다.")), RUN_TIMEOUT_MS);
          cancelPineRun = () => reject(new Error("Pine 실행을 취소했습니다."));
        });
        const result = await Promise.race([
          instance.runIndicator(DEFAULT_PINE_SCRIPT, { id: PINE_INDICATOR_ID }),
          timeout,
        ]);
        if (disposed) return;
        if (!result.ok || !result.handle) throw result.error ?? new Error("스크립트 실행 결과가 없습니다.");
      } catch (cause) {
        if (disposed) return;
        instance.indicators().find(({ id }) => id === PINE_INDICATOR_ID)?.remove();
        engine?.terminate();
        engine = undefined;
        setError(formatError(cause, "기본 Pine 지표를 적용하지 못했습니다."));
      } finally {
        window.clearTimeout(timer);
        cancelPineRun = undefined;
      }
    }

    async function mountChart(container: HTMLDivElement) {
      try {
        const [{ Vela, registerLocale }, { default: ko }, nativeRegistry] = await Promise.all([
          import("@luxalgo/vela"),
          import("@luxalgo/vela/locales/ko"),
          import("@luxalgo/vela/plugin"),
        ]);
        if (disposed) return;
        registerLocale(ko);
        const instance = new Vela(container, {
          symbol,
          timeframe,
          priceStyle: "candles",
          logScale: DEFAULT_LOG_SCALE,
          height: "100%",
          live: true,
          locale: "ko",
          theme: "dark",
          ...PRICE_DIRECTION_COLORS,
          volume: false,
          drawings: {
            groups: [
              { id: "lines", label: "선", tools: ["trendline", "parallelchannel"] },
              { id: "fibonacci", label: "피보나치", tools: [FIBONACCI_TOOL] },
              { id: "horizontal-line", label: "수평선", tools: ["hline"] },
            ],
          },
        }, { dataFeed: liveChart.feed });
        chart.current = instance;
        if (timeframe !== "1D") instance.renderer.set("timezone", "Asia/Seoul");
        instance.drawings.setToolDefaults({
          [FIBONACCI_TOOL]: {
            style: { lineWidth: 2 },
            props: { levels: FIBONACCI_LEVELS, reverse: false, showPrices: true, showRatios: true, background: true },
          },
        });
        registerChartStudies(nativeRegistry);
        nativeRegistry.registerNativeIndicator(fibonacciStudy);
        const fibBinding = bindFibonacciStudy(instance, drawingKey, {
          timeframe,
          options: fibOptionsRef.current, currency: candles.at(-1)?.currency ?? "",
          timing: liveChart.analysisTiming, report: setFibSummary, reportManual: setManualFib, reportError: setFibEditError,
        });
        fibStudy.current = fibBinding;
        unsubscribe.push(fibBinding.stop);
        instance.addNativeIndicator(fibonacciStudy.type);
        if (timeframe === "1D") {
          nativeRegistry.registerNativeIndicator(midpointStudy);
          midpoint = bindMidpoint(instance, {
            currency: candles.at(-1)?.currency ?? "", timing: liveChart.analysisTiming, report: setMidpointText,
          });
          unsubscribe.push(midpoint.stop);
          if (preferences?.midpoint ?? true) instance.addNativeIndicator(MIDPOINT_TYPE);
        }
        const rsiBinding = bindRsiPivotStudy(instance, liveChart.analysisTiming, setRsiAnalysis);
        rsiStudy.current = rsiBinding;
        if (preferences && !preferences.rsiAuto) rsiBinding.setEnabled(false);
        unsubscribe.push(rsiBinding.stop);
        instance.addNativeIndicator("volume", { inputs: PRICE_DIRECTION_COLORS });
        let initializedPaneIds = new Set<string>();
        const refreshStudies = () => {
          const indicators = instance.indicators();
          const visible = indicators.flatMap(({ nativeType, visible }) => visible && nativeType ? [nativeType] : []);
          const panes = instance.panes.list();
          setVisibleStudies(visible);

          const newPanes = panes.filter(({ id }) => !initializedPaneIds.has(id));
          // Mark each pane before setHeightWeight emits pane:changed. Existing panes keep manual sizes.
          initializedPaneIds = new Set(panes.map(({ id }) => id));
          for (const { id, kind, indicators: paneIndicators } of newPanes) {
            const type = kind === "price" ? kind : indicators.find((indicator) =>
              paneIndicators.some(({ id }) => id === indicator.id))?.nativeType;
            const height = DEFAULT_PANE_HEIGHTS[type ?? ""] ?? DEFAULT_STUDY_PANE_HEIGHT;
            instance.panes.setHeightWeight(id, height);
          }
          // Matching the plot height to the sum of weights makes each weight one pixel.
          const plotHeight = instance.panes.list().reduce((height, pane) =>
            height + (pane.collapsed ? COLLAPSED_PANE_HEIGHT : pane.heightWeight ?? DEFAULT_STUDY_PANE_HEIGHT), 0);
          setChartHeight(Math.round(plotHeight) + TIME_AXIS_HEIGHT);
        };
        unsubscribe.push(
          instance.renderer.onClick(({ time, paneKind }) => {
            const target = fibTargetRef.current;
            if (!target || paneKind !== "price" || time === null) return;
            const candle = liveChart.candleAt(time)?.candle;
            if (!candle) return;
            const error = fibBinding.move(target, { ...candle, time });
            if (error) setFibEditError(error);
            else selectFibTarget("");
          }),
          instance.on("drawing:mode", ({ mode }) => {
            if (mode && fibTargetRef.current) selectFibTarget("");
          }),
          instance.on("drawing:tool", ({ type }) => {
            if (type && fibTargetRef.current) selectFibTarget("");
            instance.renderer.set("crosshairOverride", type === FIBONACCI_TOOL
              ? { color: FIBONACCI_GUIDE_COLOR, width: 2, opacity: 0.85, style: "dashed" }
              : null);
          }),
          instance.on("drawing:draft", ({ doc }) => {
            if (doc && doc.type !== FIBONACCI_TOOL) return;
            // Paint the guide after Vela finishes this frame, using its snapped draft anchors.
            queueMicrotask(() => {
              if (disposed) return;
              instance.drawings.setExternalGhost(doc && {
                ...doc,
                type: "trendline",
                style: { lineColor: FIBONACCI_GUIDE_COLOR, lineWidth: 3, lineStyle: "solid", arrowRight: true },
              });
            });
          }),
          instance.renderer.onCrosshairMove(({ ohlc, paneId }) => {
            const time = paneId ? ohlc?.time ?? null : null;
            if (time !== hoveredTime) {
              hoveredTime = time;
              setHovered(time === null ? null : liveChart.candleAt(time));
            }
          }),
          instance.on("indicator:added", refreshStudies),
          instance.on("indicator:visibility", refreshStudies),
          instance.on("indicator:inputs", ({ id }) => {
            const handle = instance.indicators().find((indicator) => indicator.id === id);
            if (handle?.nativeType) studyInputs.current.set(handle.nativeType, handle.inputValues());
          }),
          instance.on("pane:changed", refreshStudies),
          instance.on("indicator:removed", refreshStudies),
        );
        for (const { type, defaultVisible } of CHART_STUDIES) {
          if (preferences ? preferences.visible.includes(type) : defaultVisible) {
            instance.addNativeIndicator(type, { inputs: studyInputs.current.get(type) });
          }
        }
        resizeObserver = new ResizeObserver(() => instance.resize());
        resizeObserver.observe(container);
        await instance.ready();
        if (!disposed) {
          unsubscribe.push(bindChartDrawingStorage(instance, drawingKey, setDrawingStorageError));
          refreshStudies();
          setReady(true);
          void applyPine(instance);
        }
      } catch (cause) {
        if (!disposed) setError(formatError(cause, "차트를 불러오지 못했습니다."));
      }
    }

    void mountChart(element);
    return () => {
      disposed = true;
      unsubscribe.forEach((stop) => stop());
      resizeObserver?.disconnect();
      const instance = chart.current;
      chart.current = null;
      rsiStudy.current = null;
      fibStudy.current = null;
      cancelPineRun?.();
      instance?.destroy();
      engine?.terminate();
    };
  }, [symbol, candles, selectFibTarget, timeframe, drawingKey, requestedAt, preferences]);

  const handleToggleStudy = useCallback((type: string) => {
    const instance = chart.current;
    if (!instance) return;
    const existing = instance.indicators().find(({ nativeType }) => nativeType === type);
    if (existing?.visible) existing.remove();
    else if (existing) existing.setVisible(true);
    else instance.addNativeIndicator(type, { inputs: studyInputs.current.get(type) });
  }, []);

  function configureFib(change: Partial<FibonacciOptions>) {
    selectFibTarget("");
    const options = { ...fibOptionsRef.current, ...change };
    fibOptionsRef.current = options;
    setFibOptions(options);
    fibStudy.current?.configure(options);
  }

  const handleToggleRsiAuto = useCallback(() => {
    const enabled = !rsiAutoEnabled;
    rsiStudy.current?.setEnabled(enabled);
    setRsiAutoEnabled(enabled);
  }, [rsiAutoEnabled]);

  return (
    <div className="flex min-w-0 flex-col gap-4 p-4 sm:p-5">
      <div className="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1 text-xs text-gray-400">
        <p className="flex flex-wrap items-baseline gap-x-2">
          <strong className="text-base text-white">{name ?? symbol}</strong>
          {name && <span>{symbol}</span>}
          <span>{candles.at(-1)?.currency} · {timeframeLabel} {candles.length}개</span>
        </p>
        <p className="flex flex-wrap items-baseline gap-x-2 tabular-nums">
          <span role="status" className={liveState === "LIVE" ? "text-emerald-300" : undefined}>
            {liveState === "LIVE" && latestTrade ? "실시간" : LIVE_STATUS[liveState]}
          </span>
          {latestTrade && (
            <>
              <span>최근 체결 <strong className="text-sm text-white">{formatCandlePrice(latestTrade.price, latestTrade.currency)}</strong></span>
              <time dateTime={new Date(latestTrade.timestamp).toISOString()} title="한국 시간">{TRADE_TIME_FORMAT.format(latestTrade.timestamp)}</time>
            </>
          )}
        </p>
      </div>

      <ChartControls timeframe={timeframe} openStudies={!!preferences} pending={pending} lookupError={lookupError}
        onTimeframe={next => onTimeframe(next, {
          midpoint: timeframe === "1D" ? visibleStudies.includes(MIDPOINT_TYPE) : preferences?.midpoint ?? true,
          visible: visibleStudies, inputs: studyInputs.current, rsiAuto: rsiAutoEnabled, waves: fibOptions })}
        ready={ready} visibleStudies={visibleStudies} onStudy={handleToggleStudy}
        rsiAuto={rsiAutoEnabled && rsiVisible} onRsiAuto={handleToggleRsiAuto}
        onScale={() => fibStudy.current?.toggleScale()}
        waves={fibOptions} onWave={key => configureFib({ [key]: !fibOptions[key] })}
        manual={manualFib} readout={fibSummary} target={fibTarget} onTarget={selectFibTarget}
        onReset={() => {
          selectFibTarget("");
          setFibEditError(fibStudy.current?.reset() ?? "");
        }} />
      {rsiVisible && rsiAutoEnabled && rsiAnalysis && <RsiPivotReadout result={rsiAnalysis} currency={candles.at(-1)?.currency ?? ""} />}

      {timeframe === "1D" && visibleStudies.includes(MIDPOINT_TYPE) && midpointText && (
        <p className="px-1 text-xs tabular-nums text-violet-300">{midpointText}</p>
      )}
      {fibEditError && <p role="alert" className="rounded-md bg-amber-950/40 px-3 py-2 text-xs text-amber-200">{fibEditError}</p>}
      {fibTarget && <div className="flex items-center justify-between gap-3 rounded-md border border-sky-800/70 bg-sky-950/40 px-3 py-2 text-xs text-sky-200">
        <p role="status"><strong>{FIBONACCI_ANCHORS[fibTarget]} 기준점 선택 중</strong> · 아래 가격 차트에서 원하는 캔들을 누르면 해당 봉의 {fibTarget === "bottom" ? "저가" : "고가"}에 맞춰져요.</p>
        <button type="button" onClick={() => selectFibTarget("")} className="shrink-0 rounded px-2 py-1 hover:bg-sky-900">취소</button>
      </div>}
      <div className="relative min-w-0 rounded-md border border-[#2a2a2a] bg-[#101010]">
        <div ref={host} aria-label={`${symbol} ${timeframeLabel} 및 보조지표 차트`} style={{ height: chartHeight }}
          className="stock-chart-workspace w-full" />
        {hovered && <CandleHover {...hovered} timeframe={timeframe} />}
        {!ready && !error && <p role="status" className="pointer-events-none absolute inset-0 grid place-items-center text-sm text-gray-400">차트 불러오는 중…</p>}
      </div>
      {drawingStorageError && <p role="status" className="text-xs text-amber-300">{drawingStorageError}</p>}

      {error && <p role="alert" className="whitespace-pre-wrap break-words text-xs text-red-300">{error}</p>}
    </div>
  );
}

function CandleHover({ candle, previous, timeframe }: { timeframe: ChartTimeframe; candle: DailyCandle; previous?: DailyCandle }) {
  const { tradeDate, close, currency } = candle;
  const previousClose = previous?.currency === currency ? previous.close : 0;
  const change = close - previousClose;
  const changeColor = change > 0 ? PRICE_DIRECTION_COLORS.upColor : change < 0 ? PRICE_DIRECTION_COLORS.downColor : undefined;

  return (
    <div className="pointer-events-none absolute right-16 top-2 z-10 max-w-[calc(100%_-_5rem)] rounded border border-[#353535] bg-[#181818] px-2.5 py-1 text-xs tabular-nums text-gray-100">
      <time dateTime={tradeDate} className="block font-medium">{(timeframe === "1D" ? TRADE_DATE_FORMAT : barDateFormat(timeframe)).format(Date.parse(tradeDate))}</time>
      <p className="mt-0.5 flex flex-wrap items-baseline gap-x-2 gap-y-0.5">
        <strong>{formatCandlePrice(close, currency)}</strong>{" "}
        {previousClose > 0 && (
          <span className="text-gray-300">
            {timeframe === "1D" ? "전 거래일" : "직전 봉"} 대비 <span className="text-gray-200" style={{ color: changeColor }}>{change > 0 ? "+" : ""}{formatCandlePrice(change, currency)} ({PERCENT_FORMAT.format(Math.abs(change / previousClose))})</span>
          </span>
        )}
      </p>
    </div>
  );
}

function formatError(cause: unknown, message: string): string {
  return cause instanceof Error && cause.message ? `${message} ${cause.message}` : message;
}
