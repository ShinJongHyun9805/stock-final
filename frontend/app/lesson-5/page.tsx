"use client";

import { Suspense } from "react";
import { StockChartAnalysis } from "@/src/widgets/dashboard/StockChartAnalysis";
import { LessonChart } from "@/src/widgets/lesson5/LessonChart";

export default function LessonFivePage() {
  return (
    <div className="space-y-5 p-6">
      <header>
        <h1 className="text-xl font-bold text-white">5강 이평선 쌍봉</h1>
        <p className="mt-1 text-sm text-gray-400">두 봉우리와 중간 저점을 찾고 다음 종가에 따라 5이평이 어떻게 움직이는지 확인하세요.</p>
      </header>
      <Suspense fallback="차트 준비 중…">
        <StockChartAnalysis lessonChart={LessonChart} />
      </Suspense>
    </div>
  );
}
