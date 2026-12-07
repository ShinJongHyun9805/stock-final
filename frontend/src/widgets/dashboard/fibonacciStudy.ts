import type { Vela } from "@luxalgo/vela";
import type { DrawingBox, DrawingLabel, DrawingLine, NativeIndicatorContext, NativeIndicatorDescriptor } from "@luxalgo/vela/plugin";
import { fibonacciLevels, selectFibonacciPivots, FIBONACCI_SPAN } from "@/src/entities/dashboard/fibonacci";
import { locateManualAnchors, moveFibonacciAnchor, parseManualAnchors, type AnchorKey, type ManualAnchors } from "@/src/entities/dashboard/fibonacciAnchors";
import type { AnalysisBar, Pivot } from "@/src/entities/dashboard/rsi-pivot/model";
import { barDateFormat, type ChartTimeframe } from "@/src/entities/dashboard/timeframe";
import { formatCandlePrice } from "@/src/shared/lib/format";

export const FIBONACCI_TYPE = "dashboard-auto-fibonacci";
const RISING_WAVE_PADDING_BARS = 28;
export const FIBONACCI_WAVES = [
  { key: "down", label: "하락파동 · 반등 저항", color: "#e9a969" },
  { key: "up", label: "상승파동 · 조정 지지", color: "#70cbb7" },
] as const;
export interface FibonacciOptions { down: boolean; up: boolean }
export const FIBONACCI_DEFAULTS: FibonacciOptions = { down: true, up: true };

export interface FibonacciReadout {
  points: Partial<Record<AnchorKey, { date: string; price: string; provisional: boolean }>>;
  notice: string;
}

interface Binding {
  timeframe: ChartTimeframe;
  options: FibonacciOptions;
  currency: string;
  timing: () => { completedThrough: number };
  report: (summary: FibonacciReadout) => void;
  reportManual: (manual: boolean) => void;
  reportError: (message: string) => void;
  manual?: ManualAnchors;
  displayed?: ManualAnchors;
  refresh?: () => void;
}
const bindings = new WeakMap<Vela["data"], Binding>();

export function bindFibonacciStudy(chart: Vela, symbol: string, binding: Binding) {
  chart.renderer.applyConfig({ margins: { right: RISING_WAVE_PADDING_BARS + 2 } });
  const storageKey = `stock:dashboard:fibonacci:${symbol}:${FIBONACCI_SPAN}`;
  function restore() {
    binding.manual = undefined;
    try {
      const raw = window.localStorage.getItem(storageKey);
      if (raw !== null) binding.manual = parseManualAnchors(raw);
      binding.reportError("");
    } catch {
      binding.reportError("이 브라우저에서 피보나치 기준점을 불러오지 못했습니다.");
    }
    binding.reportManual(!!binding.manual);
  }
  function save(points?: ManualAnchors) {
    try {
      if (points) window.localStorage.setItem(storageKey, JSON.stringify(points));
      else window.localStorage.removeItem(storageKey);
    } catch {
      return "피보나치 변경 사항을 이 브라우저에 저장하지 못했습니다.";
    }
    binding.manual = points;
    binding.reportManual(!!points);
    binding.refresh?.();
  }
  restore();
  bindings.set(chart.data, binding);
  return {
    configure(options: FibonacciOptions) {
      binding.options = options;
      binding.refresh?.();
    },
    move(key: AnchorKey, bar: AnalysisBar) {
      const { points, error } = moveFibonacciAnchor(binding.manual ?? binding.displayed ?? {}, key, bar);
      return error ?? save(points);
    },
    reset: () => save(),
    refresh: () => binding.refresh?.(),
    stop: () => bindings.delete(chart.data),
  };
}

export const fibonacciStudy: NativeIndicatorDescriptor = {
  type: FIBONACCI_TYPE, title: "피보나치 자동 작도", overlay: true, paneHint: "price",
  legend: false, waitsForHistory: true, inputsSchema: () => [], defaultInputs: () => ({}),
  create() {
    let context: NativeIndicatorContext | undefined;
    let binding: Binding | undefined;
    function render() {
      if (!binding || !context) return;
      const bars = context.bars();
      const { down, up } = binding.options;
      const lines: DrawingLine[] = [];
      const boxes: DrawingBox[] = [];
      const labels: DrawingLabel[] = [];
      const last = bars.at(-1);
      if (!last || (!down && !up)) {
        context.emit({ boxes, lines, labels });
        binding.report({ points: {}, notice: "" });
        return;
      }
      const manual = binding.manual;
      const points = manual ? locateManualAnchors(manual, bars) : selectFibonacciPivots(bars,
        context.live ? binding.timing().completedThrough : Infinity);
      binding.displayed = points;
      const { peak, bottom, rebound } = points;
      const summary: string[] = [];
      const displayedPoints: FibonacciReadout["points"] = {};
      const { currency, timeframe } = binding;

      function anchor(key: AnchorKey, name: string, pivot: Pivot, color: string) {
        const text = manual || pivot.confirmedAt ? name : `${name} 잠정`;
        const date = timeframe === "1D" ? new Date(pivot.time).toISOString().slice(0, 10) : barDateFormat(timeframe).format(pivot.time);
        const price = formatCandlePrice(pivot.value, currency);
        const tooltip = `${text} · ${date} · ${price}`;
        displayedPoints[key] = { date, price, provisional: !manual && !pivot.confirmedAt };
        labels.push({
          id: `fib-anchor-${name}`, paneId: "", xloc: "bar_time", x: pivot.time, y: pivot.value, yloc: "price",
          style: pivot.kind === "low" ? "label_up" : "label_down", color, text, textColor: "#111827",
          textAlign: "center", fontFamily: "default", size: "tiny", tooltip,
        });
      }
      function draw(start: Pivot, end: Pivot, wave: typeof FIBONACCI_WAVES[number]) {
        const base: DrawingLine = {
          id: `fib-${wave.key}`, paneId: "", xloc: "bar_index", x1: start.index, y1: start.value,
          x2: end.index, y2: end.value, extend: "none", color: wave.color, invisible: false,
          style: "dashed", width: 2, arrowLeft: false, arrowRight: false,
        };
        lines.push(base);
        const levels = fibonacciLevels(start.value, end.value);
        const rightEdge = wave.key === "up" ? end.index + RISING_WAVE_PADDING_BARS : end.index;
        const labelIndex = wave.key === "up" ? rightEdge : start.index;
        for (const [i, { ratio, price, color }] of levels.entries()) {
          const id = `${base.id}-${ratio}`;
          const text = `${ratio} (${formatCandlePrice(price, currency)})`;
          const previous = levels[i - 1];
          if (previous) boxes.push({
            id: `${id}-band`, paneId: "", xloc: "bar_index", left: start.index, right: rightEdge,
            top: Math.max(previous.price, price), bottom: Math.min(previous.price, price), extend: "none",
            bgColor: `${color}20`, borderWidth: 0, borderStyle: "solid", textSize: "tiny",
            hAlign: "left", vAlign: "top", wrap: false, fontFamily: "default", bold: false, italic: false,
          });
          lines.push({ ...base, id, x2: rightEdge, y1: price, y2: price, width: 1, color,
            style: manual || end.confirmedAt ? "solid" : "dashed" });
          labels.push({ id, paneId: "", xloc: "bar_index", x: labelIndex, y: price, yloc: "price",
            style: wave.key === "up" ? "text_outline" : "none",
            size: "tiny", textAlign: "right", textColor: color, fontFamily: "default", text,
            tooltip: `${wave.label} · ${text}` });
        }
      }
      if (down && peak) anchor("peak", "A", peak, FIBONACCI_WAVES[0].color);
      if (down && peak && bottom) {
        draw(peak, bottom, FIBONACCI_WAVES[0]);
      }
      if (bottom && (down || up)) anchor("bottom", "B", bottom, "#cbd5e1");
      if (up && rebound) anchor("rebound", "C", rebound, FIBONACCI_WAVES[1].color);
      if (up && bottom && rebound) {
        draw(bottom, rebound, FIBONACCI_WAVES[1]);
      }
      if (down && !(peak && bottom)) summary.push(manual ? "A·B 기준점 확인 필요" : "하락파동 확정 대기");
      if (up && !rebound) summary.push(manual ? "C 기준점 선택 가능" : "반등 고점 대기");
      if (manual && Object.values(points).length < Object.keys(manual).length)
        summary.push("조회 범위 밖에 저장된 기준점이 있습니다.");
      context.emit({ boxes, lines, labels });
      binding.report({ points: displayedPoints, notice: summary.join(" · ") });
    }
    function detach() {
      if (binding?.refresh === render) binding.refresh = undefined;
    }
    return {
      start(ctx) {
        context = ctx;
        binding = bindings.get(ctx.data);
        if (binding) binding.refresh = render;
        render();
      },
      onBars: render, onViewport() {}, setInputs() {}, suspend: detach,
      resume() { if (binding) binding.refresh = render; render(); },
      stop() { detach(); context = undefined; binding = undefined; },
    };
  },
};
