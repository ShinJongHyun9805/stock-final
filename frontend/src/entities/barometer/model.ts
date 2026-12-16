export type BarometerPeriod = "DAILY" | "WEEKLY";

export interface EtfBarometerItem {
  etfId: number;
  ticker: string;
  name: string;
  closePrice: number | null;
  volume: number | null;
  tradingValue: number | null;
}

export interface EtfBarometerGroup {
  categoryId: number;
  categoryName: string;
  itemLabel: string;
  items: EtfBarometerItem[];
}

export interface EtfBarometer {
  tradeDate: string;
  groups: EtfBarometerGroup[];
}

export interface EtfBarometerViewItem {
  etfId: number;
  ticker: string;
  name: string;
  price: number | null;
  basePrice: number | null;
  change: number | null;
  changeRate: number | null;
  volume: number | null;
  tradingValue: number | null;
  previousTradingValue?: number | null;
  status: string;
  message: string | null;
  dailyChanges?: EtfBarometerDailyChange[];
}

export interface EtfBarometerDailyChange {
  tradeDate: string;
  closePrice: number | null;
  changeRate: number | null;
}

export interface EtfBarometerViewGroup {
  categoryId: number;
  categoryName: string;
  itemLabel: string;
  items: EtfBarometerViewItem[];
}

export interface EtfBarometerView {
  period: BarometerPeriod;
  tradeDate: string | null;
  startDate: string | null;
  endDate: string | null;
  tradeDates?: string[];
  groups: EtfBarometerViewGroup[];
}

export interface EtfStock {
  symbol: string;
  name: string;
  weight: number | null;
  asOfDate: string;
}
