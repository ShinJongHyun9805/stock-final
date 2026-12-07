"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { BarChart3, LoaderCircle, Play } from "lucide-react";
import {
  collectRealtimeEtfBarometer,
  getEtfBarometer,
} from "@/src/entities/barometer/api";
import { getCollectExecution, startEtfPriceCollection } from "@/src/entities/collect/api";
import type {
  BarometerPeriod,
  EtfBarometerView,
} from "@/src/entities/barometer/model";
import type { CollectExecution, CollectExecutionStartResponse } from "@/src/entities/collect/model";
import { useAuth } from "@/src/entities/auth/AuthContext";
import { ApiError } from "@/src/shared/api/client";
import { formatDate, formatDateTime, formatNumber } from "@/src/shared/lib/format";

import { BarometerGroups } from "./BarometerGroups";
import { TurnoverMap } from "@/src/widgets/barometer/TurnoverMap";

const tabs: { key: BarometerPeriod; label: string }[] = [
  { key: "DAILY", label: "일별" },
  { key: "WEEKLY", label: "주별" },
  { key: "REALTIME", label: "실시간" },
];

const DEFAULT_PERIOD: BarometerPeriod = "DAILY";

type CollectionNotice = {
  tone: "muted" | "error";
  message: string;
  detail?: string;
};

export function BarometerScreen({ view, initialPeriod = DEFAULT_PERIOD, highlightedTicker }: {
  view: "map" | "details";
  initialPeriod?: BarometerPeriod;
  highlightedTicker?: string;
}) {
  const details = view === "details";
  const { user } = useAuth();
  const [barometer, setBarometer] = useState<EtfBarometerView | null>(null);
  const [selectedTab, setSelectedTab] = useState<BarometerPeriod>(initialPeriod);
  const [loading, setLoading] = useState(true);
  const [collecting, setCollecting] = useState(false);
  const [collectingDaily, setCollectingDaily] = useState(false);
  const [dailyExecutionId, setDailyExecutionId] = useState<number | null>(null);
  const [dailyExecution, setDailyExecution] = useState<CollectExecution | CollectExecutionStartResponse | null>(null);
  const [emptyMessage, setEmptyMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [collectionNotice, setCollectionNotice] = useState<CollectionNotice | null>(null);

  const isAdmin = user?.role === "ADMIN";

  const requestId = useRef(0);
  const activeTab = useRef<BarometerPeriod>(initialPeriod);
  const loadBarometer = useCallback((period: BarometerPeriod, signal?: AbortSignal) => {
    const id = ++requestId.current;
    return getEtfBarometer(period, signal).then(data => {
      if (!signal?.aborted && id === requestId.current) setBarometer(data);
    }).catch((error: unknown) => {
      if (signal?.aborted || id !== requestId.current) return;
      setBarometer(null);
      if (error instanceof ApiError && error.status === 404) {
        setEmptyMessage(error.message);
      } else {
        setErrorMessage(error instanceof Error ? error.message : "바로미터 조회에 실패했습니다.");
      }
    }).finally(() => {
      if (!signal?.aborted && id === requestId.current) setLoading(false);
    });
  }, []);

  const selectTab = (period: BarometerPeriod) => {
    activeTab.current = period;
    setSelectedTab(period);
    setLoading(true);
    setEmptyMessage(null);
    setErrorMessage(null);
    setCollectionNotice(null);
    void loadBarometer(period);
  };

  const runManualCollection = async () => {
    setCollecting(true);
    setCollectionNotice(null);
    setEmptyMessage(null);
    setErrorMessage(null);

    try {
      const data = await collectRealtimeEtfBarometer();
      const latestData = await getEtfBarometer("REALTIME").catch(() => data);
      if (activeTab.current === "REALTIME") {
        ++requestId.current;
        setLoading(false);
        setBarometer(latestData);
      }
      const failureSummary = summarizeCollectionFailures(data);
      if (failureSummary) {
        const notice = {
            tone: "error",
            message: "실시간 수집은 완료됐지만 실패 항목이 있습니다.",
            detail: failureSummary,
          } satisfies CollectionNotice;
        setCollectionNotice(notice);
        window.alert(`${notice.message}\n${notice.detail}`);
      } else {
        const notice = {
            tone: "muted",
            message: "실시간 수집이 완료되었습니다.",
            detail: formatDateTime(latestData.snapshotAt),
          } satisfies CollectionNotice;
        setCollectionNotice(notice);
        window.alert(`${notice.message}\n수집 시간: ${notice.detail}`);
      }
    } catch (error) {
      const notice = {
        tone: "error",
        message: "실시간 수집 요청에 실패했습니다.",
        detail: toDisplayError(error),
      } satisfies CollectionNotice;
      setCollectionNotice(notice);
      window.alert(`${notice.message}\n${notice.detail}`);
    } finally {
      setCollecting(false);
    }
  };

  const runDailyCollection = async () => {
    setCollectingDaily(true);
    setDailyExecution(null);
    setDailyExecutionId(null);
    setCollectionNotice(null);
    setEmptyMessage(null);
    setErrorMessage(null);

    try {
      const execution = await startEtfPriceCollection();
      setDailyExecution(execution);
      setDailyExecutionId(execution.executionId);
      if (isTerminalCollectStatus(execution.status)) {
        setCollectingDaily(false);
        await completeDailyCollection(execution);
      }
    } catch (error) {
      const notice = {
        tone: "error",
        message: "종가 수집 요청에 실패했습니다.",
        detail: toDisplayError(error),
      } satisfies CollectionNotice;
      setCollectionNotice(notice);
      window.alert(`${notice.message}\n${notice.detail}`);
      setCollectingDaily(false);
    }
  };

  const completeDailyCollection = useCallback(async (execution: CollectExecution | CollectExecutionStartResponse) => {
    if (activeTab.current !== "REALTIME") {
      setEmptyMessage(null);
      setErrorMessage(null);
      await loadBarometer(activeTab.current);
    }
    const notice = {
      tone: execution.failedCount > 0 ? "error" : "muted",
      message: execution.failedCount > 0 ? "종가 수집은 완료됐지만 실패 항목이 있습니다." : "종가 수집이 완료되었습니다.",
      detail: `기준일: ${formatDate(execution.toDate)} · 성공 ${formatNumber(execution.successCount)} / 전체 ${formatNumber(execution.totalCount)}`,
    } satisfies CollectionNotice;
    setCollectionNotice(notice);
    window.alert(`${notice.message}\n${notice.detail}`);
  }, [loadBarometer]);

  useEffect(() => {
    const controller = new AbortController();
    void loadBarometer(initialPeriod, controller.signal);
    return () => controller.abort();
  }, [initialPeriod, loadBarometer]);

  useEffect(() => {
    if (!dailyExecutionId || !collectingDaily) {
      return;
    }

    let ignore = false;
    const intervalId = window.setInterval(() => {
      void (async () => {
        try {
          const execution = await getCollectExecution(dailyExecutionId);
          if (ignore) {
            return;
          }
          setDailyExecution(execution);
          if (isTerminalCollectStatus(execution.status)) {
            window.clearInterval(intervalId);
            setCollectingDaily(false);
            await completeDailyCollection(execution);
          }
        } catch (error) {
          if (ignore) {
            return;
          }
          window.clearInterval(intervalId);
          setCollectingDaily(false);
          const notice = {
            tone: "error",
            message: "종가 수집 상태 조회에 실패했습니다.",
            detail: toDisplayError(error),
          } satisfies CollectionNotice;
          setCollectionNotice(notice);
          window.alert(`${notice.message}\n${notice.detail}`);
        }
      })();
    }, 1500);

    return () => {
      ignore = true;
      window.clearInterval(intervalId);
    };
  }, [dailyExecutionId, collectingDaily, completeDailyCollection]);

  const summary = useMemo(() => {
    const groups = barometer?.groups ?? [];
    const items = groups.flatMap((group) => group.items);
    return {
      groupCount: groups.length,
      itemCount: items.length,
    };
  }, [barometer]);
  const dailyDateColumns = useMemo(
    () => resolveDailyDateColumns(selectedTab, barometer),
    [selectedTab, barometer],
  );
  const primaryMetric = resolvePrimaryMetric(selectedTab, barometer, dailyDateColumns);

  return (
    <div className="p-6 flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-white">{details ? "ETF 바로미터2" : "ETF 바로미터"}</h1>
          <p className="text-xs text-gray-500 mt-0.5">
            {details ? "기간별 ETF 흐름과 실시간 수집 결과를 비교합니다." : "일별·주별로 섹터와 ETF의 거래 비중 변화를 확인합니다."}
          </p>
        </div>
        <div className="flex items-center gap-2">
          {isAdmin && selectedTab === "REALTIME" && (
            <button
              type="button"
              disabled={collecting}
              onClick={() => void runManualCollection()}
              className="inline-flex h-8 min-w-[104px] items-center justify-center gap-1.5 rounded-md bg-[#16a34a] px-3 text-[11px] font-semibold text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-50 transition-colors"
            >
              {collecting ? <LoaderCircle size={13} className="animate-spin" /> : <Play size={13} />}
              {collecting ? "수집 중" : "실시간 수집 실행"}
            </button>
          )}
          {isAdmin && selectedTab === "DAILY" && (
            <button
              type="button"
              disabled={collectingDaily}
              onClick={() => void runDailyCollection()}
              className="inline-flex h-8 min-w-[104px] items-center justify-center gap-1.5 rounded-md bg-[#16a34a] px-3 text-[11px] font-semibold text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-50 transition-colors"
            >
              {collectingDaily ? <LoaderCircle size={13} className="animate-spin" /> : <Play size={13} />}
              {dailyCollectionButtonText(dailyExecution)}
            </button>
          )}
        </div>
      </div>

      <section className="rounded-lg border border-[#2a2a2a] bg-[#141414] overflow-hidden">
        <div className="flex items-center gap-1 px-4 py-3 border-b border-[#2a2a2a] bg-[#101010]">
          {tabs.filter(tab => details || tab.key !== "REALTIME").map((tab) => {
            const active = selectedTab === tab.key;
            return (
              <button
                key={tab.key}
                type="button"
                onClick={() => selectTab(tab.key)}
                className={`rounded-md px-3 py-1.5 text-xs transition-colors ${
                  active
                    ? "bg-[#16a34a]/20 text-[#4ade80] font-semibold"
                    : "text-gray-400 hover:bg-[#1a1a1a] hover:text-white"
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>
      </section>

      {!details && barometer && barometer.period !== "REALTIME" && (
        <div hidden={loading || selectedTab !== barometer.period}>
          <TurnoverMap data={barometer} />
        </div>
      )}

      {details && <section className="grid grid-cols-3 gap-3">
        <MetricCard label={primaryMetric.label} value={primaryMetric.value} />
        <MetricCard label="카테고리" value={formatNumber(summary.groupCount)} />
        <MetricCard label="ETF" value={formatNumber(summary.itemCount)} />
      </section>}

      {collecting && (
        <PanelMessage
          message="실시간 ETF 데이터를 수집 중입니다."
          detail="활성 ETF 목록을 기준으로 현재가와 등락률을 조회하고 있습니다."
        />
      )}
      {collectingDaily && (
        <PanelMessage
          message="ETF 종가 데이터를 수집 중입니다. 상태를 폴링 중입니다."
          detail={dailyCollectionDetail(dailyExecution)}
        />
      )}

      {collectionNotice && !collecting && !collectingDaily && (
        <PanelMessage
          tone={collectionNotice.tone}
          message={collectionNotice.message}
          detail={collectionNotice.detail}
        />
      )}

      {loading && <PanelMessage message="바로미터 데이터를 불러오는 중입니다." />}
      {!loading && emptyMessage && (
        <PanelMessage
          icon
          message="표시할 바로미터 데이터가 없습니다."
          detail={emptyMessage}
        />
      )}
      {!loading && errorMessage && (
        <PanelMessage
          tone="error"
          message="바로미터 조회에 실패했습니다."
          detail={errorMessage}
        />
      )}
      {details && !loading && barometer && (
        <BarometerGroups
          period={selectedTab}
          groups={barometer.groups}
          highlightedTicker={selectedTab === initialPeriod ? highlightedTicker : undefined}
          dailyDateColumns={dailyDateColumns}
          realtimeSnapshotAt={barometer.snapshotAt}
        />
      )}
    </div>
  );
}

function summarizeCollectionFailures(barometer: EtfBarometerView): string | null {
  const failedItems = barometer.groups
    .flatMap((group) => group.items)
    .filter((item) => item.status === "FAILED");
  if (failedItems.length === 0) {
    return null;
  }

  const messages = Array.from(new Set(
    failedItems
      .map((item) => item.message)
      .filter((message): message is string => Boolean(message)),
  ));
  const detail = messages.length > 0 ? ` 원인: ${messages.slice(0, 2).join(" / ")}` : "";
  return `${failedItems.length}개 ETF 수집 실패.${detail}`;
}

function toDisplayError(error: unknown): string {
  if (error instanceof ApiError) {
    return `[${error.status} ${error.error}] ${error.message}`;
  }
  return error instanceof Error ? error.message : "알 수 없는 오류가 발생했습니다.";
}

function isTerminalCollectStatus(status: CollectExecution["status"]): boolean {
  return status === "SUCCESS" || status === "PARTIAL_FAILED" || status === "FAILED";
}

function dailyCollectionButtonText(execution: CollectExecution | CollectExecutionStartResponse | null): string {
  if (!execution) {
    return "데이터 수집 실행";
  }
  if (execution.status === "PENDING") {
    return "수집 시작";
  }
  if (execution.status === "PARTIAL_FAILED") {
    return `일부 실패 ${formatNumber(execution.successCount)}/${formatNumber(execution.totalCount)}`;
  }
  if (execution.status === "FAILED") {
    return "수집 실패";
  }
  if (execution.status === "SUCCESS") {
    return "데이터 수집 실행";
  }
  return `폴링 중 ${formatNumber(processedCollectCount(execution))}/${formatNumber(execution.totalCount)}`;
}

function dailyCollectionDetail(execution: CollectExecution | CollectExecutionStartResponse | null): string {
  if (!execution) {
    return "폴링 중 · 활성 ETF 목록을 기준으로 일봉 종가와 거래량을 순차 조회하고 있습니다.";
  }
  return `폴링 중 · 기준일 ${formatDate(execution.toDate)} · 처리 ${formatNumber(processedCollectCount(execution))} / 전체 ${formatNumber(execution.totalCount)}`;
}

function processedCollectCount(execution: CollectExecution | CollectExecutionStartResponse): number {
  return Math.min(execution.totalCount, execution.successCount + execution.failedCount);
}

function resolvePrimaryMetric(period: BarometerPeriod, barometer: EtfBarometerView | null, dates: string[]) {
  if (period === "REALTIME") {
    return { label: "수집 시간", value: formatDateTime(barometer?.snapshotAt) };
  }
  if (period === "DAILY") {
    return {
      label: "기간",
      value: dates.length > 0 ? `${formatDate(dates[0])} ~ ${formatDate(dates.at(-1))}` : "-",
    };
  }
  return {
    label: "기간",
    value: barometer?.startDate && barometer.endDate
      ? `${formatDate(barometer.startDate)} ~ ${formatDate(barometer.endDate)}`
      : "-",
  };
}

function resolveDailyDateColumns(period: BarometerPeriod, barometer: EtfBarometerView | null): string[] {
  if (period !== "DAILY") {
    return [];
  }
  if (barometer?.tradeDates?.length) {
    return barometer.tradeDates.slice(-7);
  }
  return recentBusinessDates(new Date(), 7);
}

function recentBusinessDates(baseDate: Date, count: number): string[] {
  const dates: string[] = [];
  const cursor = new Date(baseDate);
  while (dates.length < count) {
    const day = cursor.getDay();
    if (day !== 0 && day !== 6) {
      dates.push(toLocalDateString(cursor));
    }
    cursor.setDate(cursor.getDate() - 1);
  }
  return dates.reverse();
}

function toLocalDateString(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function MetricCard({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-lg bg-[#141414] border border-[#2a2a2a] p-4">
      <p className="text-[11px] text-gray-500 font-semibold uppercase">{label}</p>
      <p className="text-lg font-bold text-white mt-2">{value}</p>
    </div>
  );
}

function PanelMessage({
  message,
  detail,
  icon = false,
  tone = "muted",
}: {
  message: string;
  detail?: string;
  icon?: boolean;
  tone?: "muted" | "error";
}) {
  return (
    <section className={`rounded-lg border p-8 text-center ${tone === "error" ? "border-red-900/60 bg-red-950/20" : "border-[#2a2a2a] bg-[#141414]"}`}>
      {icon && <BarChart3 size={24} className="mx-auto mb-3 text-[#4ade80]" />}
      <p className={`text-sm font-medium ${tone === "error" ? "text-red-200" : "text-white"}`}>{message}</p>
      {detail && <p className="text-xs text-gray-500 mt-2">{detail}</p>}
    </section>
  );
}
