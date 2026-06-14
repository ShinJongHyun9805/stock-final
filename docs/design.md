# 1. 제품 모델 개요

## 1-1. 제품명

**ETF 바로미터**

## 1-2. 제품 목적

ETF 바로미터는 주요 섹터, 테마, 자산군 ETF의 흐름을 비교하여 다음 질문에 빠르게 답하기 위한 분석 도구다.

> “이번 주 시장에서 어디가 강하고, 어디가 약하며, 돈은 어떤 방향으로 이동하는 것처럼 보이는가?”

핵심은 개별 종목 분석이 아니라 **ETF 단위의 시장 흐름 비교**다.

예를 들어 다음과 같은 판단을 지원한다.

| 질문 | ETF 바로미터에서 제공할 답 |
|---|---|
| 이번 주 가장 강한 섹터는 어디인가? | 카테고리별 주간 수익률, 상대 강도 순위 |
| 기술주가 여전히 강한가? | XLK, SOXX, SKYY, AIQ 등 비교 |
| 방어주로 자금이 이동하는가? | XLP, XLU, XLV의 상대 강도 개선 여부 |
| 성장주에서 가치주로 로테이션이 발생하는가? | VUG, IWP, VTV, VOE 비교 |
| 고점 대비 많이 빠진 ETF는 무엇인가? | 최근 고점 대비 하락률, 52주 고점 대비 하락률 |
| 가격 상승이 거래량을 동반하는가? | 자금 흐름 추정 점수 |

## 1-3. 제품의 핵심 개념

ETF 바로미터는 원천 가격 데이터와 화면 표시용 분석 데이터를 분리한다.

```text
외부 가격 데이터
    ↓
ETF 가격 이력 저장
    ↓
지표 계산
    ↓
바로미터 스냅샷 생성
    ↓
화면/API 제공
```

## 1-4. ETF 분류 예시

| 카테고리 | ETF | 표시명 예시 |
|---|---|---|
| 섹터 ETF | XLK | 정보기술 |
| 섹터 ETF | XLV | 헬스케어 |
| 섹터 ETF | XLF | 금융 |
| 섹터 ETF | XLC | 커뮤니케이션 |
| 섹터 ETF | XLY | 임의소비재 |
| 섹터 ETF | XLP | 필수소비재 |
| 섹터 ETF | XLI | 산업재 |
| 섹터 ETF | XLU | 유틸리티 |
| 섹터 ETF | XLE | 에너지 |
| 섹터 ETF | XLRE | 리츠 |
| 섹터 ETF | XLB | 소재 |
| 가치/성장 | VUG | 대형 성장 |
| 가치/성장 | IWP | 중형 성장 |
| 가치/성장 | VTV | 대형 가치 |
| 가치/성장 | VOE | 중형 가치 |
| 성장 테마 | SOXX | 반도체 |
| 성장 테마 | SKYY | 클라우드 |
| 성장 테마 | AIQ | AI |
| 성장 테마 | CIBR | 사이버보안 |
| 배당 | VIG | 배당 성장 |
| 배당 | SCHD | 고배당 |
| 배당 | VNQ | 리츠 |
| 배당 | JEPQ | 커버드콜 |
| 혁신 테마 | BOTZ | 로봇/AI |
| 혁신 테마 | URA | 우라늄 |
| 혁신 테마 | IBIT | 비트코인 현물 |
| 혁신 테마 | ARKK | 혁신 성장 |

---

# 2. 해결하려는 사용자 문제

## 2-1. 사용자 문제 정의

일반 투자자가 시장 흐름을 파악할 때 흔히 겪는 문제는 다음과 같다.

| 문제 | 설명 |
|---|---|
| 시장 흐름이 산발적이다 | 개별 ETF 차트만 보면 전체 로테이션을 파악하기 어렵다 |
| 섹터 간 비교가 어렵다 | XLK가 오른 것은 알지만 XLF, XLE, XLU 대비 얼마나 강한지 알기 어렵다 |
| 단기 상승과 구조적 강세를 구분하기 어렵다 | 하루 상승인지, 주간/월간 상대 강도 개선인지 구분이 필요하다 |
| 고점 대비 위험 수준을 보기 어렵다 | 수익률만 보면 강해 보이지만 고점 대비 큰 하락 상태일 수 있다 |
| 실제 자금 흐름 데이터 접근이 어렵다 | ETF Fund Flow 데이터는 유료이거나 제공 범위가 제한적이다 |
| 반복 분석이 번거롭다 | 매주 여러 ETF를 직접 비교해야 한다 |

## 2-2. 제품이 제공하는 해결 방식

ETF 바로미터는 다음 방식으로 문제를 해결한다.

| 해결 방식 | 설명 |
|---|---|
| 카테고리별 ETF 관리 | 섹터, 테마, 배당, 성장/가치 등으로 ETF를 구조화 |
| 주간 중심 분석 | 시장 로테이션을 보기 위해 일간보다 주간 흐름을 우선 |
| 수익률 + 하락률 동시 제공 | 상승 강도와 리스크를 동시에 확인 |
| 상대 강도 점수화 | ETF 간 비교 가능한 점수 제공 |
| 순위 변화 추적 | 전주 대비 개선/악화 여부 확인 |
| 자금 흐름 추정 | 가격 변화와 거래량 변화로 흐름을 추정하되 실제 Fund Flow와 구분 |
| 스냅샷 저장 | 특정 기준일의 시장 상태를 보존하고 비교 가능하게 함 |

---

# 3. 핵심 사용자 시나리오

## 3-1. 시나리오 A: 주간 시장 로테이션 확인

### 사용자 목적

이번 주 어떤 섹터와 테마가 강했는지 확인한다.

### 흐름

1. 사용자가 ETF 바로미터 메인 화면 접속
2. 기준일은 최근 거래일로 자동 설정
3. 화면에서 카테고리별 ETF 카드 확인
4. 각 ETF의 주간 수익률, 고점 대비 하락률, 상대 강도 확인
5. 카테고리 내 1위 ETF와 전주 대비 개선 ETF 확인
6. 시장 요약 리포트에서 전체 해석 확인

### 예시 결과

```text
이번 주 강세:
- 반도체 SOXX
- 정보기술 XLK
- AI 테마 AIQ

약세:
- 유틸리티 XLU
- 리츠 VNQ
- 필수소비재 XLP

해석:
성장주 및 기술 테마 쪽으로 상대 강도가 집중되고 있으며, 방어 섹터는 상대적으로 약하다.
```

---

## 3-2. 시나리오 B: 특정 카테고리 내 강한 ETF 찾기

### 사용자 목적

성장 테마 중 현재 가장 강한 ETF를 찾는다.

### 흐름

1. 사용자가 `성장 테마` 카테고리 선택
2. SOXX, SKYY, AIQ, CIBR 비교
3. 주간 수익률, 월간 수익률, 상대 강도 순위 확인
4. 전주 대비 순위 상승 ETF 확인
5. 해당 ETF 상세 화면에서 가격 이력과 지표 추이 확인

### 예시 결과

```text
성장 테마 카테고리 내 현재 1위:
SOXX / 반도체

근거:
- 주간 수익률 1위
- 월간 수익률 1위
- 52주 고점 대비 하락률이 낮음
- 거래량 증가를 동반한 상승
```

---

## 3-3. 시나리오 C: 고점 대비 낙폭이 큰 ETF 확인

### 사용자 목적

고점 대비 많이 하락했지만 반등 가능성이 있는 ETF를 찾는다.

### 흐름

1. 사용자가 전체 ETF 보기 선택
2. 52주 고점 대비 하락률 기준 정렬
3. 낙폭이 큰 ETF 확인
4. 단, 상대 강도 점수와 자금 흐름 추정 점수를 함께 확인
5. 단순 낙폭 과대인지, 실제 회복 조짐이 있는지 판단

### 예시

| ETF | 52주 고점 대비 하락률 | 주간 수익률 | 상대 강도 | 해석 |
|---|---:|---:|---:|---|
| ARKK | -32.5% | +4.2% | 71 | 낙폭은 크지만 반등 중 |
| VNQ | -18.1% | -1.2% | 38 | 아직 약세 |
| URA | -21.4% | +2.8% | 66 | 회복 시도 |

---

## 3-4. 시나리오 D: 관리자 ETF 구성 관리

### 사용자 목적

운영자가 분석 대상 ETF를 추가하거나 비활성화한다.

### 흐름

1. 관리자 화면 접속
2. 카테고리 생성 또는 수정
3. ETF 티커, 표시명, 비교 순서 등록
4. 활성 여부 설정
5. 다음 배치 실행 시 해당 ETF 데이터 수집 대상에 포함

### 예시

```text
카테고리명: 혁신 테마
ETF 티커: IBIT
표시명: 비트코인 현물
비교 순서: 3
활성 여부: Y
```

---

# 4. 주요 기능 목록

## 4-1. 기능 분류

| 기능 영역 | 기능 | MVP 포함 여부 |
|---|---|---|
| ETF 관리 | 카테고리 등록/수정/삭제 | MVP 1차 |
| ETF 관리 | ETF 등록/수정/비활성화 | MVP 1차 |
| 가격 수집 | 외부 API 가격 데이터 수집 | MVP 1차 |
| 가격 수집 | 수동 가격 데이터 업로드 | MVP 2차 |
| 지표 계산 | 주간/월간/YTD 수익률 계산 | MVP 1차 |
| 지표 계산 | 고점 대비 하락률 계산 | MVP 1차 |
| 지표 계산 | 상대 강도 점수 계산 | MVP 1차 |
| 지표 계산 | 순위 및 순위 변화 계산 | MVP 1차 |
| 자금 흐름 | 가격 + 거래량 기반 추정 점수 | MVP 1차 |
| 화면 | 카테고리별 바로미터 화면 | MVP 1차 |
| 화면 | ETF 상세 화면 | MVP 2차 |
| 리포트 | 시장 요약 리포트 | MVP 2차 |
| 배치 | 일간 가격 수집 배치 | MVP 1차 |
| 배치 | 주간 스냅샷 생성 배치 | MVP 1차 |
| 알림 | 강세 전환 알림 | 고도화 |
| 분석 | 실제 ETF Fund Flow 연동 | 고도화 |
| 분석 | AI 기반 시장 해석 | 고도화 |

---

## 4-2. ETF 카테고리 관리

관리자는 ETF를 카테고리별로 등록할 수 있어야 한다.

### 관리 항목

| 항목 | 설명 | 예시 |
|---|---|---|
| 카테고리명 | ETF 그룹명 | 섹터 |
| 카테고리 코드 | 내부 식별 코드 | SECTOR |
| ETF 티커 | 가격 수집 대상 티커 | XLK |
| 표시명 | 화면에 보여줄 이름 | 정보기술 |
| 비교 순서 | 카테고리 내 표시 순서 | 1 |
| 활성 여부 | 분석 대상 포함 여부 | Y |
| 설명 | ETF 설명 | Technology Select Sector SPDR Fund |

### 설계 포인트

ETF 자체와 카테고리는 분리한다.

```text
etf_category
    1 ─── N
        etf
```

하나의 ETF가 여러 카테고리에 들어갈 가능성을 열어두려면 중간 테이블을 둘 수 있다.

```text
etf_category
    N ─── N
        etf
```

다만 MVP에서는 단순화를 위해 **ETF는 하나의 대표 카테고리에 속한다**는 구조로 시작한다.

---

## 4-3. ETF 가격 데이터 수집

### 필요 데이터

| 항목 | 설명 |
|---|---|
| 티커 | ETF 심볼 |
| 기준일 | 거래일 |
| 시가 | Open |
| 고가 | High |
| 저가 | Low |
| 종가 | Close |
| 거래량 | Volume |
| 수정 종가 | Adjusted Close |
| 수집 시각 | 데이터 수집 일시 |

### 수집 방식

외부 API 의존성을 줄이기 위해 수집 계층은 인터페이스로 추상화한다.

```java
public interface EtfPriceProvider {
    List<EtfPriceResponse> fetchDailyPrices(String ticker, LocalDate from, LocalDate to);
}
```

구현체 예시:

```text
YahooFinancePriceProvider
AlphaVantagePriceProvider
PolygonPriceProvider
ManualCsvPriceProvider
```

MVP에서는 하나의 Provider만 사용하더라도 인터페이스를 먼저 둔다.

---

## 4-4. 바로미터 스냅샷 생성

화면은 매번 원천 가격 데이터를 직접 계산해서 보여주지 않는다.

대신 기준일별 계산 결과를 저장한다.

```text
etf_price_history
    ↓ 계산
etf_indicator
    ↓ 집계
etf_barometer_snapshot
    ↓ 조회
화면/API
```

### 이유

| 이유 | 설명 |
|---|---|
| 조회 성능 | 화면 진입 시 매번 수익률, 순위 계산하지 않음 |
| 기준일 재현성 | 특정 날짜의 시장 상태를 그대로 다시 볼 수 있음 |
| 순위 변화 계산 | 전주 스냅샷과 비교 가능 |
| 리포트 생성 | 시장 요약을 기준일 단위로 저장 가능 |

---

# 5. 바로미터 지표 정의

ETF별로 계산할 핵심 지표는 다음과 같다.

## 5-1. 기본 기준

| 항목 | 기준 |
|---|---|
| 가격 기준 | 수정 종가 `adjustedClose` 우선 사용 |
| 거래일 기준 | 주말/휴장일 제외, 최근 거래일 기준 |
| 주간 기준 | 기준일과 직전 주 동일 요일 또는 5거래일 전 비교 |
| 월간 기준 | 약 21거래일 전 비교 |
| 52주 기준 | 약 252거래일 기준 |
| 순위 기준 | 상대 강도 점수 또는 주간 수익률 기준 선택 가능 |

MVP에서는 다음 기준을 권장한다.

```text
수익률 계산: 수정 종가 기준
주간 수익률: 5거래일 전 수정 종가 대비
월간 수익률: 21거래일 전 수정 종가 대비
52주 고점: 최근 252거래일 수정 종가 중 최고값
```

---

## 5-2. 주간 수익률

### 공식

```text
weeklyReturn = ((currentAdjustedClose / adjustedCloseBefore5TradingDays) - 1) * 100
```

### 예시

```text
기준일 수정 종가: 105
5거래일 전 수정 종가: 100

weeklyReturn = ((105 / 100) - 1) * 100
             = 5.0%
```

### 의미

ETF의 최근 1주 성과를 나타낸다.

---

## 5-3. 월간 수익률

### 공식

```text
monthlyReturn = ((currentAdjustedClose / adjustedCloseBefore21TradingDays) - 1) * 100
```

### 예시

```text
기준일 수정 종가: 110
21거래일 전 수정 종가: 100

monthlyReturn = 10.0%
```

### 의미

단기 흐름이 아니라 최근 한 달간의 추세 강도를 확인한다.

---

## 5-4. 연초 대비 수익률

### 공식

```text
ytdReturn = ((currentAdjustedClose / firstTradingDayAdjustedCloseOfYear) - 1) * 100
```

### 예시

```text
기준일 수정 종가: 120
연초 첫 거래일 수정 종가: 100

ytdReturn = 20.0%
```

### 의미

해당 ETF가 연간 기준으로 시장을 주도하는지 판단한다.

---

## 5-5. 최근 고점 대비 하락률

최근 고점의 기준은 서비스 정책으로 정해야 한다.

MVP에서는 **최근 3개월, 약 63거래일 고점**을 기준으로 한다.

### 공식

```text
recentHighDrawdown = ((currentAdjustedClose / maxAdjustedCloseInLast63TradingDays) - 1) * 100
```

### 예시

```text
현재 수정 종가: 90
최근 63거래일 최고 수정 종가: 100

recentHighDrawdown = ((90 / 100) - 1) * 100
                   = -10.0%
```

### 의미

최근 흐름에서 얼마나 눌려 있는지 확인한다.

---

## 5-6. 52주 고점 대비 하락률

### 공식

```text
drawdownFrom52WeekHigh = ((currentAdjustedClose / maxAdjustedCloseInLast252TradingDays) - 1) * 100
```

### 예시

```text
현재 수정 종가: 85
최근 252거래일 최고 수정 종가: 100

drawdownFrom52WeekHigh = -15.0%
```

### 의미

장기 고점 대비 위험 수준을 확인한다.

---

## 5-7. 카테고리 내 순위

### 기본 공식

카테고리 내 ETF를 특정 기준으로 정렬하여 순위를 부여한다.

MVP 기준은 **상대 강도 점수 내림차순**을 권장한다.

```text
categoryRank = rank(relativeStrengthScore desc within same category)
```

### 예시

| 카테고리 | ETF | 상대 강도 | 카테고리 순위 |
|---|---|---:|---:|
| 성장 테마 | SOXX | 91 | 1 |
| 성장 테마 | AIQ | 84 | 2 |
| 성장 테마 | CIBR | 72 | 3 |
| 성장 테마 | SKYY | 69 | 4 |

---

## 5-8. 전체 ETF 내 순위

### 공식

```text
overallRank = rank(relativeStrengthScore desc across all active ETFs)
```

### 의미

카테고리를 넘어 전체 ETF 중 어느 정도 강한지 확인한다.

---

## 5-9. 전주 대비 순위 변화

### 공식

```text
rankChange = previousWeekRank - currentRank
```

주의할 점은 순위 숫자가 작을수록 좋다는 것이다.

| 이전 순위 | 현재 순위 | 계산 | 의미 |
|---:|---:|---:|---|
| 10 | 4 | 10 - 4 = +6 | 6단계 개선 |
| 3 | 8 | 3 - 8 = -5 | 5단계 악화 |
| 5 | 5 | 0 | 변화 없음 |

### 화면 표시

| rankChange | 표시 |
|---:|---|
| 양수 | ▲ 개선 |
| 0 | - 유지 |
| 음수 | ▼ 악화 |

---

## 5-10. 상대 강도 점수

상대 강도 점수는 ETF 간 비교를 위한 0~100점 척도다.

MVP에서는 다음 방식을 권장한다.

### 구성 요소

| 요소 | 설명 | 가중치 |
|---|---|---:|
| 주간 수익률 분위 점수 | 전체 ETF 중 주간 수익률 상대 위치 | 40% |
| 월간 수익률 분위 점수 | 전체 ETF 중 월간 수익률 상대 위치 | 30% |
| YTD 수익률 분위 점수 | 전체 ETF 중 연초 대비 상대 위치 | 20% |
| 52주 고점 회복 점수 | 고점 대비 덜 빠진 정도 | 10% |

### 분위 점수 공식

```text
percentileScore = ((N - rank) / (N - 1)) * 100
```

단, `rank = 1`이면 가장 높은 점수다.

예시:

```text
전체 ETF 수 N = 25
ETF 순위 rank = 1

percentileScore = ((25 - 1) / (25 - 1)) * 100
                = 100
```

```text
전체 ETF 수 N = 25
ETF 순위 rank = 25

percentileScore = ((25 - 25) / (25 - 1)) * 100
                = 0
```

### 52주 고점 회복 점수

고점 대비 하락률은 보통 음수다.

```text
drawdownFrom52WeekHigh = -20%
```

이를 점수화하기 위해 전체 ETF 중 하락률이 작은 순서로 분위 점수를 계산한다.

```text
highRecoveryScore = percentile(drawdownFrom52WeekHigh desc)
```

즉, `-3%`는 `-30%`보다 강한 것으로 본다.

### 최종 공식

```text
relativeStrengthScore =
    weeklyReturnScore * 0.40
  + monthlyReturnScore * 0.30
  + ytdReturnScore * 0.20
  + highRecoveryScore * 0.10
```

### 예시

```text
weeklyReturnScore = 90
monthlyReturnScore = 80
ytdReturnScore = 70
highRecoveryScore = 60

relativeStrengthScore =
    90 * 0.40
  + 80 * 0.30
  + 70 * 0.20
  + 60 * 0.10

= 36 + 24 + 14 + 6
= 80
```

---

## 5-11. 지표 계산 시 예외 처리

| 상황 | 처리 방식 |
|---|---|
| 5거래일 전 데이터 없음 | 주간 수익률 null |
| 21거래일 전 데이터 없음 | 월간 수익률 null |
| 252거래일 데이터 부족 | 보유 데이터 범위 내 최고값 사용, 단 `dataSufficiency` 표시 |
| 거래량이 0 또는 null | 자금 흐름 추정 계산 제외 |
| 신규 ETF | 순위 계산에는 포함하되 부족 지표는 null 처리 |
| 휴장일 | 최근 거래일 기준으로 보정 |
| 수정 종가 없음 | 종가 사용, 단 데이터 품질 플래그 기록 |

---

# 6. 자금 흐름 추정 모델

## 6-1. 중요한 전제

이 지표는 **실제 ETF 자금 유입/유출 데이터가 아니다.**

ETF의 실제 Fund Flow는 ETF 발행/환매, 설정액, 순자산 변동 등을 기반으로 계산해야 한다.

ETF 바로미터의 자금 흐름 추정 점수는 다음 데이터를 이용한 **시장 참여 강도 추정 지표**다.

```text
가격 변화율 + 거래량 변화율
```

따라서 화면과 API에서 반드시 다음처럼 구분해야 한다.

```text
flowEstimateScore: 자금 흐름 추정 점수
actualFundFlow: 실제 ETF 자금 유입/유출 데이터
```

MVP에서는 `actualFundFlow`를 제공하지 않는다.

---

## 6-2. 기본 해석 모델

| 가격 변화 | 거래량 변화 | 해석 | 상태 |
|---|---|---|---|
| 상승 | 증가 | 가격 상승에 거래 참여 증가 | 강한 유입 추정 |
| 상승 | 감소 | 가격은 상승했지만 참여 약화 | 약한 상승 |
| 하락 | 증가 | 하락에 거래 참여 증가 | 강한 이탈 추정 |
| 하락 | 감소 | 하락했지만 매도 압력 약화 | 약한 하락 |
| 보합 | 증가 | 방향성 불명확, 관심 증가 | 관망/회전 증가 |
| 보합 | 감소 | 참여 저조 | 중립 |

---

## 6-3. 가격 변화율

주간 가격 변화율을 사용한다.

```text
priceChangeRate = weeklyReturn
```

또는 내부 계산에서는 소수 형태로 사용한다.

```text
priceChangeRate = (currentAdjustedClose / adjustedCloseBefore5TradingDays) - 1
```

---

## 6-4. 거래량 변화율

최근 5거래일 평균 거래량과 직전 20거래일 평균 거래량을 비교한다.

### 공식

```text
volumeChangeRate =
    (avgVolumeLast5TradingDays / avgVolumePrevious20TradingDays) - 1
```

### 예시

```text
최근 5거래일 평균 거래량: 1,500,000
직전 20거래일 평균 거래량: 1,000,000

volumeChangeRate = (1,500,000 / 1,000,000) - 1
                 = 0.5
                 = 50%
```

---

## 6-5. 자금 흐름 추정 점수

### 방향 점수

```text
priceDirection =
    +1 if priceChangeRate > 0
     0 if priceChangeRate = 0
    -1 if priceChangeRate < 0
```

### 거래량 강도 점수

거래량 변화율을 과도하게 반영하지 않기 위해 상한/하한을 둔다.

```text
volumeStrength = clamp(volumeChangeRate, -1.0, 1.0)
```

거래량 변화율이 `+150%`라도 내부 계산에는 `+100%`까지만 반영한다.

### 기본 점수

```text
flowEstimateRawScore = priceDirection * (1 + volumeStrength)
```

이를 -100 ~ +100 범위로 변환한다.

```text
flowEstimateScore = flowEstimateRawScore * 50
```

### 예시 1: 강한 유입 추정

```text
priceChangeRate = +4%
volumeChangeRate = +60%

priceDirection = +1
volumeStrength = 0.6

flowEstimateRawScore = 1 * (1 + 0.6)
                     = 1.6

flowEstimateScore = 1.6 * 50
                  = 80
```

해석:

```text
가격 상승 + 거래량 증가 → 강한 유입 추정
```

### 예시 2: 강한 이탈 추정

```text
priceChangeRate = -5%
volumeChangeRate = +80%

priceDirection = -1
volumeStrength = 0.8

flowEstimateRawScore = -1 * (1 + 0.8)
                     = -1.8

flowEstimateScore = -90
```

해석:

```text
가격 하락 + 거래량 증가 → 강한 이탈 추정
```

### 예시 3: 약한 상승

```text
priceChangeRate = +3%
volumeChangeRate = -40%

priceDirection = +1
volumeStrength = -0.4

flowEstimateRawScore = 1 * (1 - 0.4)
                     = 0.6

flowEstimateScore = 30
```

해석:

```text
가격 상승 + 거래량 감소 → 약한 상승
```

---

## 6-6. 자금 흐름 추정 등급

| 점수 범위 | 등급 | 설명 |
|---:|---|---|
| 70 이상 | STRONG_INFLOW_ESTIMATED | 강한 유입 추정 |
| 30 이상 70 미만 | WEAK_INFLOW_ESTIMATED | 약한 유입 추정 |
| -30 초과 30 미만 | NEUTRAL | 중립 |
| -70 초과 -30 이하 | WEAK_OUTFLOW_ESTIMATED | 약한 이탈 추정 |
| -70 이하 | STRONG_OUTFLOW_ESTIMATED | 강한 이탈 추정 |

---

# 7. 화면 구성 설계

## 7-1. 메인 화면: ETF 바로미터 대시보드

### 목적

카테고리별 ETF 흐름을 한 화면에서 비교한다.

### 화면 구성

```text
┌─────────────────────────────────────────────┐
│ ETF 바로미터                                │
│ 기준일: 2026-05-15  [기준일 선택] [갱신]    │
├─────────────────────────────────────────────┤
│ 시장 요약                                  │
│ - 이번 주 강세: 반도체, 정보기술, AI        │
│ - 약세: 리츠, 유틸리티, 필수소비재          │
│ - 성장주 우위 / 방어주 약세                 │
├─────────────────────────────────────────────┤
│ 섹터 ETF                                   │
│ [XLK 정보기술 +3.2% DD -2.1% RS 92 ▲]      │
│ [XLV 헬스케어 +0.8% DD -4.3% RS 61 -]      │
│ [XLF 금융 -1.2% DD -6.5% RS 42 ▼]          │
├─────────────────────────────────────────────┤
│ 성장 테마 ETF                              │
│ [SOXX 반도체 +5.1% DD -1.8% RS 96 ▲]       │
│ [SKYY 클라우드 +1.9% DD -7.0% RS 68 ▲]     │
│ [AIQ AI +4.3% DD -2.5% RS 89 ▲]            │
└─────────────────────────────────────────────┘
```

---

## 7-2. ETF 카드 구성

각 ETF는 카드 또는 막대형 컴포넌트로 표현한다.

| 표시 항목 | 설명 |
|---|---|
| 카테고리명 | 섹터, 성장 테마 등 |
| ETF 표시명 | 정보기술, 반도체 등 |
| ETF 티커 | XLK, SOXX 등 |
| 주간 수익률 | `+3.2%` |
| 고점 대비 하락률 | `-2.1%` |
| 상대 강도 | `RS 92` |
| 상승/하락 표시 | 상승은 위쪽 화살표, 하락은 아래쪽 화살표 |
| 카테고리 내 1위 표시 | 배지 또는 강조 테두리 |
| 전주 대비 개선/악화 | `▲ +3`, `▼ -2`, `-` |
| 자금 흐름 추정 | `강한 유입 추정`, `약한 하락` |

---

## 7-3. 카드 시각 규칙

| 조건 | 화면 표시 |
|---|---|
| 주간 수익률 > 0 | 상승 표시 |
| 주간 수익률 < 0 | 하락 표시 |
| 카테고리 순위 1위 | `BEST` 배지 |
| 전주 대비 순위 개선 | `▲ 개선` |
| 전주 대비 순위 악화 | `▼ 악화` |
| 상대 강도 80 이상 | 강세 영역 |
| 상대 강도 50~79 | 중립 이상 |
| 상대 강도 30~49 | 약세 주의 |
| 상대 강도 30 미만 | 약세 영역 |
| 자금 흐름 추정 점수 70 이상 | 강한 유입 추정 |
| 자금 흐름 추정 점수 -70 이하 | 강한 이탈 추정 |

---

## 7-4. 카테고리별 화면

### 목적

특정 ETF 그룹 안에서 어떤 ETF가 강한지 확인한다.

### 표시 예시

| 순위 | ETF | 표시명 | 주간 | 월간 | YTD | 고점 대비 | RS | 순위 변화 | 흐름 추정 |
|---:|---|---|---:|---:|---:|---:|---:|---:|---|
| 1 | SOXX | 반도체 | +5.1% | +11.2% | +24.5% | -1.8% | 96 | ▲ 2 | 강한 유입 |
| 2 | AIQ | AI | +4.3% | +9.8% | +21.0% | -2.5% | 89 | ▲ 1 | 강한 유입 |
| 3 | CIBR | 사이버보안 | +1.4% | +4.2% | +12.3% | -5.1% | 71 | - | 약한 상승 |
| 4 | SKYY | 클라우드 | -0.8% | +2.1% | +8.4% | -8.0% | 55 | ▼ 2 | 약한 하락 |

---

## 7-5. ETF 상세 화면

MVP 2차 이후 권장한다.

### 구성

| 영역 | 내용 |
|---|---|
| 기본 정보 | 티커, 표시명, 카테고리 |
| 가격 차트 | 일봉 또는 주봉 |
| 지표 추이 | 주간 수익률, 상대 강도, 순위 |
| 고점 대비 하락률 | 3개월 고점, 52주 고점 기준 |
| 거래량 변화 | 최근 5일 평균, 20일 평균 |
| 자금 흐름 추정 | 점수와 등급 |
| 과거 스냅샷 | 기준일별 변화 |

---

## 7-6. 관리자 화면

### 카테고리 관리

| 항목 | 기능 |
|---|---|
| 카테고리 목록 | 등록된 ETF 카테고리 조회 |
| 카테고리 등록 | 이름, 코드, 설명, 표시 순서 등록 |
| 카테고리 수정 | 이름, 설명, 순서 수정 |
| 활성 여부 | 화면 노출 여부 제어 |

### ETF 관리

| 항목 | 기능 |
|---|---|
| ETF 목록 | 카테고리별 ETF 조회 |
| ETF 등록 | 티커, 표시명, 카테고리, 순서 등록 |
| ETF 수정 | 표시명, 순서, 설명 수정 |
| ETF 비활성화 | 분석 대상 제외 |
| 수집 상태 확인 | 최근 수집일, 데이터 누락 여부 확인 |

---

# 8. 백엔드 API 설계

이번 문서에서는 API 상세 명세는 요약 수준으로 정리한다.

## 8-1. API 설계 원칙

| 원칙 | 설명 |
|---|---|
| 조회 API와 관리자 API 분리 | 사용자 화면용 API와 관리 기능 API를 분리 |
| 기준일 기반 조회 | 대부분의 분석 API는 `baseDate`를 받도록 설계 |
| 원천 데이터와 화면 데이터 분리 | 가격 API와 바로미터 API를 분리 |
| 계산 결과는 Snapshot 조회 | 화면에서는 실시간 계산보다 저장된 스냅샷 조회 |
| 관리자 API는 인증 필요 | MVP에서도 최소한 관리자 권한 구분 필요 |

---

## 8-2. API 요약

| 기능 | Method | URI | 목적 |
|---|---|---|---|
| ETF 카테고리 목록 조회 | GET | `/api/v1/etf-categories` | 활성 카테고리 목록 조회 |
| ETF 카테고리 등록 | POST | `/api/v1/admin/etf-categories` | 관리자 카테고리 등록 |
| ETF 카테고리 수정 | PUT | `/api/v1/admin/etf-categories/{categoryId}` | 관리자 카테고리 수정 |
| ETF 카테고리 삭제 | DELETE | `/api/v1/admin/etf-categories/{categoryId}` | 카테고리 비활성화 또는 삭제 |
| ETF 목록 조회 | GET | `/api/v1/etfs` | 전체 또는 카테고리별 ETF 조회 |
| ETF 등록 | POST | `/api/v1/admin/etfs` | 분석 대상 ETF 등록 |
| ETF 수정 | PUT | `/api/v1/admin/etfs/{etfId}` | ETF 표시명, 순서, 활성 여부 수정 |
| ETF 삭제 | DELETE | `/api/v1/admin/etfs/{etfId}` | ETF 비활성화 |
| ETF 가격 데이터 조회 | GET | `/api/v1/etfs/{ticker}/prices` | 특정 ETF 가격 이력 조회 |
| ETF 바로미터 조회 | GET | `/api/v1/barometer` | 최신 기준일 바로미터 조회 |
| 특정 기준일 바로미터 조회 | GET | `/api/v1/barometer?baseDate=2026-05-15` | 과거 기준일 스냅샷 조회 |
| 카테고리별 랭킹 조회 | GET | `/api/v1/barometer/categories/{categoryCode}/rankings` | 카테고리 내 ETF 순위 조회 |
| 시장 요약 리포트 조회 | GET | `/api/v1/market-summary` | 최신 시장 요약 조회 |
| 특정 기준일 시장 요약 조회 | GET | `/api/v1/market-summary?baseDate=2026-05-15` | 특정 기준일 리포트 조회 |
| 배치 실행 이력 조회 | GET | `/api/v1/admin/batches/executions` | 관리자 배치 이력 조회 |
| 수동 배치 실행 | POST | `/api/v1/admin/batches/{batchName}/execute` | 관리자 수동 재처리 |

---

## 8-3. 대표 응답 구조 예시

### ETF 바로미터 조회 응답

```json
{
  "baseDate": "2026-05-15",
  "categories": [
    {
      "categoryCode": "SECTOR",
      "categoryName": "섹터",
      "items": [
        {
          "ticker": "XLK",
          "displayName": "정보기술",
          "weeklyReturn": 3.2,
          "monthlyReturn": 8.5,
          "ytdReturn": 18.1,
          "recentHighDrawdown": -2.1,
          "drawdownFrom52WeekHigh": -3.4,
          "categoryRank": 1,
          "overallRank": 2,
          "rankChange": 3,
          "relativeStrengthScore": 92,
          "flowEstimateScore": 78,
          "flowEstimateType": "STRONG_INFLOW_ESTIMATED",
          "categoryBest": true
        }
      ]
    }
  ]
}
```

---

## 8-4. API 계층 구조

```text
Controller
    ↓
Application Service
    ↓
Domain Service / Calculator / Policy
    ↓
Repository
    ↓
Database
```

예시:

```text
BarometerController
    → BarometerQueryService
        → BarometerSnapshotRepository

AdminEtfController
    → EtfCommandService
        → EtfRepository
        → EtfCategoryRepository

BatchController
    → BatchExecutionService
```

---

# 9. DB 테이블 설계

이번 문서에서는 테이블 상세 DDL이 아니라 구조 요약만 정의한다.

## 9-1. 테이블 요약

| 테이블 | 목적 | 주요 컬럼 |
|---|---|---|
| `etf_category` | ETF 카테고리 관리 | `id`, `category_code`, `name`, `display_order`, `active` |
| `etf` | ETF 마스터 관리 | `id`, `category_id`, `ticker`, `display_name`, `display_order`, `active` |
| `etf_price_history` | ETF 일별 가격 이력 | `id`, `ticker`, `base_date`, `open`, `high`, `low`, `close`, `volume`, `adjusted_close` |
| `etf_indicator` | ETF별 계산 지표 저장 | `id`, `etf_id`, `base_date`, `weekly_return`, `monthly_return`, `relative_strength_score` |
| `etf_barometer_snapshot` | 화면 조회용 바로미터 스냅샷 | `id`, `base_date`, `category_code`, `ticker`, `rank`, `score`, `payload` |
| `etf_market_summary` | 기준일별 시장 요약 리포트 | `id`, `base_date`, `summary_text`, `strong_etfs`, `weak_etfs` |
| `batch_execution_history` | 배치 실행 이력 | `id`, `batch_name`, `status`, `started_at`, `ended_at`, `error_message` |

---

## 9-2. 핵심 관계

```text
etf_category 1 ─── N etf
etf 1 ─── N etf_indicator
etf 1 ─── N etf_price_history
etf_indicator N ─── 1 etf
etf_barometer_snapshot N ─── 1 etf
```

단, `etf_price_history`는 성능과 외부 데이터 정합성을 위해 `ticker` 기준으로도 조회 가능하게 설계한다.

---

## 9-3. 주요 인덱스 요약

| 테이블 | 인덱스 | 목적 |
|---|---|---|
| `etf` | `uk_etf_ticker` | 티커 중복 방지 |
| `etf` | `idx_etf_category_active` | 카테고리별 활성 ETF 조회 |
| `etf_price_history` | `uk_price_ticker_base_date` | 동일 티커/기준일 중복 방지 |
| `etf_price_history` | `idx_price_ticker_date` | 가격 이력 조회 |
| `etf_indicator` | `uk_indicator_etf_base_date` | 기준일별 지표 중복 방지 |
| `etf_indicator` | `idx_indicator_base_date_rank` | 기준일 랭킹 조회 |
| `etf_barometer_snapshot` | `idx_snapshot_base_date_category` | 바로미터 화면 조회 |
| `batch_execution_history` | `idx_batch_name_started_at` | 배치 실행 이력 조회 |

---

## 9-4. 저장 구조 설계 방향

| 데이터 | 저장 방식 |
|---|---|
| 원천 가격 데이터 | 정규화 테이블에 저장 |
| 계산 지표 | `etf_indicator`에 기준일별 저장 |
| 화면용 데이터 | `etf_barometer_snapshot`에 저장 |
| 시장 요약 | `etf_market_summary`에 저장 |
| 배치 이력 | `batch_execution_history`에 저장 |

핵심 원칙은 다음과 같다.

```text
원천 데이터 ≠ 계산 데이터 ≠ 화면 데이터
```

이렇게 분리하면 가격 데이터 오류 수정 후 지표 재계산이 가능하고, 화면 응답 속도도 안정적으로 유지할 수 있다.

---

# 10. 배치 처리 설계

## 10-1. 배치 목적

ETF 가격 데이터를 수집하고, 기준일별 바로미터 지표를 계산하여 저장한다.

---

## 10-2. 배치 종류

| 배치명 | 주기 | 목적 |
|---|---|---|
| `ETF_PRICE_DAILY_COLLECT_BATCH` | 매 거래일 장 마감 후 | ETF 가격 데이터 수집 |
| `ETF_INDICATOR_CALC_BATCH` | 가격 수집 후 | 수익률, 하락률, 상대 강도 계산 |
| `ETF_BAROMETER_SNAPSHOT_BATCH` | 지표 계산 후 | 화면 조회용 스냅샷 생성 |
| `ETF_MARKET_SUMMARY_BATCH` | 스냅샷 생성 후 | 시장 요약 리포트 생성 |
| `ETF_WEEKLY_RANK_CHANGE_BATCH` | 주 1회 또는 매일 | 전주 대비 순위 변화 계산 |

---

## 10-3. 일간 배치 처리 단계

```text
1. 활성 ETF 목록 조회
2. 기준일 결정
3. 외부 API에서 가격 데이터 수집
4. etf_price_history upsert
5. 지표 계산 대상 ETF 선별
6. 수익률/하락률 계산
7. 상대 강도 및 순위 계산
8. etf_indicator 저장
9. etf_barometer_snapshot 생성
10. etf_market_summary 생성
11. batch_execution_history 기록
```

---

## 10-4. 배치 실행 주기

미국 ETF 기준으로 설계할 경우 다음을 권장한다.

| 배치 | 실행 시점 |
|---|---|
| 가격 수집 | 미국 장 마감 후 1~2시간 뒤 |
| 지표 계산 | 가격 수집 성공 직후 |
| 스냅샷 생성 | 지표 계산 성공 직후 |
| 시장 요약 생성 | 스냅샷 생성 성공 직후 |
| 재처리 배치 | 관리자 수동 실행 |

한국 시간 기준으로 운영한다면 미국 장 마감 이후 데이터 제공 시간을 고려해야 한다.

---

## 10-5. 중복 수집 방지 전략

가격 데이터는 다음 유니크 키로 중복을 방지한다.

```text
ticker + base_date
```

저장 방식은 `insert only`가 아니라 `upsert`를 권장한다.

```text
이미 있으면:
- 동일 데이터면 skip
- 값이 다르면 update
- 변경 이력은 필요 시 별도 로그 기록
```

---

## 10-6. 실패 시 재처리 전략

| 실패 상황 | 처리 방식 |
|---|---|
| 특정 ETF 수집 실패 | 해당 티커만 실패 상태 기록 후 나머지 계속 처리 |
| 외부 API 전체 장애 | 배치 실패 처리, 재시도 예약 |
| 일부 가격 데이터 누락 | 지표 계산에서 해당 ETF 제외 또는 null 처리 |
| 지표 계산 실패 | 가격 데이터는 유지, 계산 배치만 재실행 가능 |
| 스냅샷 생성 실패 | 지표 데이터 기반으로 스냅샷 배치 재실행 |
| DB 저장 실패 | 트랜잭션 단위 롤백 |

---

## 10-7. 외부 API 장애 대응

외부 API 장애를 고려해 다음 구조를 둔다.

```java
public interface EtfPriceProvider {
    List<EtfPriceResponse> fetchDailyPrices(String ticker, LocalDate from, LocalDate to);
}

public class CompositeEtfPriceProvider implements EtfPriceProvider {
    private final List<EtfPriceProvider> providers;
}
```

### 처리 방식

| 상황 | 대응 |
|---|---|
| 1차 Provider 실패 | 2차 Provider 사용 |
| Rate Limit 발생 | 지수 백오프 후 재시도 |
| 응답 데이터 이상 | 데이터 품질 검증 후 저장 제외 |
| 장기간 장애 | 수동 CSV 업로드 기능으로 보완 |
| 가격 누락 | `data_quality_status`에 기록 |

---

## 10-8. `batch_execution_history` 기록 방식

배치 시작 시 기록을 생성하고, 종료 시 결과를 업데이트한다.

### 상태

| 상태 | 설명 |
|---|---|
| `STARTED` | 배치 시작 |
| `SUCCESS` | 정상 완료 |
| `PARTIAL_SUCCESS` | 일부 ETF 실패 |
| `FAILED` | 전체 실패 |
| `RETRYING` | 재시도 중 |

### 기록 예시

```json
{
  "batchName": "ETF_PRICE_DAILY_COLLECT_BATCH",
  "baseDate": "2026-05-15",
  "status": "PARTIAL_SUCCESS",
  "totalCount": 25,
  "successCount": 24,
  "failedCount": 1,
  "startedAt": "2026-05-16T06:00:00",
  "endedAt": "2026-05-16T06:03:15",
  "errorMessage": "Failed ticker: IBIT"
}
```

---

# 11. 도메인 모델 설계

Java 21, Spring Boot 3.x, JPA 기준으로 설계한다.

## 11-1. `EtfCategory`

### 책임

ETF 그룹을 표현한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `categoryCode` | 카테고리 코드 |
| `name` | 카테고리명 |
| `description` | 설명 |
| `displayOrder` | 표시 순서 |
| `active` | 활성 여부 |
| `createdAt` | 생성 시각 |
| `updatedAt` | 수정 시각 |

### 연관관계

```java
@OneToMany(mappedBy = "category")
private List<Etf> etfs;
```

### 도메인 메서드

```java
activate()
deactivate()
changeName(String name)
changeDisplayOrder(int displayOrder)
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| 카테고리 코드는 중복 불가 | `SECTOR`, `GROWTH_THEME` 등 |
| 표시 순서는 1 이상 | 음수 불가 |
| 비활성 카테고리 | 화면 조회 대상에서 제외 |

---

## 11-2. `Etf`

### 책임

분석 대상 ETF 마스터를 표현한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `category` | 소속 카테고리 |
| `ticker` | ETF 티커 |
| `displayName` | 화면 표시명 |
| `description` | 설명 |
| `displayOrder` | 표시 순서 |
| `active` | 활성 여부 |
| `createdAt` | 생성 시각 |
| `updatedAt` | 수정 시각 |

### 연관관계

```java
@ManyToOne
@JoinColumn(name = "category_id")
private EtfCategory category;
```

### 도메인 메서드

```java
changeDisplayName(String displayName)
changeCategory(EtfCategory category)
changeDisplayOrder(int displayOrder)
activate()
deactivate()
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| 티커는 대문자로 저장 | `xlk` 입력 시 `XLK`로 변환 |
| 티커 중복 불가 | 동일 티커 1개만 관리 |
| 비활성 ETF | 가격 수집과 지표 계산에서 제외 |
| 카테고리 필수 | MVP에서는 ETF는 반드시 하나의 카테고리에 속함 |

---

## 11-3. `EtfPriceHistory`

### 책임

ETF의 일별 원천 가격 데이터를 저장한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `ticker` | ETF 티커 |
| `baseDate` | 기준일 |
| `openPrice` | 시가 |
| `highPrice` | 고가 |
| `lowPrice` | 저가 |
| `closePrice` | 종가 |
| `adjustedClosePrice` | 수정 종가 |
| `volume` | 거래량 |
| `collectedAt` | 수집 시각 |
| `dataSource` | 데이터 출처 |
| `dataQualityStatus` | 데이터 품질 상태 |

### 도메인 메서드

```java
isSameTradingDate(LocalDate date)
hasValidPrice()
updateFrom(EtfPriceHistory newPrice)
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| `ticker + baseDate` 중복 불가 | 유니크 제약 |
| 가격은 0보다 커야 함 | 음수 불가 |
| 거래량은 0 이상 | 음수 불가 |
| 수정 종가가 없으면 종가 사용 가능 | 단, 품질 상태 기록 |

---

## 11-4. `EtfIndicator`

### 책임

기준일별 ETF 계산 지표를 저장한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `etf` | ETF |
| `baseDate` | 기준일 |
| `weeklyReturn` | 주간 수익률 |
| `monthlyReturn` | 월간 수익률 |
| `ytdReturn` | 연초 대비 수익률 |
| `recentHighDrawdown` | 최근 고점 대비 하락률 |
| `drawdownFrom52WeekHigh` | 52주 고점 대비 하락률 |
| `categoryRank` | 카테고리 내 순위 |
| `overallRank` | 전체 순위 |
| `rankChange` | 전주 대비 순위 변화 |
| `relativeStrengthScore` | 상대 강도 점수 |
| `flowEstimateScore` | 자금 흐름 추정 점수 |
| `flowEstimateType` | 자금 흐름 추정 등급 |

### 도메인 메서드

```java
updateRanks(int categoryRank, int overallRank)
updateRankChange(int previousRank)
isCategoryLeader()
isStrong()
isWeak()
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| `etf + baseDate` 중복 불가 | 기준일별 1개 |
| 지표 부족 시 null 허용 | 신규 ETF 대응 |
| 순위는 1 이상 | 계산 완료 후 저장 |
| 상대 강도는 0~100 | 범위 제한 |
| 추정 점수는 -100~100 | 범위 제한 |

---

## 11-5. `BarometerSnapshot`

### 책임

화면 조회용 ETF 바로미터 데이터를 저장한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `baseDate` | 기준일 |
| `categoryCode` | 카테고리 코드 |
| `categoryName` | 카테고리명 |
| `ticker` | ETF 티커 |
| `displayName` | ETF 표시명 |
| `weeklyReturn` | 주간 수익률 |
| `recentHighDrawdown` | 최근 고점 대비 하락률 |
| `relativeStrengthScore` | 상대 강도 |
| `categoryRank` | 카테고리 순위 |
| `overallRank` | 전체 순위 |
| `rankChange` | 순위 변화 |
| `flowEstimateType` | 흐름 추정 등급 |
| `payload` | 화면 확장 데이터 JSON |

### 도메인 메서드

```java
markAsCategoryBest()
isImproved()
isWorsened()
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| 화면 조회에 필요한 값은 스냅샷에 복사 | 조회 성능 우선 |
| 원천 가격 데이터와 분리 | 스냅샷은 재계산 가능 데이터 |
| 기준일별 재생성 가능 | 동일 기준일 재처리 허용 |

---

## 11-6. `MarketSummary`

### 책임

기준일별 시장 요약 리포트를 저장한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `baseDate` | 기준일 |
| `summaryText` | 요약 문장 |
| `strongCategoryCodes` | 강세 카테고리 |
| `weakCategoryCodes` | 약세 카테고리 |
| `strongTickers` | 강세 ETF |
| `weakTickers` | 약세 ETF |
| `rotationComment` | 로테이션 해석 |
| `createdAt` | 생성 시각 |

### 도메인 메서드

```java
updateSummary(String summaryText)
containsStrongTicker(String ticker)
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| 기준일별 1개 요약 | `baseDate` 유니크 |
| 초기 MVP는 규칙 기반 생성 | AI 요약은 후순위 |
| 해석 문구는 계산 데이터 기반 | 임의 해석 금지 |

---

## 11-7. `BatchExecutionHistory`

### 책임

배치 실행 상태와 결과를 기록한다.

### 주요 필드

| 필드 | 설명 |
|---|---|
| `id` | PK |
| `batchName` | 배치명 |
| `baseDate` | 기준일 |
| `status` | 실행 상태 |
| `totalCount` | 전체 처리 건수 |
| `successCount` | 성공 건수 |
| `failedCount` | 실패 건수 |
| `startedAt` | 시작 시각 |
| `endedAt` | 종료 시각 |
| `errorMessage` | 오류 메시지 |

### 도메인 메서드

```java
start()
markSuccess()
markPartialSuccess()
markFailed(String errorMessage)
increaseSuccessCount()
increaseFailedCount()
```

### 생성/수정 규칙

| 규칙 | 설명 |
|---|---|
| 배치 시작 시 생성 | 상태 `STARTED` |
| 종료 시 상태 업데이트 | `SUCCESS`, `FAILED`, `PARTIAL_SUCCESS` |
| 오류 메시지는 길이 제한 | 상세 오류는 로그 시스템에 저장 |
| 재처리 배치도 별도 이력 생성 | 기존 이력 수정 금지 |

---

# 12. 아키텍처 구조

## 12-1. 기본 방향

초기에는 모놀리식으로 시작한다.

```text
Spring Boot Monolith
    ├── Web/API
    ├── Application Service
    ├── Domain
    ├── Calculator / Policy
    ├── Batch
    ├── External Provider
    └── Persistence
```

다만 추후 다음 기능을 분리할 수 있게 경계를 명확히 둔다.

| 기능 | 추후 분리 가능성 |
|---|---|
| 가격 수집 | 별도 Collector 서비스 |
| 지표 계산 | 별도 Analytics 서비스 |
| 알림 | 별도 Notification 서비스 |
| 리포트 생성 | 별도 Report 서비스 |
| 사용자 포트폴리오 | 별도 User 서비스 |

---

## 12-2. 패키지 구조 예시

```text
com.example.etfbarometer
 ├── common
 │   ├── config
 │   ├── exception
 │   └── time
 │
 ├── etf
 │   ├── domain
 │   │   ├── Etf.java
 │   │   └── EtfCategory.java
 │   ├── repository
 │   ├── application
 │   └── api
 │
 ├── price
 │   ├── domain
 │   │   └── EtfPriceHistory.java
 │   ├── provider
 │   │   ├── EtfPriceProvider.java
 │   │   ├── YahooFinancePriceProvider.java
 │   │   └── CompositeEtfPriceProvider.java
 │   ├── repository
 │   └── application
 │
 ├── indicator
 │   ├── domain
 │   │   └── EtfIndicator.java
 │   ├── calculator
 │   │   ├── ReturnCalculator.java
 │   │   ├── DrawdownCalculator.java
 │   │   ├── RelativeStrengthCalculator.java
 │   │   └── FlowEstimateCalculator.java
 │   ├── policy
 │   │   └── IndicatorCalculationPolicy.java
 │   ├── repository
 │   └── application
 │
 ├── barometer
 │   ├── domain
 │   │   ├── BarometerSnapshot.java
 │   │   └── MarketSummary.java
 │   ├── application
 │   └── api
 │
 └── batch
     ├── job
     ├── step
     ├── scheduler
     ├── domain
     │   └── BatchExecutionHistory.java
     └── repository
```

---

## 12-3. 계산 로직 분리

Service에 계산 로직을 몰아넣지 않는다.

나쁜 예:

```java
EtfIndicatorService.calculateEverything()
```

권장 구조:

```text
EtfIndicatorCalculationService
    ├── ReturnCalculator
    ├── DrawdownCalculator
    ├── RelativeStrengthCalculator
    ├── FlowEstimateCalculator
    └── RankingCalculator
```

### 역할 분리

| 객체 | 책임 |
|---|---|
| `EtfIndicatorCalculationService` | 계산 프로세스 조율 |
| `ReturnCalculator` | 주간, 월간, YTD 수익률 계산 |
| `DrawdownCalculator` | 최근 고점, 52주 고점 대비 하락률 계산 |
| `RelativeStrengthCalculator` | 상대 강도 점수 계산 |
| `FlowEstimateCalculator` | 자금 흐름 추정 점수 계산 |
| `RankingCalculator` | 카테고리/전체 순위 계산 |
| `IndicatorCalculationPolicy` | 기간, 가중치, 기준값 정책 관리 |

---

## 12-4. 외부 데이터 수집 추상화

외부 API 교체 가능성을 위해 인터페이스를 둔다.

```java
public interface EtfPriceProvider {
    List<EtfPriceResponse> fetchPrices(
        String ticker,
        LocalDate from,
        LocalDate to
    );
}
```

### 구현체

| 구현체 | 설명 |
|---|---|
| `YahooFinancePriceProvider` | Yahoo Finance 기반 |
| `AlphaVantagePriceProvider` | Alpha Vantage 기반 |
| `PolygonPriceProvider` | Polygon 기반 |
| `ManualCsvPriceProvider` | CSV 업로드 기반 |
| `CompositeEtfPriceProvider` | 여러 Provider fallback 처리 |

---

## 12-5. 트랜잭션 경계

| 작업 | 트랜잭션 전략 |
|---|---|
| ETF 등록/수정 | 단일 트랜잭션 |
| 가격 수집 | ETF 단위 트랜잭션 권장 |
| 지표 계산 | 기준일 단위 트랜잭션 또는 ETF 단위 분리 |
| 스냅샷 생성 | 기준일 단위 재생성 가능하게 설계 |
| 시장 요약 생성 | 스냅샷 생성 완료 후 별도 트랜잭션 |

가격 수집 배치는 하나의 대형 트랜잭션으로 묶지 않는 것이 좋다.

```text
나쁜 방식:
25개 ETF 가격 수집 전체를 하나의 트랜잭션으로 처리

권장 방식:
ETF별 가격 수집 및 저장을 개별 트랜잭션으로 처리
```

---

# 13. MVP 개발 범위

## 13-1. MVP 1차

실제 사용 가능한 최소 제품 범위다.

| 영역 | 기능 |
|---|---|
| ETF 관리 | 카테고리 CRUD |
| ETF 관리 | ETF CRUD |
| 가격 수집 | 활성 ETF 일별 가격 수집 |
| 가격 저장 | `etf_price_history` 저장 |
| 지표 계산 | 주간 수익률 |
| 지표 계산 | 월간 수익률 |
| 지표 계산 | YTD 수익률 |
| 지표 계산 | 최근 고점 대비 하락률 |
| 지표 계산 | 52주 고점 대비 하락률 |
| 지표 계산 | 상대 강도 점수 |
| 지표 계산 | 카테고리/전체 순위 |
| 지표 계산 | 전주 대비 순위 변화 |
| 자금 흐름 | 가격 + 거래량 기반 추정 점수 |
| 화면 | 카테고리별 바로미터 대시보드 |
| 화면 | 기준일 선택 |
| 배치 | 일간 가격 수집 배치 |
| 배치 | 지표 계산 배치 |
| 배치 | 스냅샷 생성 배치 |
| 관리자 | 배치 실행 이력 조회 |

### MVP 1차 목표

```text
관리자가 ETF를 등록하면,
배치가 가격 데이터를 수집하고,
지표를 계산하여,
사용자가 카테고리별 ETF 흐름을 한 화면에서 볼 수 있다.
```

---

## 13-2. MVP 2차

MVP 1차 이후 사용성을 강화하는 범위다.

| 영역 | 기능 |
|---|---|
| ETF 상세 | ETF별 가격 차트 |
| ETF 상세 | 지표 추이 차트 |
| 리포트 | 규칙 기반 시장 요약 리포트 |
| 데이터 | 수동 CSV 업로드 |
| 관리자 | 데이터 누락 확인 화면 |
| 배치 | 수동 재처리 기능 |
| 화면 | 전체 ETF 랭킹 화면 |
| 화면 | 강세/약세 필터 |
| 화면 | 자금 흐름 추정 필터 |
| 비교 | ETF 2~4개 비교 화면 |

---

## 13-3. 고도화 기능

| 영역 | 기능 |
|---|---|
| 데이터 | 실제 ETF Fund Flow 데이터 연동 |
| 데이터 | ETF AUM, NAV, Premium/Discount 연동 |
| 분석 | 섹터 로테이션 모델 |
| 분석 | 위험 선호/회피 지표 |
| 분석 | 주식/채권/원자재/비트코인 자산군 비교 |
| 알림 | 상대 강도 급등 알림 |
| 알림 | 카테고리 1위 변경 알림 |
| 알림 | 강한 이탈 추정 발생 알림 |
| 리포트 | AI 기반 주간 시장 해석 |
| 사용자 | 관심 ETF Watchlist |
| 사용자 | 사용자 포트폴리오와 ETF 흐름 비교 |
| 백테스트 | 특정 지표 기반 ETF 로테이션 전략 검증 |

---

## 13-4. 나중에 제외해도 되는 기능

초기 제품 검증에는 필요성이 낮은 기능이다.

| 기능 | 제외 이유 |
|---|---|
| 실시간 가격 스트리밍 | 주간 흐름 분석 목적에는 과도함 |
| 초단타 신호 | 제품 목적과 맞지 않음 |
| 복잡한 차트 드로잉 도구 | TradingView류 기능은 후순위 |
| 사용자별 매매 기록 | ETF 바로미터 핵심 기능 아님 |
| 자동 매매 연동 | 규제 및 리스크 큼 |
| 고급 AI 리포트 | 초기에는 규칙 기반 요약으로 충분 |
| 다국가 ETF 전체 지원 | MVP에서는 미국 ETF 중심으로 제한 |
| 모바일 앱 | 웹 대시보드 먼저 검증 |

---

# 14. 향후 확장 기능

## 14-1. 실제 ETF 자금 흐름 데이터 연동

MVP의 자금 흐름 지표는 추정치다.

향후에는 실제 ETF Fund Flow 데이터를 연동할 수 있다.

### 확장 데이터

| 데이터 | 설명 |
|---|---|
| Net Fund Flow | 실제 순유입/순유출 |
| AUM | ETF 순자산 |
| Shares Outstanding | 발행 주식 수 |
| NAV | 순자산가치 |
| Premium/Discount | 시장가와 NAV 차이 |

### 확장 후 구분

```text
flowEstimateScore: 가격/거래량 기반 추정
actualFundFlowAmount: 실제 순유입/순유출 금액
actualFundFlowRate: AUM 대비 순유입/순유출 비율
```

---

## 14-2. 자산군 확장

초기에는 ETF 중심이지만 다음 자산군으로 확장 가능하다.

| 자산군 | 예시 |
|---|---|
| 주식 섹터 | XLK, XLV, XLF |
| 성장 테마 | SOXX, SKYY, AIQ |
| 채권 | TLT, IEF, SHY, HYG, LQD |
| 원자재 | GLD, SLV, DBC, USO |
| 부동산 | VNQ, XLRE |
| 비트코인 | IBIT, FBTC |
| 국가 ETF | EWJ, EWY, FXI, EEM |
| 스타일 | VUG, VTV, MTUM, QUAL |

---

## 14-3. 로테이션 분석

카테고리 단위 평균 점수를 계산해 시장의 로테이션을 분석할 수 있다.

### 예시

```text
섹터 평균 RS:
- 기술: 91
- 금융: 72
- 헬스케어: 61
- 유틸리티: 35

해석:
위험 선호 성향이 강하며, 성장/기술 중심의 로테이션이 관찰됨.
```

---

## 14-4. 알림 기능

| 알림 조건 | 예시 |
|---|---|
| 카테고리 1위 변경 | 성장 테마 1위가 AIQ에서 SOXX로 변경 |
| 상대 강도 급등 | URA RS 45 → 78 |
| 강한 이탈 추정 | XLE 가격 하락 + 거래량 급증 |
| 고점 회복 | XLK 52주 고점 대비 -1% 이내 |
| 순위 급락 | SCHD 전체 순위 5위 → 18위 |

---

## 14-5. 사용자 개인화

| 기능 | 설명 |
|---|---|
| 관심 ETF | 사용자가 추적할 ETF만 선택 |
| 사용자 카테고리 | 직접 ETF 묶음 생성 |
| 개인 대시보드 | 관심 ETF 기준 바로미터 |
| 포트폴리오 비교 | 보유 종목과 ETF 흐름 비교 |
| 알림 설정 | 사용자별 알림 조건 |

---

# 15. 개발 시 주의사항

## 15-1. 실제 자금 흐름과 추정 지표를 혼동하지 말 것

가장 중요한 주의사항이다.

다음 표현은 피해야 한다.

```text
SOXX에 자금이 유입되었다.
```

MVP에서는 실제 Fund Flow를 알 수 없기 때문이다.

대신 다음처럼 표현한다.

```text
SOXX는 가격 상승과 거래량 증가가 동반되어 강한 유입으로 추정됩니다.
```

API 필드명도 명확히 구분한다.

```text
flowEstimateScore
flowEstimateType
```

실제 데이터가 들어오면 별도 필드를 사용한다.

```text
actualFundFlowAmount
actualFundFlowRate
```

---

## 15-2. 수정 종가 기준 사용

수익률 계산은 가능하면 수정 종가를 사용한다.

```text
adjustedClose
```

배당, 분할 등의 영향을 반영하기 위해서다.

다만 일부 API에서 수정 종가를 제공하지 않을 수 있으므로 fallback 정책을 둔다.

```text
adjustedClose가 있으면 adjustedClose 사용
없으면 close 사용
dataQualityStatus = CLOSE_USED_INSTEAD_OF_ADJUSTED_CLOSE
```

---

## 15-3. 휴장일 처리

기준일이 주말 또는 휴장일이면 최근 거래일을 사용한다.

```text
요청 기준일: 2026-05-17 일요일
실제 기준일: 2026-05-15 금요일
```

API 응답에는 요청 기준일과 실제 기준일을 구분해서 내려줄 수 있다.

```json
{
  "requestedDate": "2026-05-17",
  "baseDate": "2026-05-15"
}
```

---

## 15-4. 순위 기준을 명확히 고정할 것

순위 기준이 자주 바뀌면 사용자가 지표를 신뢰하기 어렵다.

MVP에서는 다음 기준을 고정하는 것이 좋다.

```text
카테고리 순위 = 상대 강도 점수 기준
전체 순위 = 상대 강도 점수 기준
```

주간 수익률 순위는 보조 지표로 제공한다.

---

## 15-5. 계산 정책은 설정화할 것

다음 값은 코드에 하드코딩하지 않는 것이 좋다.

| 정책 | 기본값 |
|---|---:|
| 주간 수익률 기간 | 5거래일 |
| 월간 수익률 기간 | 21거래일 |
| 최근 고점 기간 | 63거래일 |
| 52주 기간 | 252거래일 |
| 주간 수익률 가중치 | 0.40 |
| 월간 수익률 가중치 | 0.30 |
| YTD 수익률 가중치 | 0.20 |
| 고점 회복 가중치 | 0.10 |
| 강한 유입 추정 기준 | 70 |
| 강한 이탈 추정 기준 | -70 |

정책 객체 예시:

```java
public record IndicatorCalculationPolicy(
    int weeklyTradingDays,
    int monthlyTradingDays,
    int recentHighTradingDays,
    int yearlyTradingDays,
    BigDecimal weeklyWeight,
    BigDecimal monthlyWeight,
    BigDecimal ytdWeight,
    BigDecimal highRecoveryWeight
) {
}
```

---

## 15-6. 가격 데이터 품질 검증 필요

외부 API 데이터는 그대로 믿으면 안 된다.

검증 항목:

| 검증 항목 | 설명 |
|---|---|
| 가격 null 여부 | 필수 가격 누락 확인 |
| 음수 가격 | 비정상 데이터 |
| 고가 < 저가 | 비정상 데이터 |
| 종가 > 고가 | 비정상 데이터 |
| 거래량 음수 | 비정상 데이터 |
| 기준일 중복 | 중복 수집 방지 |
| 급격한 가격 변동 | 액면분할 또는 데이터 오류 가능성 |

---

## 15-7. 배치와 API 책임 분리

조회 API에서 무거운 계산을 하지 않는 것이 좋다.

나쁜 방식:

```text
사용자가 바로미터 화면 접속
→ API에서 가격 데이터 조회
→ 수익률 계산
→ 순위 계산
→ 응답
```

권장 방식:

```text
배치에서 계산 완료
→ 스냅샷 저장
→ API는 스냅샷 조회
```

---

## 15-8. ETF 티커 변경 가능성 고려

ETF는 상장폐지, 티커 변경, 병합 가능성이 있다.

MVP에서는 단순히 `active = false` 처리로 충분하다.

고도화 시에는 다음 필드를 둘 수 있다.

```text
listedDate
delistedDate
previousTicker
replacementTicker
```

---

## 15-9. 프론트엔드 표시용 필드와 계산용 필드 분리

계산용 값은 숫자로 저장하고, 표시용 포맷은 프론트엔드 또는 응답 DTO에서 처리한다.

```text
DB 저장: 3.2451
화면 표시: +3.25%
```

---

# 16. 전체 요약

ETF 바로미터는 ETF를 카테고리별로 관리하고, 가격 데이터를 수집하여, 주간 수익률·월간 수익률·YTD 수익률·고점 대비 하락률·상대 강도·순위 변화·자금 흐름 추정 점수를 제공하는 시장 흐름 분석 도구다.

핵심 설계 방향은 다음과 같다.

| 항목 | 설계 방향 |
|---|---|
| 구조 | Java 21, Spring Boot 3.x, JPA 기반 모놀리식 |
| DB | PostgreSQL 또는 MySQL |
| 데이터 수집 | 외부 API Provider 인터페이스로 추상화 |
| 가격 데이터 | 원천 가격 이력으로 별도 저장 |
| 지표 계산 | Calculator/Policy 클래스로 분리 |
| 화면 데이터 | 바로미터 스냅샷으로 저장 |
| 자금 흐름 | 실제 Fund Flow가 아닌 가격/거래량 기반 추정치로 명확히 구분 |
| 배치 | 가격 수집 → 지표 계산 → 스냅샷 생성 → 시장 요약 생성 |
| MVP | 카테고리 관리, ETF 관리, 가격 수집, 지표 계산, 바로미터 화면 |

MVP 1차에서 가장 중요한 완성 목표는 다음이다.

```text
1. 관리자가 ETF와 카테고리를 등록한다.
2. 배치가 ETF 가격 데이터를 수집한다.
3. 계산기가 주간 수익률, 고점 대비 하락률, 상대 강도, 순위를 계산한다.
4. 기준일별 바로미터 스냅샷을 저장한다.
5. 사용자는 카테고리별 ETF 흐름을 한 화면에서 확인한다.
```

이 구조로 시작하면 초기에는 단순한 ETF 분석 대시보드로 빠르게 출시할 수 있고, 이후 실제 Fund Flow 데이터, 알림, AI 리포트, 사용자별 관심 ETF, 로테이션 전략 분석까지 확장할 수 있다.
