import type { MarketDataFeed, OHLCV } from "@luxalgo/vela";
import type { DailyCandle, LiveChartSnapshot, LiveChartState, LiveChartTrade, MinuteSnapshot } from "@/src/entities/dashboard/model";
import { candleTime } from "@/src/entities/dashboard/rsi-pivot/analyze";
import type { ChartTimeframe } from "@/src/entities/dashboard/timeframe";

const TERMINAL_STATES = new Set<LiveChartState>(["PAUSED", "DISABLED", "REJECTED", "UNAVAILABLE"]);
const MAX_BROWSER_RETRIES = 4;

type CandlePair = { candle: DailyCandle; previous?: DailyCandle };

interface LiveChartCallbacks {
  onState: (state: LiveChartState) => void;
  onTrade: (trade: LiveChartTrade) => void;
  onCandle: () => void;
  onFinalization: () => void;
}

export function createLiveChartFeed(symbol: string, history: DailyCandle[], callbacks: LiveChartCallbacks,
  timeframe: ChartTimeframe = "1D", requestedAt?: number) {
  const duration = timeframe === "1D" ? 0 : Number(timeframe) * 60_000;
  const candles = [...history];
  const indexByTime = new Map(candles.map(({ tradeDate }, index) => [candleTime(tradeDate), index]));
  const exchangeDate = new Intl.DateTimeFormat("sv-SE", {
    timeZone: /^[0-9][A-Z0-9]{5}$/.test(symbol) ? "Asia/Seoul" : "America/New_York",
    year: "numeric", month: "2-digit", day: "2-digit",
  });
  let liveDate: string | undefined;
  let completedThrough = -Infinity;
  for (const candle of candles) {
    const time = candleTime(candle.tradeDate);
    if (!duration || time + duration <= (requestedAt ?? 0)) completedThrough = time;
  }
  let snapshotAt = requestedAt ?? 0;
  let minuteStreamReady = false;
  let asOf: number | undefined;
  // Retain one OHLC range per trade minute until REST covers it. A 5-minute snapshot may
  // include only the first few closed minutes while the socket is already in the next one.
  const minuteTrades = new Map<number, LiveChartTrade>();
  const recentTrades: LiveChartTrade[] = [];

  const feed: MarketDataFeed = {
    load: async () => candles.map(toBar),
    subscribe: (_market, onBar) => {
      function publish(candle: DailyCandle) {
        const bar = toBar(candle);
        const index = indexByTime.get(bar.time);
        if (index === undefined) {
          const latest = candles.at(-1);
          if (latest && bar.time <= candleTime(latest.tradeDate)) return;
          indexByTime.set(bar.time, candles.length);
          candles.push(candle);
        } else {
          const previous = candles[index];
          if (previous.open === candle.open && previous.high === candle.high && previous.low === candle.low &&
              previous.close === candle.close && previous.volume === candle.volume && previous.currency === candle.currency) return;
          candles[index] = candle;
        }
        onBar(bar);
        callbacks.onCandle();
      }

      function applyMinuteTrade(trade: LiveChartTrade, reconciled = false) {
        const start = Math.floor(trade.timestamp / duration) * duration;
        const last = candles.at(-1);
        const lastTime = last ? candleTime(last.tradeDate) : -Infinity;
        if (start < lastTime || start <= completedThrough) return;
        // After a gap, append the missing REST bars before opening a new bar in Vela.
        if (!reconciled && start > lastTime + duration && start > snapshotAt) return;
        const candle = last && start === lastTime ? last : {
          tradeDate: new Date(start).toISOString(), currency: trade.currency, volume: 0,
          open: trade.open, high: trade.high, low: trade.low, close: trade.price,
        };
        publish({ ...candle, high: Math.max(candle.high, trade.high), low: Math.min(candle.low, trade.low), close: trade.price });
      }

      return openLiveChart(symbol, state => {
        if (state === "CONNECTING" || state === "RECONNECTING") minuteStreamReady = false;
        callbacks.onState(state);
      }, (trade) => {
        callbacks.onTrade(trade);
        if (duration) {
          asOf = Math.max(asOf ?? 0, trade.timestamp);
          const minute = Math.floor(trade.timestamp / 60_000);
          const previous = minuteTrades.get(minute);
          minuteTrades.set(minute, previous ? { ...trade, open: previous.open,
            high: Math.max(trade.high, previous.high), low: Math.min(trade.low, previous.low) } : trade);
          if (minuteStreamReady) applyMinuteTrade(trade);
          return;
        }
        recentTrades.push(trade);
        if (recentTrades.length > 64) recentTrades.shift();
        const latest = candles.at(-1);
        if (latest && latest.tradeDate === liveDate && trade.tradeDate === liveDate) {
          asOf = Math.max(asOf ?? 0, trade.timestamp);
          publish(applyTrade(latest, trade));
        }
      }, ({ candles: snapshot, requestedAt }) => {
        if (duration || !snapshot.length) return;
        const day = exchangeDate.format(requestedAt);
        const previousFinalization = completedThrough;
        // Existing history is closed. A snapshot can close another bar only on a later exchange date.
        for (const candle of snapshot) {
          if (candle.tradeDate < day) completedThrough = Math.max(completedThrough, candleTime(candle.tradeDate));
        }
        const latest = snapshot.at(-1)?.tradeDate;
        liveDate = latest === day ? latest : undefined;
        asOf = Math.max(asOf ?? 0, requestedAt);
        for (const candle of snapshot) {
          let current = candle;
          if (candle.tradeDate === liveDate) {
            for (const trade of recentTrades) {
              if (trade.timestamp >= requestedAt && trade.tradeDate === liveDate) {
                asOf = Math.max(asOf, trade.timestamp);
                current = applyTrade(current, trade);
              }
            }
          }
          publish(current);
        }
        if (previousFinalization !== completedThrough) callbacks.onFinalization();
      }, ({ candles: rows, requestedAt: at }) => {
        if (!duration || at < snapshotAt) return;
        snapshotAt = at;
        asOf = Math.max(asOf ?? 0, at);
        const previousFinalization = completedThrough;
        for (const { timestamp, coveredUntil, ...ohlcv } of rows) {
          const time = candleTime(timestamp);
          const coverage = Math.min(Date.parse(coveredUntil), at);
          let current = { ...ohlcv, tradeDate: timestamp };
          let pendingTrade = false;
          for (const [minute, trade] of minuteTrades) {
            if (trade.timestamp < time || trade.timestamp >= time + duration) continue;
            if (trade.timestamp < coverage) {
              minuteTrades.delete(minute);
            } else {
              pendingTrade = true;
              current = { ...current, high: Math.max(current.high, trade.high),
                low: Math.min(current.low, trade.low), close: trade.price };
            }
          }
          if (!pendingTrade && time + duration <= at) completedThrough = Math.max(completedThrough, time);
          publish(current);
        }
        minuteStreamReady = true;
        for (const trade of minuteTrades.values()) applyMinuteTrade(trade, true);
        if (previousFinalization !== completedThrough) callbacks.onFinalization();
      }, () => duration ? { minutes: timeframe, since: String(snapshotAt) } : undefined);
    },
  };

  function candleAt(time: number): CandlePair | null {
    const index = indexByTime.get(time);
    return index === undefined ? null : { candle: candles[index], previous: candles[index - 1] };
  }

  return { feed, candleAt, analysisTiming: () => ({ completedThrough, asOf, timeframe }) };
}

function applyTrade(candle: DailyCandle, trade: LiveChartTrade): DailyCandle {
  if (trade.tradeDate !== candle.tradeDate || trade.currency !== candle.currency) return candle;
  // The trade feed can drop frames. Keep volume from the authoritative OHLCV snapshot.
  return {
    ...candle,
    high: Math.max(candle.high, trade.high),
    low: Math.min(candle.low, trade.low),
    close: trade.price,
  };
}

function toBar({ tradeDate, open, high, low, close, volume }: DailyCandle): OHLCV {
  return { time: candleTime(tradeDate), open, high, low, close, volume };
}

function openLiveChart(
  symbol: string,
  onState: (state: LiveChartState) => void,
  onTrade: (trade: LiveChartTrade) => void,
  onSnapshot: (snapshot: LiveChartSnapshot) => void,
  onMinuteSnapshot: (snapshot: MinuteSnapshot) => void,
  minuteParams: () => { minutes: string; since: string } | undefined,
): () => void {
  let source: EventSource | undefined;
  let timer: number | undefined;
  let retries = 0;
  let openedAt = 0;

  function close() {
    window.clearTimeout(timer);
    timer = undefined;
    source?.close();
    source = undefined;
  }

  function connect() {
    timer = undefined;
    if (document.hidden) return;
    const query = new URLSearchParams({ symbol, ...minuteParams() });
    const stream = new EventSource(`/api/v1/dashboard/live-chart?${query}`);
    source = stream;
    stream.onopen = () => { openedAt = Date.now(); };
    stream.onerror = () => {
      if (source !== stream) return;
      const retryable = stream.readyState === EventSource.CONNECTING;
      close();
      if (openedAt && Date.now() - openedAt >= 30_000) retries = 0;
      if (!retryable || document.hidden || retries >= MAX_BROWSER_RETRIES) {
        onState("UNAVAILABLE");
        return;
      }
      onState("RECONNECTING");
      timer = window.setTimeout(connect, 1_000 * 2 ** retries++ + Math.random() * 500);
    };
    function listen<T>(name: string, handler: (payload: T) => void) {
      stream.addEventListener(name, (event: MessageEvent<string>) => {
        if (source !== stream) return;
        let payload: T;
        try {
          payload = JSON.parse(event.data) as T;
        } catch {
          return;
        }
        handler(payload);
      });
    }
    listen<{ state: LiveChartState }>("status", ({ state }) => {
      onState(state);
      if (TERMINAL_STATES.has(state)) close();
    });
    listen("trade", onTrade);
    listen("snapshot", onSnapshot);
    listen("minute-snapshot", onMinuteSnapshot);
  }

  function resume() {
    if (document.hidden || source || timer !== undefined) return;
    retries = 0;
    openedAt = 0;
    onState("CONNECTING");
    timer = window.setTimeout(connect, 350);
  }

  function visibilityChanged() {
    if (document.hidden) close();
    else resume();
  }

  document.addEventListener("visibilitychange", visibilityChanged);
  window.addEventListener("pagehide", close);
  window.addEventListener("pageshow", resume);
  resume();
  return () => {
    close();
    document.removeEventListener("visibilitychange", visibilityChanged);
    window.removeEventListener("pagehide", close);
    window.removeEventListener("pageshow", resume);
  };
}
