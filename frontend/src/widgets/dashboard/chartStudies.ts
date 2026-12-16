import type { InputValue } from "@luxalgo/vela";
import type { getNativeIndicator, msg, registerNativeIndicator, stableSeriesId } from "@luxalgo/vela/plugin";
import { SHORT_STOCHASTIC_PERIODS } from "@/src/entities/dashboard/rsi-pivot/model";
import { ADX_STUDY, directionalStudies, DMI_STUDY } from "./directionalStudies";
import { registerRsiPivotStudy, RSI_STUDY_TYPE } from "./rsiPivotStudy";

interface ChartStudy {
  type: string;
  label: string;
  defaultVisible: boolean;
  color?: string;
  preset?: { base: string; inputs: Record<string, InputValue> };
}

const MOVING_AVERAGE_STUDIES: ChartStudy[] = ([
  [5, "#fbbf24"],
  [20, "#4ade80"],
  [60, "#2dd4bf"],
  [120, "#c084fc"],
  [200, "#fb923c"],
] as const).map(([length, color]) => ({
  type: `dashboard-sma-${length}`,
  label: `${length}일선`,
  color,
  defaultVisible: length < 120,
  preset: { base: "sma", inputs: { length, color, source: "Close", offset: 0 } },
}));

const STOCHASTIC_COLORS = { kColor: "#f04452", dColor: "#3182f6" };

const OSCILLATOR_STUDIES: readonly ChartStudy[] = [
  { type: RSI_STUDY_TYPE, label: "RSI", defaultVisible: true },
  {
    type: "dashboard-stochastic-short", label: "Slow Stochastic (단기)", defaultVisible: true,
    preset: { base: "stochastic", inputs: SHORT_STOCHASTIC_PERIODS },
  },
  {
    type: "dashboard-stochastic-medium", label: "Slow Stochastic (중기)", defaultVisible: true,
    preset: { base: "stochastic", inputs: { kLength: 10, kSmoothing: 6, dLength: 6 } },
  },
  {
    type: "dashboard-stochastic-long", label: "Slow Stochastic (장기)", defaultVisible: true,
    preset: { base: "stochastic", inputs: { kLength: 20, kSmoothing: 12, dLength: 12 } },
  },
  DMI_STUDY,
  ADX_STUDY,
];

export const CHART_STUDY_GROUPS = [
  { label: "이동평균선", studies: MOVING_AVERAGE_STUDIES },
  { label: "보조지표", studies: OSCILLATOR_STUDIES },
];
export const CHART_STUDIES = CHART_STUDY_GROUPS.flatMap(({ studies }) => studies);

export function registerChartStudies(registry: {
  getNativeIndicator: typeof getNativeIndicator;
  msg: typeof msg;
  registerNativeIndicator: typeof registerNativeIndicator;
  stableSeriesId: typeof stableSeriesId;
}) {
  const volume = registry.getNativeIndicator("volume");
  if (volume && volume.legend !== false) {
    // Preserve the built-in volume layer and hide its on-chart readout.
    registry.registerNativeIndicator({
      type: volume.type,
      title: registry.msg("indicator.volume.title", "Volume"),
      overlay: volume.overlay,
      paneHint: volume.paneHint,
      legend: false,
      inputsSchema: () => volume.inputsSchema(),
      defaultInputs: () => volume.defaultInputs(),
      create: () => volume.create(),
    });
  }
  registerRsiPivotStudy(registry);
  for (const study of directionalStudies(registry.stableSeriesId)) registry.registerNativeIndicator(study);

  for (const { type, label, preset } of CHART_STUDIES) {
    if (!preset) continue;
    const base = registry.getNativeIndicator(preset.base);
    if (!base) throw new Error(`${label} 지표를 찾을 수 없습니다.`);
    const colors: Record<string, string> = preset.base === "stochastic" ? STOCHASTIC_COLORS : {};

    // Keep each preset's periods fixed so the displayed names stay accurate.
    registry.registerNativeIndicator({
      type,
      title: label,
      overlay: base.overlay,
      paneHint: base.paneHint,
      legend: preset.base !== "sma",
      waitsForHistory: base.waitsForHistory,
      inputsSchema: () => base.inputsSchema()
        .filter(({ key }) => !Object.hasOwn(preset.inputs, key))
        .map(input => Object.hasOwn(colors, input.key) ? { ...input, defval: colors[input.key] } : input),
      defaultInputs: () => ({ ...base.defaultInputs(), ...preset.inputs, ...colors }),
      create: () => base.create(),
    });
  }
}
