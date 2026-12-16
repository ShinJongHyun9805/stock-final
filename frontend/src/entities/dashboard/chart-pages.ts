export interface ChartPages {
  symbols: string[];
  names: Record<string, string>;
  index: number;
}

export const SYMBOL_PATTERN = /^[A-Z0-9][A-Z0-9.-]{0,19}$/;

export function selectChart(pages: ChartPages, ticker: string, name?: string): ChartPages {
  const index = pages.symbols.indexOf(ticker);
  const names = name ? { ...pages.names, [ticker]: name } : pages.names;
  if (index === -1) {
    return { symbols: [...pages.symbols, ticker], names, index: pages.symbols.length };
  }
  return { ...pages, names, index };
}
