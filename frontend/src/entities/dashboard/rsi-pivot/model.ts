import type { ChartTimeframe } from "../timeframe";

export interface AnalysisBar {
  time: number;
  high: number;
  low: number;
  close: number;
}

export type Sample = number | null;

export const SHORT_STOCHASTIC_PERIODS = { kLength: 5, kSmoothing: 3, dLength: 3 };

export const RSI_PIVOT_SETTINGS = {
  repeatTouches: false,
  rsiPeriod: 14,
  lookback: 120,
  left: 3,
  right: 3,
  minGap: 5,
  touchTolerance: 1,
  approachDistance: 3,
  breakoutDistance: 1,
  breakoutConfirmationBars: 0,
  maxL3BreakDepth: 3,
  maxL3RecoveryBars: 3,
  pairingTolerance: 3,
  minRsiDrop: 2,
  minPriceRise: 0.005,
  minRsiRise: 2,
  minPriceDrop: 0.005,
  divergenceValidBars: null as number | null,
  invalidateDivergenceOnLowerLow: true,
  weights: { touches: 4, error: 1, duration: 1, recency: 2 },
};

// Keep historical ETF ranking and backtest calculations on the original 7 bars.
export const DASHBOARD_RSI_SETTINGS = { ...RSI_PIVOT_SETTINGS, repeatTouches: true, left: 2, right: 2 };
export const DASHBOARD_PIVOT_WIDTH = DASHBOARD_RSI_SETTINGS.left + 1 + DASHBOARD_RSI_SETTINGS.right;

export type RsiPivotSettings = typeof RSI_PIVOT_SETTINGS;

export interface Point {
  index: number;
  time: number;
  value: number;
}

export interface Pivot extends Point {
  kind: "high" | "low";
  confirmedAt: { index: number; time: number } | null;
}

export interface HigherLow {
  first: Pivot;
  second: Pivot;
}

export interface PivotSet {
  confirmed: Pivot[];
  candidates: Pivot[];
}

export type TrendState =
  | "NO_VALID_TRENDLINE"
  | "TWO_TOUCH"
  | "APPROACHING_THIRD_TOUCH"
  | "THIRD_TOUCH_CONTACT"
  | "THIRD_TOUCH_CONFIRMED"
  | "THIRD_TOUCH_REJECTED"
  | "APPROACHING_REPEAT"
  | "REPEAT_CONTACT"
  | "REPEAT_CONFIRMED"
  | "REPEAT_REJECTED"
  | "BREAKOUT_CANDIDATE"
  | "BREAKOUT_CONFIRMED"
  | "INVALIDATED";

export interface TouchEvent {
  index: number;
  time: number;
  lastIndex: number;
  distance: number;
  pivot: Pivot | null;
}

export interface LineEvent extends Point {
  ledPreviously?: boolean;
  kind: "approach" | "contact" | "reaction" | "pivot" | "attempt" | "return" | "break";
  ordinal: number;
  finalized: boolean;
  lineValue: number;
}

export interface Trendline {
  events: LineEvent[];
  attempts: number;
  start: Pivot;
  end: Pivot;
  slope: number;
  intercept: number;
  formedAt: { index: number; time: number };
  touches: TouchEvent[];
  score: number;
  state: Exclude<TrendState, "NO_VALID_TRENDLINE">;
  endedAt: Point | null;
  breakoutAt: Point | null;
  reasons: string[];
}

export interface SupportFollowUp {
  line: Trendline;
  l3Candidate?: Point;
  state: "TOUCH" | "REBOUNDED" | "BROKEN" | "RECOVERED";
  event: Point;
  finalized: boolean;
}

export interface BreakoutFollowUp {
  state: "WAITING" | "HOLDING" | "FAILED" | "ENDED";
  confirmedAt: Point;
  event: Pick<Point, "index" | "time">;
  through: Pick<Point, "index" | "time">;
  confirmationClose: number;
  pricePeak: (Point & { finalized: boolean }) | null;
}

export interface BreakoutStochastic {
  time: number;
  previous: number;
  value: number;
  finalized: boolean;
}

export interface PivotPair {
  rsi: Pivot;
  price: Pivot;
}

export interface DivergenceSignal {
  first: PivotPair;
  second: PivotPair;
  confirmedAt: { index: number; time: number } | null;
}

export interface Divergence extends DivergenceSignal {
  rsiRise: number;
  priceDrop: number;
}

export interface ConfirmedDivergence extends DivergenceSignal {
  confirmedAt: Point;
}

export interface L3Recovery {
  l3Candidate: Point;
  event: Point;
}

export interface BearishPattern {
  highs: PivotPair[];
  firstLow: Pivot | null;
  support: Trendline | null;
  supportEnd: Point | null;
  recovery?: L3Recovery;
}

export interface BreakdownFollowUp {
  state: "WAITING" | "HOLDING" | "RECOVERED" | "ENDED";
  line: Trendline;
  confirmedAt: Point;
  event: Pick<Point, "index" | "time">;
  confirmationClose: number;
  priceLow: (Point & { finalized: boolean }) | null;
}

export interface PriceContext {
  time: number;
  finalized: boolean;
  close: number;
  previousHigh: Pivot | null;
  priceState: "crossed" | "above" | "below" | null;
  k: Sample;
  traversal: { direction: "up" | "down"; start: number; end: number; bars: number; reversals: number } | null;
}

export interface RsiPivotAnalysis {
  priceContext: PriceContext | null;
  breakoutContext: PriceContext | null;
  symbol: string;
  timeframe: ChartTimeframe;
  asOf: number | null;
  barTime: number | null;
  barFinalized: boolean;
  rsiPeriod: number;
  currentRsi: Sample;
  resistanceValue: Sample;
  distance: Sample;
  resistance: Trendline | null;
  support: Trendline | null;
  supportFollowUp: SupportFollowUp | null;
  breakoutFollowUp: BreakoutFollowUp | null;
  breakoutStochastic: BreakoutStochastic | null;
  archivedResistance: Trendline[];
  resistanceHistory: Trendline[];
  supportHistory: Trendline[];
  signalLine: Trendline | null;
  state: TrendState;
  reasons: string[];
  rsiPivots: PivotSet;
  higherLow: { candidate: HigherLow | null; confirmed: HigherLow | null };
  pricePivots: PivotSet;
  divergenceHistory: ConfirmedDivergence[];
  bearishPatterns: BearishPattern[];
  blueSupportRecovery?: L3Recovery;
  bearishDivergence: {
    confirmed: DivergenceSignal | null;
    candidate: DivergenceSignal | null;
    invalidatedAt: Point | null;
    supportBreakAt: Point | null;
  };
  breakdownFollowUp: BreakdownFollowUp | null;
  divergence: {
    bullish: boolean;
    invalidatedAt: Point | null;
    confirmed: Divergence | null;
    candidate: Divergence | null;
  };
}
