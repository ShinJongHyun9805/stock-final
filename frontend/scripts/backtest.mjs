import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { join } from "node:path";
import { tmpdir } from "node:os";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const psql = input => execFileSync("docker", ["compose","exec","-T","postgres","psql","-X","-qAt","-U","stock","-d","stock","-v","ON_ERROR_STOP=1"],
  { input, encoding: "utf8", maxBuffer: 32 * 1024 * 1024 });
const query = `SELECT json_build_object('ticker',ticker,'bars',json_agg(json_build_object(
  'date', trade_date, 'previousDate',previous_trade_date, 'open',open_price,'high',high_price,
  'low',low_price,'close',close_price,'volume',volume) ORDER BY trade_date))
  FROM etf_price JOIN etf USING(etf_id) WHERE active GROUP BY ticker ORDER BY ticker;`;

function save(days, snapshot) {
  const ranks = [], arrows = [];
  for (const {date, ranking, rotation} of days) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) throw Error("Invalid date");
    for (const {ticker, position, total, parts} of ranking) {
      ranks.push([date,ticker,position,total,parts.rsi,parts.flow,parts.trend,parts.stoch,parts.dmi].join("\t"));
    }
    if (!rotation) continue;
    const {from:a,to:b} = rotation;
    arrows.push([date,a.tickers.join(","),b.tickers.join(","),a.sector,b.sector,a.rate,b.rate,
      a.value,b.value,a.growth,b.growth].join("\t"));
  }
  if (!arrows.length || !ranks.length || psql(query) !== snapshot) throw Error("Check source data before saving");
  const fields = "trade_date,from_ticker,to_ticker,from_sector,to_sector,from_change_rate,to_change_rate,from_trading_value,to_trading_value,from_trading_value_growth,to_trading_value_growth";
  console.log(psql(`BEGIN;
    ${readFileSync(new URL("./history.sql", import.meta.url),"utf8")}
    COPY ranks FROM STDIN;
${ranks.join("\n")}
\\.
    COPY arrows (${fields}) FROM STDIN;
${arrows.join("\n")}
\\.
    SELECT 'Changed directions: ' || count(*) FROM etf_rotation_history h JOIN arrows a USING(trade_date)
      WHERE (h.from_ticker,h.to_ticker) <> (a.from_ticker,a.to_ticker);
    DELETE FROM etf_ranking_history WHERE trade_date BETWEEN (SELECT min(trade_date) FROM ranks) AND (SELECT max(trade_date) FROM ranks);
    INSERT INTO etf_ranking_history SELECT * FROM ranks;
    DELETE FROM etf_rotation_history h WHERE trade_date BETWEEN '${days[1].date}' AND '${days.at(-1).date}'
      AND NOT EXISTS (SELECT FROM arrows a WHERE a.trade_date=h.trade_date);
    INSERT INTO etf_rotation_history (${fields}) SELECT ${fields} FROM arrows
      ON CONFLICT (trade_date) DO UPDATE SET ${fields.split(",").slice(1).map(k => k+"=excluded."+k).join(",")};
    COMMIT;`));
}

const out = mkdtempSync(join(tmpdir(),"etf-backtest-"));
try {
  execFileSync(process.execPath,[require.resolve("typescript/bin/tsc"),"--target","ES2022","--module","commonjs",
    "--strict","--skipLibCheck","--outDir",out,"src/entities/backtest/touch-study.ts","src/entities/backtest/day-study.ts"],{stdio:"inherit"});
  const {buildHistory} = require(join(out,"backtest/history.js"));
  const {simulate,simulatePicks,breakoutPicks,strategies,compare,dayTradeReport} = require(join(out,"backtest/engine.js"));
  const snapshot = psql(query);
  const series = snapshot.trim().split("\n").map(s => JSON.parse(s));
  const dates = series.find(s => s.ticker === "SOXX").bars.map(b => b.date);
  const days = buildHistory({dates,series});
  console.log({start:days[199].date,end:days.at(-1).date,sessions:days.length,
    rankings:days.reduce((n,d)=>n+d.ranking.length,0), arrows:days.filter(d=>d.rotation).length,
    latest:days.at(-1).ranking.slice(0,3).map(r=>[r.ticker,r.total])});
  console.table(Object.keys(strategies).map(key => {
    const {trades,curve,...metrics} = simulate(days,key);
    return {...metrics,trades:trades.length,last:curve.at(-1).date};
  }));
  for (const fee of [5,10]) console.log({fee}, JSON.stringify(compare(days,fee)));
  for (const fee of [0,5]) console.log({fee,top:simulate(days,"top",5,fee).total,all:simulate(days,"all",5,fee).total});
  for (const fee of [0,5,10]) {
    console.log("당일 매매 비용(bp)",fee);
    console.table(dayTradeReport(Object.keys(strategies).map(key => simulate(days,key,1,fee))));
  }
  const split = days.findIndex(d => d.date >= "2026-01-01");
  for (const minimum of [0,1.5,2]) {
    const periods = {full:days};
    if (split > 200) {
      periods.early = days.slice(0,split);
      periods.late = days.slice(split-1);
    }
    for (const [period, rows] of Object.entries(periods)) {
      const {trades,total,cagr,mdd,winRate} = simulatePicks(rows,"breakout",1,5,d => breakoutPicks(d,minimum));
      console.log("Breakout",period,minimum,JSON.stringify({sessions:trades.length,total,cagr,mdd,winRate,
        profit:Math.round(total*10_000_000)}));
    }
  }
  const {dayStudy} = require(join(out,"backtest/day-study.js"));
  const daily = dayStudy(days,series,5);
  const pct = v => v == null ? "-" : (v*100).toFixed(2)+"%";
  console.table(daily.map(r=>({strategy:r.label,profit:r.profit,total:pct(r.total),CAGR:pct(r.cagr),
    MDD:pct(r.mdd),wins:pct(r.winRate),sessions:r.count,through2025:pct(r.early),since2026:pct(r.late),
    doubleCost:pct(r.stress),withoutBest:pct(r.withoutBest)})));
  const {rotationStudy} = require(join(out,"backtest/rotation-study.js"));
  for (const fee of [5,10]) {
    const study = rotationStudy(days,fee);
    if (study) console.log("Study",fee,JSON.stringify(study));
  }
  const {touchStudy} = require(join(out,"backtest/touch-study.js"));
  days.slice(0,-1).forEach((d,i) => d.touches.filter(t=>t.fourth).forEach(t=>{
    console.log("Fourth",d.date,t.ticker,JSON.stringify(t.fourth),days[i+1].date,
      days[i+1].prices[t.ticker].close/days[i+1].prices[t.ticker].open*0.9995/1.0005-1);
  }));
  console.log("Touches",JSON.stringify(touchStudy(days,5)));
  if (process.argv.includes("--save")) save(days,snapshot);
} finally {
  rmSync(out,{recursive:true,force:true});
}
