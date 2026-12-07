import type { Vela } from "@luxalgo/vela";
import { RSI_STUDY_TYPE } from "./rsiPivotStudy";

type DrawingsDocument = ReturnType<Vela["drawings"]["toJSON"]>;

export function bindChartDrawingStorage(chart: Vela, symbol: string, reportError: (message: string) => void) {
  const storageKey = `stock:dashboard:drawings:${symbol}`;
  const paneKeys = new Map<string, string>();

  // Native indicator instance IDs can change when an indicator is removed and re-added.
  const recordStudyPanes = () => {
    const nativeTypes = new Map(chart.indicators().map(({ id, nativeType }) => [id, nativeType]));
    for (const { id, kind, indicators } of chart.panes.list()) {
      if (kind !== "study") continue;
      const nativeType = indicators.map(({ id }) => nativeTypes.get(id)).find(Boolean);
      if (nativeType) paneKeys.set(id, `study:${nativeType === RSI_STUDY_TYPE ? "rsi" : nativeType}`);
    }
  };

  recordStudyPanes();
  try {
    const saved = window.localStorage.getItem(storageKey);
    if (saved !== null) {
      const document = JSON.parse(saved) as DrawingsDocument;
      const paneIds = new Map(Array.from(paneKeys, ([id, key]) => [key, id]));
      chart.drawings.fromJSON(remapPanes(document, paneIds));
    }
  } catch {
    reportError("이 브라우저에서 저장된 작도를 불러오지 못했습니다.");
  }

  const save = () => {
    try {
      const document = remapPanes(chart.drawings.toJSON(), paneKeys);
      window.localStorage.setItem(storageKey, JSON.stringify(document));
      reportError("");
    } catch {
      reportError("이 브라우저에 작도를 저장하지 못했습니다.");
    }
  };

  const unsubscribe = [
    chart.on("pane:changed", recordStudyPanes),
    chart.on("drawing:created", save),
    chart.on("drawing:edited", save),
    chart.on("drawing:removed", save),
    chart.on("drawing:history", save),
    chart.on("drawing:groups", save),
  ];
  return () => unsubscribe.forEach((stop) => stop());
}

function remapPanes(document: DrawingsDocument, panes: ReadonlyMap<string, string>): DrawingsDocument {
  return {
    ...document,
    drawings: document.drawings.map((drawing) => ({ ...drawing, paneId: panes.get(drawing.paneId) ?? drawing.paneId })),
    groups: document.groups?.map((group) => group.pane ? { ...group, pane: panes.get(group.pane) ?? group.pane } : group),
  };
}
