"use client";

import { Zap } from "lucide-react";

export default function MarketBrief() {
  return (
    <div className="bg-[#141414] border border-[#2a2a2a] rounded-lg p-5 flex flex-col gap-4 h-full">
      <div className="flex items-center gap-2">
        <div className="w-2 h-2 rounded-full bg-[#16a34a]" />
        <h2 className="text-sm font-semibold text-white">오늘의 시장 브리핑</h2>
      </div>
      <p className="text-xs text-gray-500">브리핑 생성 전 화면 컴포넌트입니다.</p>

      <div className="flex-1 flex flex-col items-center justify-center gap-3 py-8">
        <div className="w-10 h-10 rounded-full bg-[#1a1a1a] border border-[#2a2a2a] flex items-center justify-center">
          <Zap size={18} className="text-gray-600" />
        </div>
        <p className="text-xs text-gray-500">아직 생성된 리포트가 없습니다.</p>
        <button className="mt-1 px-4 py-2 rounded-md bg-[#16a34a] text-white text-xs font-semibold hover:bg-[#15803d] transition-colors">
          지금 생성하기
        </button>
      </div>
    </div>
  );
}
