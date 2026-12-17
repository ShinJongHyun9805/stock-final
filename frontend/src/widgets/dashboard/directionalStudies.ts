import { calculateDirectionalMovement } from "@/src/entities/dashboard/directionalMovement";
import type { InputSchema, InputValue, LineLikeSeries } from "@luxalgo/vela";
import type { NativeIndicatorContext, NativeIndicatorDescriptor, stableSeriesId } from "@luxalgo/vela/plugin";

export const DMI_STUDY = { type: "dashboard-dmi", label: "DMI", defaultVisible: true };
export const ADX_STUDY = { type: "dashboard-adx", label: "ADX", defaultVisible: true };

const PERIOD: InputSchema = { key: "period", title: "기간", type: "int", defval: 14, min: 1, max: 5000 };
const SMOOTHING: InputSchema = { ...PERIOD, key: "smoothing", title: "스무딩" };
const LINE_WIDTH = { type: "int", defval: 1, min: 1, max: 5 } as const;
const DMI_LINES = [
  { key: "plusDi", title: "+DI", color: "#d22031", visible: true },
  { key: "minusDi", title: "−DI", color: "#3182f6", visible: true },
  { key: "dx", title: "DX", color: "#f7cf70", visible: false },
  { key: "adx", title: "ADX", color: "#f8a131", visible: true },
  { key: "adxr", title: "ADXR", color: "#b44bd7", visible: false },
] as const;
const ADX_LINE = { key: "adx", title: "ADX", color: "#fe5251", visible: true } as const;

type DirectionalLine = (typeof DMI_LINES)[number] | typeof ADX_LINE;

export function directionalStudies(seriesId: typeof stableSeriesId): NativeIndicatorDescriptor[] {
  return [DMI_STUDY, ADX_STUDY].map(({ type, label }) => {
    const isDmi = type === DMI_STUDY.type;
    const schema: InputSchema[] = isDmi ? [PERIOD, ...DMI_LINES.flatMap(lineInputs)] : [SMOOTHING, PERIOD];
    const lines = isDmi ? DMI_LINES : [ADX_LINE];
    const defaults = Object.fromEntries(schema.map(({ key, defval }) => [key, defval]));

    return {
      type,
      title: label,
      paneHint: "new",
      overlay: false,
      waitsForHistory: true,
      inputsSchema: () => schema,
      defaultInputs: () => ({ ...defaults }),
      create() {
        let context: NativeIndicatorContext | null = null;
        let inputs = defaults;

        function render() {
          if (!context) return;
          const bars = context.bars();
          const period = readInteger(PERIOD, inputs.period);
          const smoothing = isDmi ? period : readInteger(SMOOTHING, inputs.smoothing);
          const values = calculateDirectionalMovement(bars, period, smoothing);
          const series: LineLikeSeries[] = lines.map((line, ordinal) => ({
            id: seriesId({ instanceId: type, kind: "line", title: line.title, ordinal }),
            title: line.title,
            paneId: "",
            kind: "line",
            visible: isDmi ? inputs[`${line.key}Visible`] === true : true,
            points: bars.map(({ time }, index) => ({ time, value: values[line.key][index] })),
            style: {
              color: isDmi ? String(inputs[`${line.key}Color`]) : line.color,
              width: isDmi ? readInteger(LINE_WIDTH, inputs[`${line.key}Width`]) : 1,
              lineStyle: "solid",
            },
          }));

          context.emit({ title: isDmi ? `DMI (${period})` : `ADX (${smoothing}, ${period})`, series });
        }

        return {
          start(currentContext, currentInputs) {
            context = currentContext;
            inputs = { ...defaults, ...currentInputs };
            render();
          },
          onBars: render,
          onViewport() {},
          setInputs(nextInputs) {
            inputs = { ...defaults, ...nextInputs };
            render();
          },
          suspend() {},
          resume: render,
          stop() { context = null; },
        };
      },
    };
  });
}

function lineInputs({ key, title, color, visible }: DirectionalLine): InputSchema[] {
  const placement = { tab: "스타일", inline: key };
  return [
    { ...placement, key: `${key}Visible`, title, type: "bool", defval: visible },
    { ...placement, key: `${key}Color`, title: `${title} 색상`, type: "color", defval: color },
    { ...placement, ...LINE_WIDTH, key: `${key}Width`, title: `${title} 두께 (px)` },
  ];
}

function readInteger({ defval, min, max }: Pick<InputSchema, "defval" | "min" | "max">, input: InputValue | undefined): number {
  const value = Number(input);
  return Number.isInteger(value) && value >= (min ?? 1) && value <= (max ?? Infinity) ? value : Number(defval);
}
