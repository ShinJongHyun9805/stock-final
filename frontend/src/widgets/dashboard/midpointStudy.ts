import type { Vela } from "@luxalgo/vela";
import type { NativeIndicatorContext, NativeIndicatorDescriptor } from "@luxalgo/vela/plugin";
import { bullishMidpoint } from "@/src/entities/dashboard/bullishMidpoint";
import { formatCandlePrice } from "@/src/shared/lib/format";

export const MIDPOINT_TYPE = "dashboard-bullish-midpoint";
export const MIDPOINT_COLOR = "#c4b5fd";

interface Binding {
  currency: string;
  timing: () => { completedThrough: number };
  report: (text: string) => void;
  refresh?: () => void;
}
const bindings = new WeakMap<Vela["data"], Binding>();

export function bindMidpoint(chart: Vela, binding: Binding) {
  bindings.set(chart.data, binding);
  return {
    refresh: () => binding.refresh?.(),
    stop: () => bindings.delete(chart.data),
  };
}

const date = (time: number) => new Date(time).toISOString().slice(0, 10);

export const midpointStudy: NativeIndicatorDescriptor = {
  type: MIDPOINT_TYPE, title: "장대양봉 중심선", overlay: true, paneHint: "price",
  legend: false, waitsForHistory: true, inputsSchema: () => [], defaultInputs: () => ({}),
  create() {
    let context: NativeIndicatorContext | undefined;
    let binding: Binding | undefined;
    function render() {
      if (!context || !binding) return;
      const bars = context.bars();
      const level = bullishMidpoint(bars, context.live ? binding.timing().completedThrough : Infinity);
      if (!level) {
        context.emit({ lines: [], labels: [] });
        binding.report(bars.length < 22 ? "장대양봉 판정에 일봉 22개가 필요합니다" : "최근 60봉에 장대양봉 중심선 후보 없음");
        return;
      }
      const { time, index, price, nextOpen, defendedAt, brokenAt, pending } = level;
      const value = formatCandlePrice(price, binding.currency);
      const status = brokenAt !== undefined ? date(brokenAt) + " 종가 이탈"
        : defendedAt !== undefined ? date(defendedAt) + " 종가 방어" : "재시험 대기";
      const live = pending === "below" ? " · 장중 하회" : pending === "recovered" ? " · 장중 회복 중" : "";
      const text = `${date(time)} 장대양봉 중심 ${value} · 다음 시가 ${formatCandlePrice(nextOpen, binding.currency)} · ${status}${live}`;
      binding.report(text);
      if (brokenAt !== undefined) {
        context.emit({ lines: [], labels: [] });
        return;
      }
      const edge = bars.length + 12;
      context.emit({
        lines: [{
          id: "midpoint", paneId: "", xloc: "bar_index", x1: index, x2: edge, y1: price, y2: price,
          extend: "none", color: MIDPOINT_COLOR, invisible: false, width: 2,
          style: defendedAt === undefined ? "dashed" : "solid", arrowLeft: false, arrowRight: false,
        }],
        labels: [{
          id: "midpoint-origin", paneId: "", xloc: "bar_index", x: index - 1, y: price, yloc: "price",
          style: "text_outline", size: "tiny", textAlign: "right", textColor: MIDPOINT_COLOR,
          fontFamily: "default", text: "장대양봉 " + value, tooltip: text,
        }],
      });
    }
    function attach() {
      if (binding) binding.refresh = render;
      render();
    }
    function detach() {
      if (binding?.refresh === render) binding.refresh = undefined;
    }
    return {
      start(ctx) { context = ctx; binding = bindings.get(ctx.data); attach(); },
      onBars: render, onViewport() {}, setInputs() {}, suspend: detach, resume: attach,
      stop() { detach(); context = undefined; binding = undefined; },
    };
  },
};
