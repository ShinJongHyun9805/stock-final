-- ETF별로 VALUES에 추가한다. 같은 ETF의 각 종목과 순위는 한 번씩만 기재한다.
-- 비중은 퍼센트 단위이며 미확인 시 NULL을 사용한다.
-- 각 출처의 갱신일 기준, stock_ticker에 등록된 상장 주식 중 편입 비중순으로 10개씩 선정.
-- IBIT는 구성 주식이 없어 제외 (https://www.ishares.com/us/products/333011/ishares-bitcoin-trust-etf).
WITH stocks (ticker, symbol, display_order, weight, as_of_date) AS (
    VALUES
        -- https://www.ssga.com/us/en/intermediary/etfs/state-street-technology-select-sector-spdr-etf-xlk
        ('XLK', 'AAPL',  1, 17.27, DATE '2026-12-11'),
        ('XLK', 'MSFT',  2, 11.42, DATE '2026-12-11'),
        ('XLK', 'NVDA',  3, 10.78, DATE '2026-12-11'),
        ('XLK', 'AVGO',  4,  5.83, DATE '2026-12-11'),
        ('XLK', 'AMD',   5,  4.34, DATE '2026-12-11'),
        ('XLK', 'MU',    6,  3.96, DATE '2026-12-11'),
        ('XLK', 'CSCO',  7,  3.28, DATE '2026-12-11'),
        ('XLK', 'PLTR',  8,  2.93, DATE '2026-12-11'),
        ('XLK', 'PANW',  9,  2.54, DATE '2026-12-11'),
        ('XLK', 'INTC', 10,  1.92, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/soxx/holdings/
        ('SOXX', 'AVGO',  1,  9.55, DATE '2026-12-11'),
        ('SOXX', 'AMD',   2,  9.00, DATE '2026-12-11'),
        ('SOXX', 'MU',    3,  7.96, DATE '2026-12-11'),
        ('SOXX', 'INTC',  4,  6.16, DATE '2026-12-11'),
        ('SOXX', 'NVDA',  5,  5.82, DATE '2026-12-11'),
        ('SOXX', 'TXN',   6,  5.33, DATE '2026-12-11'),
        ('SOXX', 'ADI',   7,  4.71, DATE '2026-12-11'),
        ('SOXX', 'QCOM',  8,  4.60, DATE '2026-12-11'),
        ('SOXX', 'MPWR',  9,  4.50, DATE '2026-12-11'),
        ('SOXX', 'NXPI', 10,  4.16, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/skyy/holdings/
        ('SKYY', 'IBM',  1,  4.59, DATE '2026-12-13'),
        ('SKYY', 'P',  2,  4.41, DATE '2026-12-13'),
        ('SKYY', 'NTSK',  3,  4.27, DATE '2026-12-13'),
        ('SKYY', 'AMZN',  4,  3.79, DATE '2026-12-13'),
        ('SKYY', 'ANET',  5,  3.78, DATE '2026-12-13'),
        ('SKYY', 'MSFT',  6,  3.38, DATE '2026-12-13'),
        ('SKYY', 'GOOGL',  7,  3.09, DATE '2026-12-13'),
        ('SKYY', 'APP',  8,  2.80, DATE '2026-12-13'),
        ('SKYY', 'CSCO',  9,  2.77, DATE '2026-12-13'),
        ('SKYY', 'S', 10,  2.74, DATE '2026-12-13'),

        -- https://stockanalysis.com/etf/cibr/holdings/
        ('CIBR', 'PANW',  1,  8.67, DATE '2026-12-13'),
        ('CIBR', 'CSCO',  2,  8.02, DATE '2026-12-13'),
        ('CIBR', 'FTNT',  3,  7.63, DATE '2026-12-13'),
        ('CIBR', 'CRWD',  4,  7.55, DATE '2026-12-13'),
        ('CIBR', 'AVGO',  5,  7.14, DATE '2026-12-13'),
        ('CIBR', 'ZS',  6,  4.52, DATE '2026-12-13'),
        ('CIBR', 'OKTA',  7,  4.01, DATE '2026-12-13'),
        ('CIBR', 'NET',  8,  3.82, DATE '2026-12-13'),
        ('CIBR', 'FFIV',  9,  3.14, DATE '2026-12-13'),
        ('CIBR', 'RBRK', 10,  2.37, DATE '2026-12-13'),

        -- https://stockanalysis.com/etf/xlv/holdings/
        ('XLV', 'LLY',  1, 16.92, DATE '2026-12-11'),
        ('XLV', 'JNJ',  2,  9.58, DATE '2026-12-11'),
        ('XLV', 'ABBV',  3,  7.90, DATE '2026-12-11'),
        ('XLV', 'MRK',  4,  5.28, DATE '2026-12-11'),
        ('XLV', 'UNH',  5,  4.72, DATE '2026-12-11'),
        ('XLV', 'AMGN',  6,  3.93, DATE '2026-12-11'),
        ('XLV', 'TMO',  7,  3.82, DATE '2026-12-11'),
        ('XLV', 'GILD',  8,  3.17, DATE '2026-12-11'),
        ('XLV', 'ABT',  9,  2.77, DATE '2026-12-11'),
        ('XLV', 'PFE', 10,  2.44, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xlf/holdings/
        ('XLF', 'BRK.B',  1, 13.63, DATE '2026-12-11'),
        ('XLF', 'JPM',  2, 10.51, DATE '2026-12-11'),
        ('XLF', 'V',  3,  9.55, DATE '2026-12-11'),
        ('XLF', 'MA',  4,  6.98, DATE '2026-12-11'),
        ('XLF', 'BAC',  5,  3.85, DATE '2026-12-11'),
        ('XLF', 'GS',  6,  3.01, DATE '2026-12-11'),
        ('XLF', 'WFC',  7,  2.99, DATE '2026-12-11'),
        ('XLF', 'MS',  8,  2.53, DATE '2026-12-11'),
        ('XLF', 'C',  9,  2.36, DATE '2026-12-11'),
        ('XLF', 'AXP', 10,  2.07, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xlc/holdings/
        ('XLC', 'META',  1, 21.90, DATE '2026-12-11'),
        ('XLC', 'GOOGL',  2,  9.48, DATE '2026-12-11'),
        ('XLC', 'GOOG',  3,  7.56, DATE '2026-12-11'),
        ('XLC', 'APP',  4,  6.83, DATE '2026-12-11'),
        ('XLC', 'DIS',  5,  5.87, DATE '2026-12-11'),
        ('XLC', 'TTWO',  6,  5.10, DATE '2026-12-11'),
        ('XLC', 'CMCSA',  7,  4.98, DATE '2026-12-11'),
        ('XLC', 'VZ',  8,  4.47, DATE '2026-12-11'),
        ('XLC', 'T',  9,  4.16, DATE '2026-12-11'),
        ('XLC', 'TMUS', 10,  4.14, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xly/holdings/
        ('XLY', 'AMZN',  1, 22.34, DATE '2026-12-11'),
        ('XLY', 'TSLA',  2, 16.39, DATE '2026-12-11'),
        ('XLY', 'HD',  3,  5.75, DATE '2026-12-11'),
        ('XLY', 'MCD',  4,  4.89, DATE '2026-12-11'),
        ('XLY', 'TJX',  5,  3.92, DATE '2026-12-11'),
        ('XLY', 'LOW',  6,  3.37, DATE '2026-12-11'),
        ('XLY', 'SBUX',  7,  3.08, DATE '2026-12-11'),
        ('XLY', 'BKNG',  8,  3.07, DATE '2026-12-11'),
        ('XLY', 'MAR',  9,  2.35, DATE '2026-12-11'),
        ('XLY', 'RCL', 10,  2.16, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xlp/holdings/
        ('XLP', 'WMT',  1, 11.28, DATE '2026-12-11'),
        ('XLP', 'COST',  2,  9.48, DATE '2026-12-11'),
        ('XLP', 'PG',  3,  8.20, DATE '2026-12-11'),
        ('XLP', 'KO',  4,  7.44, DATE '2026-12-11'),
        ('XLP', 'PM',  5,  5.70, DATE '2026-12-11'),
        ('XLP', 'MO',  6,  4.57, DATE '2026-12-11'),
        ('XLP', 'CL',  7,  4.52, DATE '2026-12-11'),
        ('XLP', 'TGT',  8,  4.29, DATE '2026-12-11'),
        ('XLP', 'MDLZ',  9,  4.26, DATE '2026-12-11'),
        ('XLP', 'PEP', 10,  4.03, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xli/holdings/
        ('XLI', 'GE',  1,  6.91, DATE '2026-12-11'),
        ('XLI', 'RTX',  2,  5.34, DATE '2026-12-11'),
        ('XLI', 'CAT',  3,  4.69, DATE '2026-12-11'),
        ('XLI', 'GEV',  4,  3.51, DATE '2026-12-11'),
        ('XLI', 'UNP',  5,  3.28, DATE '2026-12-11'),
        ('XLI', 'DE',  6,  3.04, DATE '2026-12-11'),
        ('XLI', 'BA',  7,  2.43, DATE '2026-12-11'),
        ('XLI', 'ETN',  8,  2.39, DATE '2026-12-11'),
        ('XLI', 'LMT',  9,  2.39, DATE '2026-12-11'),
        ('XLI', 'ADP', 10,  2.38, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xlu/holdings/
        ('XLU', 'NEE',  1, 12.83, DATE '2026-12-11'),
        ('XLU', 'SO',  2,  8.17, DATE '2026-12-11'),
        ('XLU', 'DUK',  3,  7.60, DATE '2026-12-11'),
        ('XLU', 'CEG',  4,  5.72, DATE '2026-12-11'),
        ('XLU', 'AEP',  5,  5.07, DATE '2026-12-11'),
        ('XLU', 'D',  6,  4.31, DATE '2026-12-11'),
        ('XLU', 'SRE',  7,  3.85, DATE '2026-12-11'),
        ('XLU', 'XEL',  8,  3.62, DATE '2026-12-11'),
        ('XLU', 'ETR',  9,  3.60, DATE '2026-12-11'),
        ('XLU', 'EXC', 10,  3.46, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xle/holdings/
        ('XLE', 'XOM',  1, 23.50, DATE '2026-12-11'),
        ('XLE', 'CVX',  2, 18.30, DATE '2026-12-11'),
        ('XLE', 'COP',  3,  7.20, DATE '2026-12-11'),
        ('XLE', 'WMB',  4,  4.52, DATE '2026-12-11'),
        ('XLE', 'PSX',  5,  4.49, DATE '2026-12-11'),
        ('XLE', 'MPC',  6,  4.31, DATE '2026-12-11'),
        ('XLE', 'VLO',  7,  4.23, DATE '2026-12-11'),
        ('XLE', 'EOG',  8,  4.08, DATE '2026-12-11'),
        ('XLE', 'SLB',  9,  3.64, DATE '2026-12-11'),
        ('XLE', 'TRGP', 10,  3.47, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xlre/holdings/
        ('XLRE', 'WELL',  1, 12.05, DATE '2026-12-11'),
        ('XLRE', 'PLD',  2,  7.92, DATE '2026-12-11'),
        ('XLRE', 'EQIX',  3,  6.47, DATE '2026-12-11'),
        ('XLRE', 'AMT',  4,  5.86, DATE '2026-12-11'),
        ('XLRE', 'PSA',  5,  5.02, DATE '2026-12-11'),
        ('XLRE', 'SPG',  6,  4.99, DATE '2026-12-11'),
        ('XLRE', 'VMRK',  7,  4.56, DATE '2026-12-11'),
        ('XLRE', 'VTR',  8,  4.44, DATE '2026-12-11'),
        ('XLRE', 'O',  9,  4.38, DATE '2026-12-11'),
        ('XLRE', 'CBRE', 10,  4.28, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/xlb/holdings/
        ('XLB', 'LIN',  1, 13.41, DATE '2026-12-11'),
        ('XLB', 'NEM',  2,  6.57, DATE '2026-12-11'),
        ('XLB', 'VMC',  3,  5.60, DATE '2026-12-11'),
        ('XLB', 'ECL',  4,  5.40, DATE '2026-12-11'),
        ('XLB', 'MLM',  5,  5.37, DATE '2026-12-11'),
        ('XLB', 'SHW',  6,  5.33, DATE '2026-12-11'),
        ('XLB', 'CRH',  7,  4.91, DATE '2026-12-11'),
        ('XLB', 'APD',  8,  4.84, DATE '2026-12-11'),
        ('XLB', 'NUE',  9,  4.73, DATE '2026-12-11'),
        ('XLB', 'PPG', 10,  4.27, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/vug/holdings/
        ('VUG', 'AAPL',  1, 13.69, DATE '2026-10-31'),
        ('VUG', 'NVDA',  2, 12.78, DATE '2026-10-31'),
        ('VUG', 'MSFT',  3, 10.49, DATE '2026-10-31'),
        ('VUG', 'GOOGL',  4,  4.44, DATE '2026-10-31'),
        ('VUG', 'AMZN',  5,  4.35, DATE '2026-10-31'),
        ('VUG', 'AVGO',  6,  4.26, DATE '2026-10-31'),
        ('VUG', 'META',  7,  3.80, DATE '2026-10-31'),
        ('VUG', 'GOOG',  8,  3.53, DATE '2026-10-31'),
        ('VUG', 'LLY',  9,  3.37, DATE '2026-10-31'),
        ('VUG', 'TSLA', 10,  3.16, DATE '2026-10-31'),

        -- https://stockanalysis.com/etf/iwp/holdings/
        ('IWP', 'SPG',  1,  2.49, DATE '2026-12-11'),
        ('IWP', 'COR',  2,  2.27, DATE '2026-12-11'),
        ('IWP', 'TRGP',  3,  2.11, DATE '2026-12-11'),
        ('IWP', 'GWW',  4,  1.82, DATE '2026-12-11'),
        ('IWP', 'LITE',  5,  1.77, DATE '2026-12-11'),
        ('IWP', 'CMG',  6,  1.73, DATE '2026-12-11'),
        ('IWP', 'FAST',  7,  1.68, DATE '2026-12-11'),
        ('IWP', 'ADSK',  8,  1.64, DATE '2026-12-11'),
        ('IWP', 'IDXX',  9,  1.61, DATE '2026-12-11'),
        ('IWP', 'RBLX', 10,  1.55, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/vtv/holdings/
        ('VTV', 'MU',  1,  3.60, DATE '2026-10-31'),
        ('VTV', 'JPM',  2,  3.22, DATE '2026-10-31'),
        ('VTV', 'BRK.B',  3,  3.01, DATE '2026-10-31'),
        ('VTV', 'XOM',  4,  2.79, DATE '2026-10-31'),
        ('VTV', 'JNJ',  5,  2.37, DATE '2026-10-31'),
        ('VTV', 'WMT',  6,  1.95, DATE '2026-10-31'),
        ('VTV', 'ABBV',  7,  1.88, DATE '2026-10-31'),
        ('VTV', 'CVX',  8,  1.59, DATE '2026-10-31'),
        ('VTV', 'PG',  9,  1.35, DATE '2026-10-31'),
        ('VTV', 'CSCO', 10,  1.33, DATE '2026-10-31'),

        -- https://stockanalysis.com/etf/voe/holdings/
        ('VOE', 'MPC',  1,  1.99, DATE '2026-10-31'),
        ('VOE', 'VLO',  2,  1.84, DATE '2026-10-31'),
        ('VOE', 'PSX',  3,  1.80, DATE '2026-10-31'),
        ('VOE', 'SLB',  4,  1.27, DATE '2026-10-31'),
        ('VOE', 'GM',  5,  1.22, DATE '2026-10-31'),
        ('VOE', 'URI',  6,  1.16, DATE '2026-10-31'),
        ('VOE', 'AEP',  7,  1.13, DATE '2026-10-31'),
        ('VOE', 'AJG',  8,  1.13, DATE '2026-10-31'),
        ('VOE', 'APD',  9,  1.12, DATE '2026-10-31'),
        ('VOE', 'TGT', 10,  1.12, DATE '2026-10-31'),

        -- https://stockanalysis.com/etf/vig/holdings/
        ('VIG', 'AAPL',  1,  4.76, DATE '2026-10-31'),
        ('VIG', 'LLY',  2,  4.72, DATE '2026-10-31'),
        ('VIG', 'MSFT',  3,  4.69, DATE '2026-10-31'),
        ('VIG', 'AVGO',  4,  3.76, DATE '2026-10-31'),
        ('VIG', 'JPM',  5,  3.73, DATE '2026-10-31'),
        ('VIG', 'XOM',  6,  3.21, DATE '2026-10-31'),
        ('VIG', 'JNJ',  7,  2.74, DATE '2026-10-31'),
        ('VIG', 'V',  8,  2.74, DATE '2026-10-31'),
        ('VIG', 'WMT',  9,  2.29, DATE '2026-10-31'),
        ('VIG', 'ABBV', 10,  2.17, DATE '2026-10-31'),

        -- https://stockanalysis.com/etf/schd/holdings/
        ('SCHD', 'PG',  1,  4.73, DATE '2026-12-12'),
        ('SCHD', 'HD',  2,  4.38, DATE '2026-12-12'),
        ('SCHD', 'TXN',  3,  4.37, DATE '2026-12-12'),
        ('SCHD', 'KO',  4,  4.30, DATE '2026-12-12'),
        ('SCHD', 'AMGN',  5,  4.30, DATE '2026-12-12'),
        ('SCHD', 'VZ',  6,  3.85, DATE '2026-12-12'),
        ('SCHD', 'PEP',  7,  3.85, DATE '2026-12-12'),
        ('SCHD', 'ABT',  8,  3.80, DATE '2026-12-12'),
        ('SCHD', 'CVX',  9,  3.78, DATE '2026-12-12'),
        ('SCHD', 'COP', 10,  3.77, DATE '2026-12-12'),

        -- https://stockanalysis.com/etf/vnq/holdings/
        -- 1위 Vanguard Real Estate II Index 펀드 제외
        -- 원자료 순위 순서대로 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
        ('VNQ', 'WELL',  1,  8.92, DATE '2026-10-31'),
        ('VNQ', 'PLD',  2,  6.49, DATE '2026-10-31'),
        ('VNQ', 'EQIX',  3,  5.44, DATE '2026-10-31'),
        ('VNQ', 'AMT',  4,  4.76, DATE '2026-10-31'),
        ('VNQ', 'SPG',  5,  3.84, DATE '2026-10-31'),
        ('VNQ', 'DLR',  6,  3.63, DATE '2026-10-31'),
        ('VNQ', 'PSA',  7,  2.96, DATE '2026-10-31'),
        ('VNQ', 'O',  8,  2.86, DATE '2026-10-31'),
        ('VNQ', 'VMRK',  9,  2.41, DATE '2026-10-31'),
        ('VNQ', 'VTR', 10,  2.24, DATE '2026-10-31'),

        -- https://stockanalysis.com/etf/jepq/holdings/
        ('JEPQ', 'AAPL',  1,  7.37, DATE '2026-12-11'),
        ('JEPQ', 'MSFT',  2,  5.07, DATE '2026-12-11'),
        ('JEPQ', 'NVDA',  3,  4.67, DATE '2026-12-11'),
        ('JEPQ', 'AMZN',  4,  4.29, DATE '2026-12-11'),
        ('JEPQ', 'GOOG',  5,  4.17, DATE '2026-12-11'),
        ('JEPQ', 'MU',  6,  3.97, DATE '2026-12-11'),
        ('JEPQ', 'META',  7,  3.20, DATE '2026-12-11'),
        ('JEPQ', 'AMD',  8,  3.08, DATE '2026-12-11'),
        ('JEPQ', 'TSLA',  9,  2.24, DATE '2026-12-11'),
        ('JEPQ', 'AVGO', 10,  2.21, DATE '2026-12-11'),

        -- https://stockanalysis.com/etf/arkk/holdings/
        -- 4위 OpenAI Group PBC Series C는 상장 티커가 없어 제외
        -- 원자료 순위 순서대로 1, 2, 3, 5, 6, 7, 8, 9, 10, 11
        ('ARKK', 'TSLA',  1, 11.49, DATE '2026-12-14'),
        ('ARKK', 'SPCX',  2, 10.11, DATE '2026-12-14'),
        ('ARKK', 'TEM',  3,  4.92, DATE '2026-12-14'),
        ('ARKK', 'ANT',  4,  3.74, DATE '2026-12-14'),
        ('ARKK', 'CRCL',  5,  3.51, DATE '2026-12-14'),
        ('ARKK', 'SHOP',  6,  3.31, DATE '2026-12-14'),
        ('ARKK', 'COIN',  7,  3.30, DATE '2026-12-14'),
        ('ARKK', 'TWST',  8,  3.07, DATE '2026-12-14'),
        ('ARKK', 'PLTR',  9,  2.80, DATE '2026-12-14'),
        ('ARKK', 'XYZ', 10,  2.79, DATE '2026-12-14'),

        -- https://stockanalysis.com/etf/aiq/holdings/
        ('AIQ', 'PLTR',  1,  4.55, DATE '2026-12-10'),
        ('AIQ', 'SPCX',  2,  3.66, DATE '2026-12-10'),
        ('AIQ', 'MSFT',  3,  3.59, DATE '2026-12-10'),
        ('AIQ', 'ANT',  4,  3.47, DATE '2026-12-10'),
        ('AIQ', 'TSLA',  5,  3.38, DATE '2026-12-10'),
        ('AIQ', 'META',  6,  3.33, DATE '2026-12-10'),
        ('AIQ', 'AMZN',  7,  3.32, DATE '2026-12-10'),
        ('AIQ', 'AAPL',  8,  3.30, DATE '2026-12-10'),
        ('AIQ', 'CSCO',  9,  3.20, DATE '2026-12-10'),
        ('AIQ', 'NFLX', 10,  2.70, DATE '2026-12-10'),

        -- https://stockanalysis.com/etf/botz/holdings/
        -- 일본·스위스·중국 등 미지원 거래소의 주식은 제외 (277810 레인보우로보틱스 포함)
        -- 원자료 순위 순서대로 1, 5, 9, 10, 11, 12, 14, 18, 21, 23
        ('BOTZ', 'ISRG',  1,  9.92, DATE '2026-12-10'),
        ('BOTZ', 'NVDA',  2,  5.22, DATE '2026-12-10'),
        ('BOTZ', '277810',  3,  2.44, DATE '2026-12-10'),
        ('BOTZ', 'CGNX',  4,  2.34, DATE '2026-12-10'),
        ('BOTZ', 'TSLA',  5,  2.28, DATE '2026-12-10'),
        ('BOTZ', 'DE',  6,  2.12, DATE '2026-12-10'),
        ('BOTZ', 'GOOGL',  7,  1.88, DATE '2026-12-10'),
        ('BOTZ', 'AUR',  8,  1.72, DATE '2026-12-10'),
        ('BOTZ', 'SYM',  9,  1.24, DATE '2026-12-10'),
        ('BOTZ', 'ROK', 10,  1.11, DATE '2026-12-10'),

        -- https://stockanalysis.com/etf/ura/holdings/
        -- 신탁 및 미지원 현지 주식 제외. 캐나다 보통주는 미국 교차상장 티커 사용 (NXE → NXE, DML → DNN). ADR은 제외.
        -- 원자료 순위 순서대로 1, 3, 5, 6, 10, 14, 15, 16, 17, 19
        ('URA', 'CCJ',  1, 21.98, DATE '2026-12-10'),
        ('URA', 'NXE',  2,  6.56, DATE '2026-12-10'),
        ('URA', 'OKLO',  3,  3.94, DATE '2026-12-10'),
        ('URA', 'UEC',  4,  3.45, DATE '2026-12-10'),
        ('URA', '028260',  5,  2.69, DATE '2026-12-10'),
        ('URA', 'DNN',  6,  2.47, DATE '2026-12-10'),
        ('URA', '047040',  7,  2.43, DATE '2026-12-10'),
        ('URA', '000720',  8,  2.43, DATE '2026-12-10'),
        ('URA', '006360',  9,  2.38, DATE '2026-12-10'),
        ('URA', '034020', 10,  2.14, DATE '2026-12-10')
)
INSERT INTO public.etf_stock AS current_stock (etf_id, stock_symbol, display_order, weight, as_of_date)
SELECT (SELECT e.etf_id FROM public.etf e WHERE e.ticker = s.ticker),
       s.symbol, s.display_order, s.weight, s.as_of_date
FROM stocks s
ON CONFLICT (etf_id, stock_symbol) DO UPDATE
SET display_order = EXCLUDED.display_order,
    weight = EXCLUDED.weight,
    as_of_date = EXCLUDED.as_of_date,
    updated_at = CURRENT_TIMESTAMP
WHERE current_stock.as_of_date <= EXCLUDED.as_of_date
  AND (current_stock.display_order, current_stock.weight, current_stock.as_of_date)
      IS DISTINCT FROM (EXCLUDED.display_order, EXCLUDED.weight, EXCLUDED.as_of_date);
