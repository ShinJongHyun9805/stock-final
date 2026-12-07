export function formatDate(value: string | null | undefined): string {
  if (!value) {
    return "-";
  }
  return value;
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return "-";
  }
  return new Intl.DateTimeFormat("ko-KR", {
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

export function formatNumber(value: number | null | undefined): string {
  if (value == null) {
    return "-";
  }
  return new Intl.NumberFormat("ko-KR").format(value);
}

export function formatCurrency(value: number | null | undefined): string {
  if (value == null) {
    return "-";
  }
  return new Intl.NumberFormat("ko-KR", {
    maximumFractionDigits: 2,
  }).format(value);
}

const CANDLE_PRICE_FORMAT = new Intl.NumberFormat("ko-KR", { maximumFractionDigits: 2 });
const USD_CANDLE_PRICE_FORMAT = new Intl.NumberFormat("ko-KR", {
  style: "currency", currency: "USD", currencyDisplay: "narrowSymbol", minimumFractionDigits: 2, maximumFractionDigits: 4,
});

export function formatCandlePrice(value: number, currency: string): string {
  if (currency === "USD") return USD_CANDLE_PRICE_FORMAT.format(value);
  const amount = CANDLE_PRICE_FORMAT.format(value);
  if (currency === "KRW") return `${amount}원`;
  return currency ? `${amount} ${currency}` : amount;
}
