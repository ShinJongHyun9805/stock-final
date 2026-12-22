import type { Vela } from "@luxalgo/vela";
import type { DrawingLabel, DrawingLine, getNativeIndicator, registerNativeIndicator } from "@luxalgo/vela/plugin";
import { analyzeRsiPivots } from "@/src/entities/dashboard/rsi-pivot/analyze";
import { DASHBOARD_RSI_SETTINGS, type DivergenceSignal, type L3Recovery, type Point, type RsiPivotAnalysis } from "@/src/entities/dashboard/rsi-pivot/model";
import { barDateFormat } from "@/src/entities/dashboard/timeframe";
import { trendValue } from "@/src/entities/dashboard/rsi-pivot/trendlines";

export const RSI_STUDY_TYPE = "dashboard-rsi";
export const RSI_COLORS = { resistance: "#60a5fa", support: "#2dd4bf", divergence: "#a3e635", bearish: "#fb7185", archived: "#64748b" };

type ChartTiming = { timeframe?: RsiPivotAnalysis["timeframe"]; completedThrough: number; asOf?: number };

interface AnalysisBinding {
  enabled: boolean;
  timing: () => ChartTiming;
  report: (result: RsiPivotAnalysis) => void;
  render?: () => void;
}

const bindings = new WeakMap<Vela["data"], AnalysisBinding>();

export function bindRsiPivotStudy(chart: Vela, timing: AnalysisBinding["timing"], report: AnalysisBinding["report"]) {
  const binding: AnalysisBinding = { enabled: true, timing, report };
  bindings.set(chart.data, binding);
  return {
    setEnabled(enabled: boolean) {
      binding.enabled = enabled;
      binding.render?.();
    },
    refresh: () => binding.render?.(),
    stop: () => bindings.delete(chart.data),
  };
}

export function registerRsiPivotStudy(registry: {
  getNativeIndicator: typeof getNativeIndicator;
  registerNativeIndicator: typeof registerNativeIndicator;
}) {
  const base = registry.getNativeIndicator("rsi");
  if (!base) throw new Error("RSI 지표를 찾을 수 없습니다.");

  registry.registerNativeIndicator({
    type: RSI_STUDY_TYPE,
    title: base.title,
    shortTitle: base.shortTitle,
    paneHint: base.paneHint,
    overlay: base.overlay,
    waitsForHistory: base.waitsForHistory,
    inputsSchema: () => base.inputsSchema(),
    defaultInputs: () => base.defaultInputs(),
    create() {
      const native = base.create();
      let binding: AnalysisBinding | undefined;
      let period = DASHBOARD_RSI_SETTINGS.rsiPeriod;
      const render = () => native.onBars();

      return {
        start(context, inputs) {
          binding = bindings.get(context.data);
          if (binding) binding.render = render;
          period = Number(inputs.length ?? DASHBOARD_RSI_SETTINGS.rsiPeriod);

          native.start({
            ...context,
            emit(output) {
              const series = output.series?.find(({ title, kind }) => title === "RSI" && kind === "line");
              if (!binding?.enabled || !series || !("points" in series)) {
                context.emit({ ...output, lines: [], labels: [] });
                return;
              }
              const bars = context.bars();
              const timing = binding.timing();
              const rsi = series.points.map(({ value }) => value);
              const analysis = analyzeRsiPivots({
                symbol: context.symbol, bars, rsi, ...timing,
                completedThrough: context.live ? timing.completedThrough : Infinity,
              }, { ...DASHBOARD_RSI_SETTINGS, rsiPeriod: period });
              const visuals = analysisVisuals(analysis, bars.at(-1)?.time, bars.length - 1);
              context.emit({ ...output, ...visuals });
              binding.report(analysis);
            },
          }, inputs);
        },
        onBars: render,
        onViewport: (range) => native.onViewport(range),
        setInputs(nextInputs) {
          // The existing RSI settings still drive the same series and its analysis.
          period = Number(nextInputs.length ?? DASHBOARD_RSI_SETTINGS.rsiPeriod);
          native.setInputs(nextInputs);
        },
        suspend() {
          if (binding?.render === render) binding.render = undefined;
          native.suspend();
        },
        resume() {
          if (binding) binding.render = render;
          native.resume();
        },
        stop() {
          if (binding?.render === render) binding.render = undefined;
          native.stop();
        },
      };
    },
  });
}

function analysisVisuals(analysis: RsiPivotAnalysis, time: number | undefined, index: number) {
  const lines: DrawingLine[] = [];
  const labels: DrawingLabel[] = [];
  const { resistance, support, supportFollowUp, breakoutFollowUp, archivedResistance, divergence, bearishDivergence } = analysis;
  const archived = archivedResistance.find((line) => line.state === "BREAKOUT_CONFIRMED");
  if (archived?.endedAt) {
    lines.push(segment("archived-resistance", archived.start, {
      time: archived.endedAt.time, value: trendValue(archived, archived.endedAt.index),
    }, RSI_COLORS.archived, true));
    const through = breakoutFollowUp?.through;
    if (through && through.index > archived.endedAt.index) {
      lines.push(segment("breakout-tracking", {
        time: archived.endedAt.time, value: trendValue(archived, archived.endedAt.index),
      }, { time: through.time, value: trendValue(archived, through.index) }, `${RSI_COLORS.archived}80`, true));
    }
  }

  if (time !== undefined && support) {
    lines.push(segment("support", support.start, { time, value: trendValue(support, index) }, RSI_COLORS.support));
  }
  if (time !== undefined && supportFollowUp && supportFollowUp.line !== support) {
    const tracked = supportFollowUp.line;
    lines.push(segment("support-tracking", tracked.start, {
      time, value: trendValue(tracked, index),
    }, `${RSI_COLORS.support}80`, true));
  }
  if (time !== undefined && resistance) {
    lines.push(segment("resistance", resistance.start, { time, value: trendValue(resistance, index) }, RSI_COLORS.resistance));
  }

  const date = barDateFormat(analysis.timeframe);
  function markContacts(line: NonNullable<typeof resistance>, upper: boolean, historical = false) {
    const prefix = upper ? "H" : "L";
    const name = upper ? "저항선" : "지지선";
    const color = historical ? RSI_COLORS.archived : upper ? RSI_COLORS.resistance : RSI_COLORS.support;
    line.touches.forEach((touch, i) => {
      const point = touch.pivot ?? { ...touch, value: trendValue(line, touch.index) };
      const confirmed = touch.pivot?.confirmedAt;
      const status = confirmed ? `피벗 확정 ${date.format(confirmed.time)}` : "피벗 미확정";
      const text = `${prefix}${i + 1}${confirmed ? "" : "?"}`;
      const style = upper ? "label_down" : "label_up";
      if (labels.some(label => !label.overlay && label.x === point.time && label.style === style)) return;
      labels.push({
        ...anchorLabel(`${name}-${line.start.time}-${line.end.time}-${i}`, point, text,
          `${historical ? "종료된 " : ""}${name} ${i + 1}차 접촉 ${date.format(touch.time)} · ${status}`),
        style, color: `${color}aa`,
      });
    });
  }

  function drawDivergence(signal: DivergenceSignal, id: string, color: string, dashed = false) {
    lines.push(
      segment(`${id}-rsi`, signal.first.rsi, signal.second.rsi, color, dashed),
      segment(`${id}-price`, signal.first.price, signal.second.price, color, dashed, true),
    );
  }
  drawBearishPatterns(analysis, lines, labels);
  let lastLowTime: number | undefined;
  let lowNumber = 0;
  for (const signal of analysis.divergenceHistory) {
    const { first, second } = signal;
    if (first.rsi.kind === "high") continue;
    const id = `divergence-${first.rsi.kind}-${second.rsi.time}-${second.price.time}`;
    drawDivergence(signal, id, RSI_COLORS.divergence);
    const lows = first.rsi.time === lastLowTime ? [second.rsi] : [first.rsi, second.rsi];
    if (lows.length === 2) lowNumber = 0;
    for (const low of lows) {
      lowNumber++;
      const shared = labels.some(label => label.x === low.time && label.y === low.value && label.style === "label_up");
      labels.push({
        ...anchorLabel(`bullish-low-${low.time}`, low, `L${lowNumber}`, `RSI 저점 ${date.format(low.time)} · 확정 ${low.confirmedAt ? date.format(low.confirmedAt.time) : "대기"}`),
        style: shared ? "label_down" : "label_up", color: `${RSI_COLORS.divergence}99`,
      });
    }
    lastLowTime = second.rsi.time;
  }
  for (const rise of [analysis.higherLow.confirmed, analysis.higherLow.candidate]) {
    if (!rise) continue;
    const { first, second } = rise;
    const overlaps = (signal: DivergenceSignal) =>
      signal.first.rsi.time === first.time && signal.second.rsi.time === second.time;
    if (analysis.divergenceHistory.some(overlaps) || (divergence.candidate && overlaps(divergence.candidate))) continue;
    if (support?.start.time === first.time && support.end.time === second.time) continue;
    lines.push(segment(`higher-low-${second.time}`, first, second, RSI_COLORS.support, !second.confirmedAt));
  }
  if (divergence.candidate) drawDivergence(divergence.candidate, "bullish-candidate", RSI_COLORS.divergence, true);
  if (bearishDivergence.candidate) drawDivergence(bearishDivergence.candidate, "bearish-candidate", RSI_COLORS.bearish, true);
  if (bearishDivergence.supportBreakAt && !labels.some(label =>
    label.text === "지지선 이탈" && label.x === bearishDivergence.supportBreakAt?.time)) {
    labels.push({
      ...anchorLabel("bearish-support-break", bearishDivergence.supportBreakAt, "하향 이탈", "하락 다이버전스 확정 + RSI 지지선 하향 이탈"),
      color: RSI_COLORS.bearish,
    });
  }
  for (const pattern of analysis.bearishPatterns) {
    if (pattern.recovery) drawRecovery(labels, `blue-support-${pattern.highs[0].rsi.time}`, pattern.recovery, true);
  }
  if (supportFollowUp?.l3Candidate) {
    drawRecovery(labels, "support", { l3Candidate: supportFollowUp.l3Candidate, event: supportFollowUp.event });
  }
  if (resistance) markContacts(resistance, true);
  if (support) markContacts(support, false);
  if (archived && (!resistance || archived === analysis.signalLine)) markContacts(archived, true, true);
  return { lines, labels };
}

function drawRecovery(labels: DrawingLabel[], id: string, { l3Candidate, event }: L3Recovery, blue = false) {
  // Keep the low above the nearby break label and the recovery below it.
  const occupied = blue || labels.some(label => label.x === l3Candidate.time && label.style === "label_up");
  if (!labels.some(label => label.x === l3Candidate.time && label.text === "L3 후보")) {
    labels.push({
      ...anchorLabel(`${id}-l3-candidate`, l3Candidate, "L3 후보", "지지선 일시 이탈 후 복귀한 구간의 RSI 저점"),
      style: occupied ? "label_down" : "label_up", color: blue ? "#2563eb" : "#0f766e",
    });
  }
  if (!labels.some(label => label.x === event.time && label.text === "진입 검토")) {
    labels.push({
      ...anchorLabel(`${id}-l3-recovery`, event, "진입 검토", "마감 RSI가 상승 지지선 위로 복귀"),
      style: occupied ? "label_up" : "label_down", color: "#047857",
    });
  }
}

function drawBearishPatterns(analysis: RsiPivotAnalysis, lines: DrawingLine[], labels: DrawingLabel[]) {
  const priceColor = "#22c55e";
  const highColor = "#ef4444";
  const lowColor = "#3b82f6";
  for (const { highs, firstLow, support, supportEnd } of analysis.bearishPatterns) {
    const id = `bearish-pattern-${highs[0].rsi.time}`;
    for (const [index, high] of highs.entries()) {
      // The active resistance study can label the very same pivot.
      const existing = labels.findIndex(label => label.id.startsWith("resistance-") && label.x === high.rsi.time);
      if (existing >= 0) labels.splice(existing, 1);
      labels.push(
        { ...anchorLabel(`${id}-high-${index}`, high.rsi, `H${index + 1}`, "확정 RSI 고점"), color: `${highColor}99` },
        { ...anchorLabel(`${id}-price-dot-${index}`, high.price, "", "확정 주가 고점"), style: "circle", color: priceColor, overlay: true },
      );
      if (index > 0) {
        const previous = highs[index - 1];
        lines.push(
          segment(`${id}-price-${index}`, previous.price, high.price, priceColor, true, true),
          segment(`${id}-rsi-${index}`, previous.rsi, high.rsi, highColor, true),
        );
      }
    }
    const lows = [firstLow, support?.end, support?.touches[2]?.pivot];
    for (const [index, low] of lows.entries()) {
      if (low) labels.push({
        ...anchorLabel(`${id}-low-${index}`, low, `L${index + 1}`, "확정 RSI 저점"),
        style: "label_up", color: `${lowColor}99`,
      });
    }
    if (!support || !supportEnd) continue;
    lines.push(segment(`${id}-support`, support.start, supportEnd, lowColor, true));
    if (support.state === "BREAKOUT_CONFIRMED" && support.endedAt) labels.push({
      ...anchorLabel(`${id}-break`, support.endedAt, "지지선 이탈", "마감된 봉의 RSI가 상승 지지선을 하향 이탈"),
      style: "label_up", color: highColor,
    });
  }
}

function segment(id: string, start: Pick<Point, "time" | "value">, end: Pick<Point, "time" | "value">,
  color: string, dashed = false, overlay = false): DrawingLine {
  return {
    id, paneId: "", xloc: "bar_time", x1: start.time, y1: start.value, x2: end.time, y2: end.value,
    extend: "none", color, invisible: false, width: 2, style: dashed ? "dashed" : "solid",
    arrowLeft: false, arrowRight: false, overlay,
  };
}

function anchorLabel(id: string, point: Pick<Point, "time" | "value">, text: string, tooltip: string): DrawingLabel {
  return {
    id, paneId: "", xloc: "bar_time", x: point.time, y: point.value, yloc: "price", text,
    color: `${RSI_COLORS.resistance}80`,
    style: "label_down", size: "tiny", textAlign: "center", textColor: "#ffffff", fontFamily: "default", tooltip,
  };
}
