import { PineWorkerEngine } from "@luxalgo/vela-pinets";

type Execute = PineWorkerEngine["execute"];
type SignalModel = Parameters<Parameters<Execute>[1]["onModel"]>[0];

const SIGNAL_DETAILS = new Map([
  ["저항 이중상단", {
    conditions: ["고가가 4봉 시가 상단 밴드에 도달", "고가가 20봉 종가 상단 밴드에 도달"],
    explanation: "가격이 두 기준의 상단까지 올라온 상태",
  }],
  ["지지 이중하단", {
    conditions: ["저가가 4봉 시가 하단 밴드에 도달", "저가가 20봉 종가 하단 밴드에 도달"],
    explanation: "가격이 두 기준의 하단까지 내려온 상태",
  }],
  ["지지 평균상승", {
    conditions: ["저가가 4봉 시가 하단 밴드에 도달", "20봉 종가 이동평균이 직전 봉보다 상승"],
    explanation: "평균적인 가격 흐름이 올라가는 중에 단기 하단까지 내려온 상태",
  }],
  ["저항 평균하락", {
    conditions: ["고가가 4봉 시가 상단 밴드에 도달", "20봉 종가 이동평균이 직전 봉보다 하락"],
    explanation: "평균적인 가격 흐름이 내려가는 중에 단기 상단까지 올라온 상태",
  }],
]);

export class DashboardPineEngine extends PineWorkerEngine {
  override execute(request: Parameters<Execute>[0], handlers: Parameters<Execute>[1]): ReturnType<Execute> {
    return super.execute(request, {
      ...handlers,
      onModel(model) {
        handlers.onModel(groupSignalLabels(model, request.getBars?.() ?? request.bars));
      },
    });
  }
}

function groupSignalLabels(model: SignalModel, bars: readonly { time: number }[]): SignalModel {
  if (!model.labels?.length) return model;

  // Vela paints labels at the same anchor on top of each other. Combine the signal texts there.
  const groups = new Map<string, { index: number; names: Set<string>; tooltips: Set<string> }>();
  const labels: NonNullable<SignalModel["labels"]> = [];
  for (const label of model.labels) {
    const text = label.text?.trim() ?? "";
    const details = SIGNAL_DETAILS.get(text);
    if (!details) {
      labels.push(label);
      continue;
    }

    const tooltip = [
      `[${text}]`,
      "발생조건:",
      ...details.conditions.map((condition, index) => `  ${index + 1}. ${condition}`),
      "",
      `쉽게 말하면 · ${details.explanation}`,
    ].join("\n");
    const [side, name] = text.split(" ");
    const time = label.xloc === "bar_time" ? label.x : bars[label.x]?.time;
    const anchor = time ?? `${label.xloc}:${label.x}`;
    const price = label.yloc === "price" ? label.y : "";
    const key = [label.paneId, Boolean(label.overlay), anchor, label.yloc, price, side].join("|");
    const existing = groups.get(key);
    if (existing) {
      existing.names.add(name);
      existing.tooltips.add(tooltip);
      const names = [...existing.names].sort((left, right) => left.localeCompare(right, "ko"));
      labels[existing.index] = {
        ...labels[existing.index],
        text: `${side} ${names.join(" · ")}`,
        tooltip: [...existing.tooltips].join("\n\n"),
      };
    } else {
      groups.set(key, {
        index: labels.length,
        names: new Set([name]),
        tooltips: new Set([tooltip]),
      });
      labels.push({ ...label, tooltip });
    }
  }
  return { ...model, labels };
}
