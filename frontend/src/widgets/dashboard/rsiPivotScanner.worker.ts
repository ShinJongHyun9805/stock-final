import { scanRsiMarkets, type ScanMarket, type ScanMessage } from "@/src/entities/dashboard/rsi-pivot/screener";

self.onmessage = ({ data }: MessageEvent<ScanMarket[]>) => {
  let response: ScanMessage;
  try {
    response = { result: scanRsiMarkets(data) };
  } catch (cause) {
    response = { error: cause instanceof Error ? cause.message : "종목을 분석하지 못했습니다." };
  }
  self.postMessage(response);
};
