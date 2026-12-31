import { useId, useState } from "react";
import { Check, ChevronDown, Layers3, Pencil, RotateCcw, SlidersHorizontal, TrendingDown, TrendingUp } from "lucide-react";
import { CHART_TIMEFRAMES, TIMEFRAME_ORDER, type ChartTimeframe } from "@/src/entities/dashboard/timeframe";
import { FIBONACCI_SPAN } from "@/src/entities/dashboard/fibonacci";
import { FIBONACCI_ANCHORS, type AnchorKey } from "@/src/entities/dashboard/fibonacciAnchors";
import { CHART_STUDIES, CHART_STUDY_GROUPS } from "./chartStudies";
import { FIBONACCI_WAVES, type FibonacciOptions, type FibonacciReadout } from "./fibonacciStudy";
import { MIDPOINT_COLOR, MIDPOINT_TYPE } from "./midpointStudy";
import { RSI_STUDY_TYPE } from "./rsiPivotStudy";

type Panel = "studies" | "fibonacci";
interface Props {
  timeframe: ChartTimeframe;
  pending: ChartTimeframe | null;
  lookupError: string;
  openStudies: boolean;
  onTimeframe: (next: ChartTimeframe) => void;
  ready: boolean;
  visibleStudies: string[];
  onStudy: (type: string) => void;
  rsiAuto: boolean;
  onRsiAuto: () => void;
  waves: FibonacciOptions;
  onWave: (key: keyof FibonacciOptions) => void;
  onScale: () => void;
  manual: boolean;
  readout: FibonacciReadout;
  target: AnchorKey | "";
  onTarget: (key: AnchorKey | "") => void;
  onReset: () => void;
}

const ANCHORS = [
  { key: "peak", name: "고점" }, { key: "bottom", name: "저점" }, { key: "rebound", name: "반등 고점" },
] as const;
const FOCUS = "focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-sky-400";
const TOGGLE = `inline-flex min-h-8 items-center justify-center gap-1.5 rounded-md border border-zinc-700/70 px-2.5 py-1 text-xs font-medium text-zinc-400 transition-colors hover:border-zinc-500 hover:text-white disabled:opacity-40 aria-pressed:border-emerald-800 aria-pressed:bg-emerald-950/70 aria-pressed:text-emerald-200 ${FOCUS}`;

export function ChartControls({ timeframe, pending, lookupError, openStudies, onTimeframe, ready, visibleStudies, onStudy, rsiAuto, onRsiAuto, waves,
  onWave, onScale, manual, readout, target, onTarget, onReset }: Props) {
  const [panel, setPanel] = useState<Panel | null>(openStudies ? "studies" : null);
  const id = useId();
  const midpoint = timeframe === "1D" && visibleStudies.includes(MIDPOINT_TYPE);
  const count = Number(midpoint) + CHART_STUDIES.filter(study => visibleStudies.includes(study.type)).length;
  const waveSummary = [waves.up && "상승", waves.down && "하락", waves.extension && "확장"].filter(Boolean).join(" · ") || "꺼짐";
  const sections = [
    { key: "studies", title: "차트 지표", icon: SlidersHorizontal, status: ready ? `${count}개 표시` : "준비 중" },
    { key: "fibonacci", title: "피보나치 자동 작도", icon: Layers3, status: waveSummary },
  ] as const;

  return (
    <div className="min-w-0 overflow-hidden rounded-xl border border-zinc-800 bg-[#161719]">
      <div className="grid grid-cols-2 divide-x divide-zinc-800">
        {sections.map(({ key, title, icon: Icon, status }) => (
          <button key={key} type="button" aria-expanded={panel === key} aria-controls={`${id}-${key}`}
            onClick={() => {
              if (target) onTarget("");
              setPanel(panel === key ? null : key);
            }}
            className={`group flex min-w-0 items-center gap-2.5 px-3 py-2.5 text-left hover:bg-white/5 aria-expanded:bg-white/5 sm:px-4 ${FOCUS}`}>
            <Icon size={16} aria-hidden="true" className="shrink-0 text-zinc-400 group-aria-expanded:text-emerald-300" />
            <span className="flex min-w-0 flex-1 flex-wrap items-baseline gap-x-2.5 gap-y-0.5">
              <strong className="text-xs font-semibold text-zinc-100">{title}</strong>
              <span className="text-[11px] text-zinc-400">{status}</span>
            </span>
            <ChevronDown size={14} aria-hidden="true" className="shrink-0 text-zinc-500 transition-transform group-aria-expanded:rotate-180" />
          </button>
        ))}
      </div>

      <div id={`${id}-studies`} hidden={panel !== "studies"} className="space-y-3 border-t border-zinc-800 p-3 sm:p-4">
        <div role="group" aria-label="봉 주기" className="flex flex-col gap-2 sm:flex-row sm:items-baseline">
          <span className="w-20 shrink-0 text-xs font-medium text-zinc-400">봉 주기</span>
          <div className="flex flex-wrap items-center gap-1.5">
            {TIMEFRAME_ORDER.map(option => (
              <button type="button" key={option} aria-pressed={option === timeframe} disabled={!ready || pending === option}
                onClick={() => onTimeframe(option)} className={TOGGLE}>{CHART_TIMEFRAMES[option]}</button>
            ))}
            {pending && <span role="status" className="text-xs text-zinc-400">{CHART_TIMEFRAMES[pending]} 조회 중…</span>}
          </div>
        </div>
        {lookupError && <p role="alert" className="text-xs text-red-300">{lookupError}</p>}
        {timeframe === "1D" && (
          <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-400">
            <span className="w-20 font-medium">캔들</span>
            <button type="button" aria-pressed={midpoint} disabled={!ready} onClick={() => onStudy(MIDPOINT_TYPE)} className={TOGGLE}>
              <span aria-hidden="true" className="h-0.5 w-3 rounded-full" style={{ backgroundColor: MIDPOINT_COLOR }} />
              장대양봉 중심선{midpoint && <Check size={12} aria-hidden="true" />}
            </button>
            <span>몸통 ≥ 직전 20봉 평균의 2배 · 고저폭의 60% 이상 · 점선은 후보, 실선은 종가 방어</span>
          </div>
        )}
        {CHART_STUDY_GROUPS.map(({ label: group, studies }) => (
          <div key={group} role="group" aria-label={group} className="flex flex-col gap-2 sm:flex-row sm:items-baseline">
            <span className="w-20 shrink-0 text-xs font-medium text-zinc-400">{group}</span>
            <div className="flex flex-wrap items-center gap-1.5">
              {studies.map(({ type, label, color }) => {
                const active = visibleStudies.includes(type);
                return (
                  <button type="button" key={type} aria-pressed={active} disabled={!ready} onClick={() => onStudy(type)} className={TOGGLE}>
                    {color && <span aria-hidden="true" className="h-0.5 w-3 rounded-full" style={{ backgroundColor: color }} />}
                    {timeframe === "1D" ? label : label.replace("일선", "봉선")}
                    {active && <Check size={12} aria-hidden="true" />}
                  </button>
                );
              })}
              {group === "보조지표" && <button type="button" aria-pressed={rsiAuto} disabled={!ready || !visibleStudies.includes(RSI_STUDY_TYPE)}
                onClick={onRsiAuto} className={TOGGLE}>RSI 자동 작도{rsiAuto && <Check size={12} aria-hidden="true" />}</button>}
            </div>
          </div>
        ))}
      </div>

      <div id={`${id}-fibonacci`} hidden={panel !== "fibonacci"} className="space-y-3 border-t border-zinc-800 p-3 sm:p-4">
        <div className="flex flex-wrap items-center justify-between gap-2" role="group" aria-label="표시할 파동">
          <div className="flex flex-wrap gap-1.5">
            {FIBONACCI_WAVES.map(({ key, label, color }) => {
              const Icon = key === "up" ? TrendingUp : TrendingDown;
              return <button key={key} type="button" disabled={!ready} aria-pressed={waves[key]} onClick={() => onWave(key)} className={TOGGLE}>
                <Icon size={15} aria-hidden="true" style={{ color: waves[key] ? color : undefined }} />
                {label}{waves[key] && <Check size={12} aria-hidden="true" />}
              </button>;
            })}
            <button type="button" disabled={!ready} aria-pressed={waves.extension} onClick={() => onWave("extension")} className={TOGGLE}>
              추세 기반 확장{waves.extension && <Check size={12} aria-hidden="true" />}
            </button>
            <button type="button" disabled={!ready || !(waves.up || waves.down)} aria-pressed={waves.outer}
              onClick={() => onWave("outer")} className={TOGGLE}>되돌림 추가 비율</button>
            <button type="button" disabled={!ready} aria-pressed={!!readout.log} onClick={onScale} className={TOGGLE}>
              가격축 · {readout.log ? "로그" : "레귤러"}
            </button>
          </div>
          <span className="text-xs text-zinc-400">되돌림 · {manual ? "직접 지정" : `자동 · 좌우 ${FIBONACCI_SPAN}봉`}</span>
        </div>
        {(waves.up || waves.down) && <div role="group" aria-label="피보나치 기준점" className="grid gap-1.5 sm:grid-cols-3">
          {ANCHORS.filter(({ key }) => (key !== "peak" || waves.down) && (key !== "rebound" || waves.up)).map(({ key, name }) => {
            const point = readout.points[key];
            return <button key={key} type="button" aria-label={`${FIBONACCI_ANCHORS[key]} ${name} 변경`}
              disabled={!ready} aria-pressed={target === key} onClick={() => onTarget(target === key ? "" : key)}
              className={`group flex min-w-0 flex-wrap items-center gap-x-2 gap-y-1 rounded-lg border border-zinc-800 bg-[#101113] px-3 py-2 text-left hover:border-zinc-600 aria-pressed:border-sky-600 aria-pressed:bg-sky-950/40 ${FOCUS}`}>
              <span className="flex items-center gap-1.5 text-xs font-medium text-zinc-300">
                <b className="font-mono text-zinc-100">{FIBONACCI_ANCHORS[key]}</b>{name}
                {point?.provisional && <span className="text-[10px] text-amber-300">잠정</span>}
              </span>
              <Pencil size={12} aria-hidden="true" className="ml-auto text-zinc-500 group-hover:text-sky-300" />
              <span className="flex w-full flex-wrap items-baseline justify-between gap-x-2 tabular-nums">
                <strong className="text-sm font-semibold text-zinc-100">{point?.price ?? "캔들 선택"}</strong>
                {point && <time dateTime={point.date} className="text-[11px] text-zinc-400">{point.date}</time>}
              </span>
            </button>;
          })}
        </div>}
        {readout.notice && <p className="text-xs text-zinc-400">{readout.notice}</p>}
        {waves.extension && <div className="space-y-1 rounded-md bg-zinc-900 px-3 py-2 text-xs">
          <p className="text-zinc-200">{readout.extension}</p>
          <p className="text-zinc-400">확장 A·B는 자동 선택한 이전 파동입니다. C는 종가 돌파·이탈 봉의 추세선 가격입니다. 되돌림 점을 옮겨도 확장은 유지됩니다.</p>
        </div>}
        {manual && <button type="button" onClick={onReset} className={`inline-flex items-center gap-1.5 rounded py-1 text-xs text-zinc-300 hover:text-white ${FOCUS}`}>
          <RotateCcw size={13} aria-hidden="true" />자동 기준 복원
        </button>}
      </div>
    </div>
  );
}
