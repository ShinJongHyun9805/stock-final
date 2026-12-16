import { BarometerScreen } from "@/src/widgets/barometer/BarometerScreen";

export default async function BarometerDetailsPage({ searchParams }: PageProps<"/barometer2">) {
  const params = await searchParams;
  const ticker = typeof params.ticker === "string" ? params.ticker.trim().toUpperCase() : undefined;
  const date = typeof params.asOf === "string" && /^\d{4}-\d{2}-\d{2}$/.test(params.asOf) ? params.asOf : "";
  return <BarometerScreen key={`${ticker ?? ""}-${date}`} initialDate={date} view="details" highlightedTicker={ticker} />;
}
