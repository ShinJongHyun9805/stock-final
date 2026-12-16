"use client";

import { Suspense, useEffect, useState } from "react";
import { RefreshCw, Sparkles } from "lucide-react";
import { getDashboardMarketIndices } from "@/src/entities/dashboard/api";
import type { MarketIndex } from "@/src/entities/dashboard/model";
import IndexCard from "@/src/widgets/dashboard/IndexCard";
import MarketBrief from "@/src/widgets/dashboard/MarketBrief";
import ArchiveList from "@/src/widgets/dashboard/ArchiveList";
import { StockChartAnalysis } from "@/src/widgets/dashboard/StockChartAnalysis";
import { formatDate, formatNumber } from "@/src/shared/lib/format";

export default function DashboardPage() {
  const [indices, setIndices] = useState<MarketIndex[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const today = new Date().toLocaleDateString("ko-KR", {
    year: "numeric",
    month: "long",
    day: "numeric",
    weekday: "long",
  });

  const loadIndices = async () => {
    setLoading(true);
    setErrorMessage(null);
    try {
      setIndices(await getDashboardMarketIndices());
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : "시장 지수 조회에 실패했습니다.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let ignore = false;

    async function loadInitialIndices() {
      try {
        const items = await getDashboardMarketIndices();
        if (!ignore) {
          setIndices(items);
        }
      } catch (error) {
        if (!ignore) {
          setErrorMessage(error instanceof Error ? error.message : "시장 지수 조회에 실패했습니다.");
        }
      } finally {
        if (!ignore) {
          setLoading(false);
        }
      }
    }

    void loadInitialIndices();
    return () => {
      ignore = true;
    };
  }, []);

  return (
    <div className="p-6 flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-white">대시보드</h1>
          <p className="text-xs text-gray-500 mt-0.5">{today}</p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => void loadIndices()}
            className="flex items-center gap-2 px-3 py-2 rounded-md bg-[#141414] border border-[#2a2a2a] text-xs text-gray-300 hover:border-[#16a34a] hover:text-[#4ade80] transition-colors"
          >
            <RefreshCw size={13} />
            지수 새로고침
          </button>
          <button className="flex items-center gap-2 px-3 py-2 rounded-md bg-[#141414] border border-[#2a2a2a] text-xs text-gray-300 hover:border-[#16a34a] hover:text-[#4ade80] transition-colors">
            <Sparkles size={13} />
            AI 분석 실행
          </button>
        </div>
      </div>

      {errorMessage && (
        <section className="rounded-lg border border-red-900/60 bg-red-950/20 p-4 text-sm text-red-200">
          {errorMessage}
        </section>
      )}

      <div className="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-5">
        {loading && (
          <IndexCard
            name="시장 지수"
            value="조회 중"
            caption="시장 데이터 요청 중"
            unavailable
          />
        )}
        {!loading && indices.map((index) => (
          <IndexCard
            key={index.code}
            name={`${index.name} (${index.providerSymbol})`}
            value={index.value == null ? "조회 실패" : formatNumber(index.value)}
            change={index.changeRate == null ? undefined : `${formatNumber(Math.abs(index.changeRate))}%`}
            isPositive={(index.change ?? 0) >= 0}
            caption={`${index.provider} · ${formatDate(index.tradeDate)}`}
            unavailable={index.value == null}
          />
        ))}
        {!loading && indices.length === 0 && !errorMessage && (
          <div className="rounded-lg border border-[#2a2a2a] bg-[#141414] p-8 text-center text-sm text-gray-500 md:col-span-2 xl:col-span-5">
            표시할 시장 지수 데이터가 없습니다.
          </div>
        )}
      </div>

      <Suspense fallback={null}>
        <StockChartAnalysis />
      </Suspense>

      <div className="grid grid-cols-2 gap-4">
        <div className="flex flex-col gap-4">
          <ArchiveList />
          <section className="bg-[#141414] border border-dashed border-[#2a2a2a] rounded-lg p-5 flex flex-col gap-3">
            <div className="flex items-center justify-between gap-3">
              <div>
                <p className="text-[11px] font-semibold text-[#4ade80]">TODO</p>
                <h2 className="text-sm font-semibold text-white">시장 이슈 흐름 분석 추가 예정</h2>
              </div>
              <span className="shrink-0 rounded-md border border-[#2a2a2a] px-2 py-1 text-[11px] text-gray-400">
                아이디어
              </span>
            </div>

            <div className="rounded-md border border-[#2a2a2a] bg-[#101010] p-4 text-xs text-gray-400 leading-6">
              마이크로소프트가 데이터센터, AI 경쟁에서 밀려났다
              <span className="px-2 text-gray-600">-&gt;</span>
              빅테크 반도체 포기?
              <span className="px-2 text-gray-600">-&gt;</span>
              퀀트?
            </div>
          </section>

          <section className="bg-[#141414] border border-dashed border-[#2a2a2a] rounded-lg p-5 flex flex-col gap-3">
            <div className="flex items-center justify-between gap-3">
              <div>
                <p className="text-[11px] font-semibold text-[#4ade80]">TODO</p>
                <h2 className="text-sm font-semibold text-white">채권</h2>
              </div>
              <span className="shrink-0 rounded-md border border-[#2a2a2a] px-2 py-1 text-[11px] text-gray-400">
                아이디어
              </span>
            </div>

            <div className="rounded-md border border-[#2a2a2a] bg-[#101010] p-4 text-xs text-gray-400 leading-6">
              장단기 금리 흐름과 주식 섹터 반응을 함께 확인하는 영역 예정
            </div>
          </section>
        </div>
        <MarketBrief />
      </div>
    </div>
  );
}

