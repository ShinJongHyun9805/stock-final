import type { Indicators } from "./analysis";

export const criteria = {
  rsi: { name: "RSI", max: 25, rule: "기본 12점. 최근 유효한 확정 다이버전스 ±7점, 최근 5일 지지 반등·회복·저항 돌파 +6점 또는 지지 이탈 −6점" },
  flow: { name: "거래 활동", max: 20, rule: "기본 10점. 등락 방향에 따라 ±4점, 전일 대비 거래대금 증가 시 ±3점, 직전 20일 평균 이상 거래량이면 ±3점 추가" },
  trend: { name: "이동평균", max: 15, rule: "종가가 20일선 위, 20일선이 60일선 위, 60일선이 200일선 위인 조건마다 5점" },
  stoch: { name: "Slow Stochastic", max: 15, rule: "5·3·3 기준 골든크로스 15점, K 우세 10점, 동일 7점, D 우세 5점, 데드크로스 0점" },
  dmi: { name: "DMI / ADX", max: 15, rule: "14일 기준 +DI 우세 10점, −DI 우세 5점, 동일 7점. ADX 25 이상이면 우세 방향으로 ±5점" },
  spy: { name: "SPY 상대강도", max: 10, rule: "20거래일 수익률 차이 1%p당 1점. 기본 5점에서 가감 후 반올림하고 0~10점으로 제한" },
};

export function score(x: Indicators) {
  const di = Math.sign(x.plus - x.minus);
  const parts = {
    rsi: Math.max(0, 12 + 7 * x.rsi.divergence + 6 * x.rsi.direction),
    flow: 10 + Math.sign(x.change) * (4 + (x.turnover > 0 ? 3 : 0) + (x.volumeRatio >= 1 ? 3 : 0)),
    trend: 5 * [x.close > x.ma20, x.ma20 > x.ma60, x.ma60 > x.ma200].filter(Boolean).length,
    stoch: x.cross > 0 ? 15 : x.cross < 0 ? 0 : x.k > x.d ? 10 : x.k < x.d ? 5 : 7,
    dmi: (di > 0 ? 10 : di < 0 ? 5 : 7) + (x.adx >= 25 ? 5 * di : 0),
    spy: x.excess === null ? null : Math.min(10, Math.max(0, Math.round(5 + x.excess))),
  };
  return { ...x, parts, total: Object.values(parts).reduce<number>((sum, n) => sum + (n ?? 0), 0) };
}

export function rank(rows: Indicators[]) {
  const sorted = rows.map(score).sort((a, b) => b.total - a.total || a.ticker.localeCompare(b.ticker));
  let position = 0;
  return sorted.map((row, i) => {
    if (row.total !== sorted[i - 1]?.total) position = i + 1;
    return { ...row, position };
  });
}

export type Ranked = ReturnType<typeof rank>[number];
