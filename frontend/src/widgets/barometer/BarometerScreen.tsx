"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { BarChart3, LoaderCircle, Play, Search } from "lucide-react";
import {
  getDailyTable,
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
import { formatDate, formatNumber } from "@/src/shared/lib/format";

import { BarometerGroups } from "./BarometerGroups";
import { TurnoverMap } from "@/src/widgets/barometer/TurnoverMap";

const tabs: { key: BarometerPeriod; label: string }[] = [
  { key: "DAILY", label: "일별" },
  { key: "WEEKLY", label: "주별" },
];

const DEFAULT_PERIOD: BarometerPeriod = "DAILY";

type CollectionNotice = {
  tone: "muted" | "error";
  message: string;
  detail?: string;
};

export function BarometerScreen({ view, initialDate = "", highlightedTicker }: {
  view: "map" | "details";
  initialDate?: string;
  highlightedTicker?: string;
}) {
  const [asOf, setAsOf] = useState(initialDate);
  const [search, setSearch] = useState("");
  const details = view === "details";
  const { user } = useAuth();
  const [barometer, setBarometer] = useState<EtfBarometerView | null>(null);
  const [selectedTab, setSelectedTab] = useState<BarometerPeriod>(DEFAULT_PERIOD);
  const [loading, setLoading] = useState(true);
  const [table, setTable] = useState<Awaited<ReturnType<typeof getDailyTable>>>();
  const [collectingDaily, setCollectingDaily] = useState(false);
  const [dailyExecutionId, setDailyExecutionId] = useState<number | null>(null);
  const [dailyExecution, setDailyExecution] = useState<CollectExecution | CollectExecutionStartResponse | null>(null);
  const [emptyMessage, setEmptyMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [collectionNotice, setCollectionNotice] = useState<CollectionNotice | null>(null);

  const isAdmin = user?.role === "ADMIN";

  const requestId = useRef(0);
  const activeTab = useRef<BarometerPeriod>(DEFAULT_PERIOD);
  const loadBarometer = useCallback((period: BarometerPeriod, signal?: AbortSignal) => {
    const id = ++requestId.current;
    const current = () => !signal?.aborted && id === requestId.current;
    const request = details
      ? getDailyTable(signal, asOf).then(data => { if (current()) setTable(data); })
      : getEtfBarometer(period, signal, asOf).then(data => { if (current()) setBarometer(data); });
    return request.catch((error: unknown) => {
      if (!current()) return;
      setTable(undefined);
      setBarometer(null);
      if (error instanceof ApiError && error.status === 404) {
        setEmptyMessage(error.message);
      } else {
        setErrorMessage(error instanceof Error ? error.message : "바로미터 조회에 실패했습니다.");
      }
    }).finally(() => {
      if (!signal?.aborted && id === requestId.current) setLoading(false);
    });
  }, [asOf, details]);

  const selectTab = (period: BarometerPeriod) => {
    activeTab.current = period;
    setSelectedTab(period);
    setLoading(true);
    setEmptyMessage(null);
    setErrorMessage(null);
    setCollectionNotice(null);
    void loadBarometer(period);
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
    setEmptyMessage(null);
    setErrorMessage(null);
    await loadBarometer(activeTab.current);
    const failed = execution.status !== "SUCCESS";
    const upToDate = !failed && execution.totalCount === 0;
    const notice = {
      tone: failed ? "error" : "muted",
      message: failed ? "종가 수집에 실패한 항목이 있습니다." : upToDate ? "이미 최신 상태입니다." : "종가 수집이 완료되었습니다.",
      detail: `기준일 ${formatDate(execution.toDate)} · ${upToDate
        ? "누락된 거래일이 없습니다."
        : `수집 구간 ${formatNumber(execution.successCount)} / ${formatNumber(execution.totalCount)} 성공`}`,
    } satisfies CollectionNotice;
    setCollectionNotice(notice);
    window.alert(`${notice.message}\n${notice.detail}`);
  }, [loadBarometer]);

  useEffect(() => {
    const controller = new AbortController();
    void loadBarometer(activeTab.current, controller.signal);
    return () => controller.abort();
  }, [loadBarometer]);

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

  return (
    <div className={details ? "flex min-w-0 flex-col gap-4 p-3 md:p-6" : "p-6 flex flex-col gap-6"}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-white">{details ? "ETF 시세 추이" : "ETF 바로미터"}</h1>
          <p className="text-xs text-gray-500 mt-0.5">
            {details ? "최근 7거래일 · 종가와 전 거래일 대비 등락률" : "일별·주별로 섹터와 ETF의 거래 비중 변화를 확인합니다."}
          </p>
        </div>
        <div className="flex items-center gap-2">
          {isAdmin && selectedTab === "DAILY" && (
            <button
              type="button"
              disabled={collectingDaily}
              onClick={() => void runDailyCollection()}
              className="inline-flex h-8 min-w-[104px] items-center justify-center gap-1.5 rounded-md bg-[#16a34a] px-3 text-[11px] font-semibold text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-50 transition-colors"
            >
              {collectingDaily ? <LoaderCircle size={13} className="animate-spin" /> : <Play size={13} />}
              {collectingDaily ? "수집 중" : "데이터 수집"}
              {collectingDaily && dailyExecution && (
                <span className="tabular-nums">
                  {formatNumber(processedCollectCount(dailyExecution))}/{formatNumber(dailyExecution.totalCount)}
                </span>
              )}
            </button>
          )}
        </div>
      </div>

      <section className={details ? "flex flex-wrap items-center justify-between gap-3" : "rounded-lg border border-[#2a2a2a] bg-[#141414] overflow-hidden"}>
        {details && (
          <label className="flex h-9 w-full items-center gap-2 rounded-lg border border-[#303438] bg-[#15181b] px-3 focus-within:border-emerald-500 md:w-72">
            <Search size={15} className="text-gray-400" aria-hidden="true" />
            <input type="search" aria-label="ETF 검색" placeholder="티커, 종목명, 그룹 검색" value={search}
              onChange={event => setSearch(event.target.value)}
              className="min-w-0 flex-1 bg-transparent text-sm text-white outline-none placeholder:text-gray-500" />
          </label>
        )}
        <div className={details ? "flex flex-wrap items-center gap-2" : "flex items-center gap-1 px-4 py-3 border-b border-[#2a2a2a] bg-[#101010]"}>
          <label className="flex items-center gap-2 text-xs text-gray-300">기준일
            <input type="date" aria-label="조회 기준일" value={asOf} max={toLocalDateString(new Date())}
              className="rounded border border-gray-700 bg-[#181c20] px-2 py-1.5 text-white [color-scheme:dark]"
              onChange={e => { setLoading(true); setEmptyMessage(null); setErrorMessage(null); setAsOf(e.target.value); }} />
          </label>
          {asOf && <button type="button" className="rounded-md px-2 py-1 text-xs text-emerald-300 hover:bg-emerald-400/10" onClick={() => { setLoading(true); setEmptyMessage(null); setErrorMessage(null); setAsOf(""); }}>최신</button>}
          {!details && tabs.map((tab) => {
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

      {!details && barometer && (
        <div hidden={loading || selectedTab !== barometer.period}>
          <TurnoverMap key={barometer.tradeDate} data={barometer} historical={!!asOf} />
        </div>
      )}

      {collectingDaily && (
        <PanelMessage
          message="ETF 종가와 거래량을 수집하고 있습니다."
          detail={dailyCollectionDetail(dailyExecution)}
        />
      )}

      {collectionNotice && !collectingDaily && (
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
      {details && !loading && table && (
        <BarometerGroups table={table} highlightedTicker={highlightedTicker} search={search} />
      )}
    </div>
  );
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

function dailyCollectionDetail(execution: CollectExecution | CollectExecutionStartResponse | null): string {
  if (!execution) {
    return "미국 거래일과 ETF별 수집 범위를 확인하고 있습니다.";
  }
  return `기준일 ${formatDate(execution.toDate)} · 처리 ${formatNumber(processedCollectCount(execution))} / 전체 ${formatNumber(execution.totalCount)}`;
}

function processedCollectCount(execution: CollectExecution | CollectExecutionStartResponse): number {
  return Math.min(execution.totalCount, execution.successCount + execution.failedCount);
}

function toLocalDateString(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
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
