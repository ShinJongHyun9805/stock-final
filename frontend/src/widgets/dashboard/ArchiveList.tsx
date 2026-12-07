import { ChevronRight } from "lucide-react";

const mockArchive = [
  { date: "11/20", label: "시장 리포트", desc: "기술주 강세, 반도체 섹터 상대 강도 개선..." },
  { date: "11/19", label: "시장 리포트", desc: "방어주 자금 이동 신호, XLP XLU 상대 강도 상승..." },
  { date: "11/18", label: "시장 리포트", desc: "성장주 대비 가치주 상대 강도 회복세 확인..." },
  { date: "11/17", label: "시장 리포트", desc: "에너지 섹터 52주 고점 근접, 거래량 동반 상승..." },
  { date: "11/16", label: "시장 리포트", desc: "전체 ETF 자금 흐름 추정 점수 하락 전환..." },
];

export default function ArchiveList() {
  return (
    <div className="bg-[#141414] border border-[#2a2a2a] rounded-lg p-5 flex min-h-0 max-h-[calc(100vh-13.5rem)] flex-col gap-3">
      <div className="flex shrink-0 items-center justify-between">
        <h2 className="text-sm font-semibold text-white">아카이브</h2>
        <span className="text-xs text-gray-500">지난 시장 흐름을 확인해보세요.</span>
      </div>

      <div className="flex min-h-0 flex-col gap-1 overflow-y-auto pr-1">
        {mockArchive.map((item, i) => (
          <button
            key={i}
            className="flex items-center gap-3 p-3 rounded-md hover:bg-[#1a1a1a] transition-colors group text-left"
          >
            <div className="w-8 h-8 rounded-md bg-[#1a1a1a] border border-[#2a2a2a] flex items-center justify-center shrink-0">
              <span className="text-[10px] font-bold text-[#4ade80]">
                {item.date}
              </span>
            </div>
            <div className="flex-1 min-w-0">
              <p className="text-xs font-medium text-white">
                {item.label}
              </p>
              <p className="text-[11px] text-gray-500 truncate">{item.desc}</p>
            </div>
            <ChevronRight size={14} className="text-gray-600 group-hover:text-gray-400 shrink-0" />
          </button>
        ))}
      </div>
    </div>
  );
}
