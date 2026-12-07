import { BarometerScreen } from "@/src/widgets/barometer/BarometerScreen";

export default async function BarometerDetailsPage({ searchParams }: PageProps<"/barometer2">) {
  const params = await searchParams;
  const ticker = typeof params.ticker === "string" ? params.ticker.trim().toUpperCase() : undefined;
  const period = params.period === "WEEKLY" ? "WEEKLY" : "DAILY";
  return <BarometerScreen key={`${period}-${ticker ?? ""}`} view="details" initialPeriod={period} highlightedTicker={ticker} />;
}
