아래 순서대로 요청하면 됩니다.  
핵심은 **설계서 → MVP 범위 확정 → DB/API 상세 → 백엔드 구현 단위 → 배치/계산 로직 → 화면/운영 → 테스트/배포** 순서로 쪼개는 것입니다.

---

# ETF 바로미터 개발 진행용 프롬프트 로드맵

## 사용 방법

매 단계마다 아래 프롬프트를 그대로 복사해서 요청하면 됩니다.

추천 진행 방식은 다음입니다.

```text
1단계 산출물 완성
→ 검토
→ 수정 요청
→ 확정
→ 2단계 진행
```

한 번에 “전체 구현해줘”라고 요청하면 범위가 너무 커져서 품질이 떨어집니다.  
반드시 **산출물 단위**로 나눠서 진행하는 것이 좋습니다.

---

# 0단계. 공통 컨텍스트 프롬프트

앞으로 모든 요청 앞에 붙이면 좋은 공통 문맥입니다.

```markdown
너는 20년차 시니어 백엔드 개발자이자 Java 21, Spring Boot 3.x, JPA, PostgreSQL 기반 서비스 아키텍트다.

나는 “ETF 바로미터”라는 ETF 시장 흐름 분석 서비스를 만들고 있다.

제품 목적은 주요 섹터·테마·자산군 ETF의 주간 수익률, 고점 대비 하락률, 상대 강도, 자금 흐름 추정 지표를 비교하여 시장에서 어떤 섹터와 테마가 강하고 약한지 한눈에 파악하는 것이다.

기술 기준은 다음과 같다.

- Java 21
- Spring Boot 3.x
- Spring Data JPA
- PostgreSQL 우선
- 초기 구조는 모놀리식
- 추후 배치, 분석, 알림 기능을 분리할 수 있게 설계
- 외부 가격 API 의존성은 Provider 인터페이스로 추상화
- 계산 로직은 Service에 몰지 말고 Calculator / Policy 클래스로 분리
- 원천 가격 데이터와 화면 표시용 스냅샷 데이터를 분리
- 실제 ETF Fund Flow와 가격/거래량 기반 자금 흐름 추정 지표를 명확히 구분

이전 설계서인 design.md 내용을 기준으로, 실제 개발 가능한 수준의 산출물을 작성해줘.
```

---

# 1단계. MVP 범위 확정

## 목적

설계서가 크기 때문에 먼저 **정확히 어디까지 만들지** 확정합니다.

## 산출물

- [MVP 1차 범위](./mvp-scope.md)

## 요청 프롬프트

```markdown
design.md를 기준으로 ETF 바로미터의 MVP 1차 개발 범위를 확정해줘.

다음 형식으로 정리해줘.

1. MVP 1차에서 반드시 구현할 기능
2. MVP 1차에서 제외할 기능
3. MVP 2차로 넘길 기능
4. 고도화 기능
5. 개발 순서
6. 각 기능별 예상 난이도
7. 각 기능별 선행 조건
8. MVP 1차 완료 기준

조건:

- Java 21, Spring Boot 3.x, JPA, PostgreSQL 기준
- 백엔드 중심으로 작성
- 화면은 백엔드 API가 제공해야 할 데이터 기준으로만 정의
- 너무 이상적인 범위가 아니라 실제 1인 개발 또는 소규모 팀이 만들 수 있는 범위로 줄여줘
- MVP 1차는 “사용자가 카테고리별 ETF 바로미터를 볼 수 있는 상태”까지를 목표로 해줘
```

---

# 2단계. 기능 명세서 작성

## 목적

MVP 기능을 개발 가능한 단위로 쪼갭니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기능 명세서를 작성해줘.

다음 기능을 기준으로 작성해줘.

- ETF 카테고리 관리
- ETF 관리
- ETF 가격 데이터 수집
- 가격 데이터 저장
- 주간 수익률 계산
- 월간 수익률 계산
- YTD 수익률 계산
- 최근 고점 대비 하락률 계산
- 52주 고점 대비 하락률 계산
- 상대 강도 점수 계산
- 카테고리 내 순위 계산
- 전체 ETF 순위 계산
- 전주 대비 순위 변화 계산
- 자금 흐름 추정 점수 계산
- 바로미터 스냅샷 생성
- 바로미터 조회 API
- 배치 실행 이력 관리

각 기능마다 다음 항목을 포함해줘.

1. 기능 목적
2. 사용자 또는 관리자 시나리오
3. 입력값
4. 처리 로직
5. 출력값
6. 예외 케이스
7. 저장 또는 조회해야 하는 데이터
8. 관련 도메인 객체
9. 관련 API
10. MVP 구현 우선순위

문체는 개발 기능 명세서 스타일로 작성해줘.
```

---

# 3단계. DB 상세 설계

## 목적

테이블 구조를 확정합니다.  
이 단계가 끝나야 Entity, Repository, API 구현으로 넘어갈 수 있습니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기준으로 PostgreSQL DB 상세 설계를 작성해줘.

대상 테이블은 다음과 같다.

- etf_category
- etf
- etf_price_history
- etf_indicator
- etf_barometer_snapshot
- etf_market_summary
- batch_execution_history

각 테이블마다 다음 내용을 포함해줘.

1. 테이블 목적
2. 컬럼명
3. 데이터 타입
4. nullable 여부
5. PK
6. FK
7. Unique 제약
8. Check 제약
9. Index
10. 예시 데이터
11. 설계 이유

추가로 다음도 작성해줘.

- 전체 ERD를 텍스트로 표현
- PostgreSQL DDL
- JPA Entity 매핑 시 주의사항
- BigDecimal을 써야 하는 컬럼과 이유
- ticker, base_date 기준 중복 방지 전략
- soft delete 또는 active flag 적용 기준
- batch 재처리를 고려한 데이터 구조

조건:

- Java 21, Spring Boot 3.x, JPA 기준
- PostgreSQL 기준
- 가격, 수익률, 점수 데이터는 정밀도 손실이 없도록 설계
- 원천 가격 데이터와 계산 지표와 화면 스냅샷을 분리
```

---

# 4단계. API 상세 설계

## 목적

프론트엔드 또는 백엔드 테스트에서 사용할 API 명세를 확정합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기준으로 Spring Boot REST API 상세 명세서를 작성해줘.

대상 API는 다음과 같다.

1. ETF 카테고리 목록 조회
2. ETF 카테고리 등록
3. ETF 카테고리 수정
4. ETF 카테고리 비활성화
5. ETF 목록 조회
6. ETF 등록
7. ETF 수정
8. ETF 비활성화
9. ETF 가격 데이터 조회
10. ETF 바로미터 최신 조회
11. 특정 기준일 ETF 바로미터 조회
12. 카테고리별 랭킹 조회
13. 시장 요약 조회
14. 배치 실행 이력 조회
15. 수동 배치 실행

각 API마다 다음 항목을 작성해줘.

- HTTP Method
- URI
- 사용 목적
- Request Parameters
- Request Body
- Response Body 예시
- HTTP Status Code
- Validation 규칙
- 예외 응답 예시
- 관련 Service
- 관련 Repository
- 권한 필요 여부

추가로 다음도 작성해줘.

- 공통 응답 포맷
- 공통 에러 응답 포맷
- 페이징 응답 포맷
- 날짜 파라미터 처리 방식
- baseDate가 휴장일일 때 처리 방식
- 관리자 API와 사용자 API 분리 기준

조건:

- Spring Boot 3.x 기준
- RESTful하게 설계
- DTO 이름까지 제안
- MVP 구현에 필요한 수준으로 구체적으로 작성
```

---

# 5단계. 프로젝트 패키지 구조 설계

## 목적

실제 Spring Boot 프로젝트의 구조를 정합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 백엔드 프로젝트의 패키지 구조를 설계해줘.

기준은 다음과 같다.

- Java 21
- Spring Boot 3.x
- Spring Data JPA
- PostgreSQL
- 초기에는 모놀리식
- 도메인별 패키지 구조
- 계산 로직은 Calculator / Policy로 분리
- 외부 가격 수집은 Provider 인터페이스로 추상화
- 배치 기능은 별도 패키지로 분리

다음 내용을 포함해줘.

1. 전체 패키지 구조
2. 각 패키지의 책임
3. Controller, Service, Domain, Repository, DTO 위치
4. Calculator 패키지 구조
5. Batch 패키지 구조
6. External Provider 패키지 구조
7. 공통 예외 처리 패키지 구조
8. 공통 응답 객체 위치
9. 설정 파일 구조
10. 추후 마이크로서비스로 분리할 때의 경계

추가로 각 패키지별 대표 클래스명도 제안해줘.
```

---

# 6단계. JPA Entity 설계

## 목적

DB 설계를 Java 도메인 객체로 옮깁니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기준으로 JPA Entity 코드를 설계해줘.

대상 Entity는 다음과 같다.

- EtfCategory
- Etf
- EtfPriceHistory
- EtfIndicator
- BarometerSnapshot
- MarketSummary
- BatchExecutionHistory

각 Entity마다 다음을 작성해줘.

1. Java 코드
2. 필드 설명
3. JPA 어노테이션
4. 연관관계 매핑
5. 생성자 또는 정적 팩토리 메서드
6. 도메인 메서드
7. 변경 메서드
8. 생성/수정 규칙
9. equals/hashCode 적용 기준
10. 주의사항

조건:

- Java 21
- Spring Boot 3.x
- Jakarta Persistence 기준
- Lombok 사용 가능하지만 남용하지 말 것
- Entity에는 Setter를 열지 말 것
- BigDecimal 필드는 precision/scale을 명확히 지정
- LocalDate, LocalDateTime 사용
- BaseTimeEntity가 필요하면 함께 설계
- active flag를 사용한 비활성화 구조 포함
```

---

# 7단계. Repository 설계

## 목적

조회 쿼리와 저장 로직을 정리합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기준으로 Repository 인터페이스를 설계해줘.

대상 Repository는 다음과 같다.

- EtfCategoryRepository
- EtfRepository
- EtfPriceHistoryRepository
- EtfIndicatorRepository
- BarometerSnapshotRepository
- MarketSummaryRepository
- BatchExecutionHistoryRepository

각 Repository마다 다음을 작성해줘.

1. Repository Java 코드
2. 필요한 쿼리 메서드
3. @Query가 필요한 메서드
4. Optional 사용 기준
5. 페이징이 필요한 메서드
6. 인덱스와 연결되는 조회 패턴
7. N+1 문제가 발생할 수 있는 지점
8. fetch join 또는 EntityGraph 적용 여부
9. 배치 처리에 필요한 조회 메서드

조건:

- Spring Data JPA 기준
- QueryDSL이 필요하면 필요한 부분만 제안
- MVP에서는 복잡한 동적 쿼리를 최소화
- ticker와 baseDate 조회가 많다는 점을 반영
```

---

# 8단계. DTO 설계

## 목적

Entity를 API 응답에 직접 노출하지 않도록 요청/응답 DTO를 만듭니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기준으로 Request/Response DTO를 설계해줘.

다음 API 영역별로 DTO를 작성해줘.

1. ETF 카테고리 관리 DTO
2. ETF 관리 DTO
3. ETF 가격 데이터 조회 DTO
4. ETF 바로미터 조회 DTO
5. 카테고리별 랭킹 DTO
6. 시장 요약 DTO
7. 배치 실행 이력 DTO
8. 공통 응답 DTO
9. 공통 에러 응답 DTO

각 DTO마다 다음을 포함해줘.

- Java record 코드
- 필드 설명
- validation 어노테이션
- 예시 JSON
- Entity 또는 Projection에서 변환하는 정적 팩토리 메서드

조건:

- Java 21 record 사용
- Jakarta Validation 사용
- Entity를 직접 반환하지 않는 구조
- BigDecimal 응답 포맷 고려
- baseDate, requestedDate 구분
```

---

# 9단계. 지표 계산 로직 상세 설계

## 목적

ETF 바로미터의 핵심인 계산식을 코드화하기 전에 확정합니다.

## 요청 프롬프트

```markdown
ETF 바로미터의 지표 계산 로직을 실제 구현 가능한 수준으로 상세 설계해줘.

계산 대상 지표는 다음과 같다.

- 주간 수익률
- 월간 수익률
- YTD 수익률
- 최근 고점 대비 하락률
- 52주 고점 대비 하락률
- 카테고리 내 순위
- 전체 ETF 내 순위
- 전주 대비 순위 변화
- 상대 강도 점수
- 자금 흐름 추정 점수
- 자금 흐름 추정 등급

각 지표마다 다음을 작성해줘.

1. 계산 목적
2. 입력 데이터
3. 공식
4. Java 구현 시 고려사항
5. BigDecimal 처리 방식
6. null 처리 방식
7. 데이터 부족 시 처리 방식
8. 예시 입력
9. 예시 출력
10. 테스트 케이스

추가로 다음 클래스를 설계해줘.

- IndicatorCalculationPolicy
- ReturnCalculator
- DrawdownCalculator
- RelativeStrengthCalculator
- FlowEstimateCalculator
- RankingCalculator
- IndicatorCalculationService

조건:

- Service에 계산식이 몰리지 않도록 Calculator로 분리
- 수정 종가 adjustedClose 기준
- 5거래일, 21거래일, 63거래일, 252거래일 기준
- 실제 Fund Flow가 아니라 추정 지표임을 코드와 필드명에서 명확히 구분
```

---

# 10단계. 지표 계산 Java 코드 작성

## 목적

9단계 설계를 실제 코드로 변환합니다.

## 요청 프롬프트

```markdown
이전 단계에서 설계한 ETF 바로미터 지표 계산 로직을 Java 코드로 작성해줘.

작성 대상 클래스는 다음과 같다.

- IndicatorCalculationPolicy
- ReturnCalculator
- DrawdownCalculator
- RelativeStrengthCalculator
- FlowEstimateCalculator
- RankingCalculator
- IndicatorCalculationService

조건:

- Java 21
- Spring Boot 3.x
- BigDecimal 기반 계산
- null-safe 처리
- 계산 결과는 소수점 scale 정책을 명확히 적용
- 테스트하기 쉬운 순수 Java 클래스 중심
- Calculator는 가능하면 Spring 의존성을 줄일 것
- 실제 ETF Fund Flow가 아니라 flowEstimateScore라는 추정 지표로 명명
- 예외 상황은 명확히 처리
- 각 클래스별 단위 테스트 예시도 함께 작성

출력 형식:

1. 클래스별 역할 요약
2. Java 코드
3. 테스트 코드
4. 구현 시 주의사항
```

---

# 11단계. 가격 데이터 수집 Provider 설계

## 목적

외부 API 의존성을 낮추고 교체 가능한 수집 구조를 만듭니다.

## 요청 프롬프트

```markdown
ETF 가격 데이터 수집 계층을 설계해줘.

목표는 외부 API 의존성을 낮추기 위해 Provider 인터페이스를 만들고, 구현체를 교체할 수 있게 하는 것이다.

다음 내용을 포함해줘.

1. EtfPriceProvider 인터페이스
2. EtfPriceResponse DTO
3. YahooFinancePriceProvider 예시 구현 구조
4. AlphaVantagePriceProvider 예시 구현 구조
5. CompositeEtfPriceProvider fallback 구조
6. 외부 API 실패 시 재시도 전략
7. Rate Limit 대응 전략
8. 데이터 품질 검증 로직
9. 수집 결과를 EtfPriceHistory로 변환하는 Mapper
10. 수집 Service 구조

조건:

- Java 21
- Spring Boot 3.x
- RestClient 또는 WebClient 기준으로 제안
- 실제 API 키가 없는 상태에서도 구조를 이해할 수 있게 작성
- MVP에서는 하나의 Provider만 구현해도 되지만 확장 가능해야 함
- 수집 실패와 데이터 오류를 구분
```

---

# 12단계. 가격 수집 배치 설계

## 목적

ETF 가격 데이터를 매일 수집하는 배치를 설계합니다.

## 요청 프롬프트

```markdown
ETF 바로미터의 가격 수집 배치를 상세 설계해줘.

배치명은 다음과 같다.

- ETF_PRICE_DAILY_COLLECT_BATCH

다음 내용을 포함해줘.

1. 배치 목적
2. 실행 주기
3. 입력값
4. 처리 단계
5. 활성 ETF 목록 조회 방식
6. 외부 Provider 호출 방식
7. 가격 데이터 upsert 방식
8. ticker + baseDate 중복 방지 방식
9. 실패 시 처리 전략
10. 일부 ETF 실패 시 PARTIAL_SUCCESS 처리
11. batch_execution_history 기록 방식
12. 수동 재실행 방식
13. Java 코드 구조
14. Spring Scheduler 기반 구현 예시
15. Spring Batch를 사용할 경우의 구조 비교

조건:

- MVP에서는 Spring Scheduler 기반으로 단순하게 시작
- 추후 Spring Batch로 확장 가능하게 설계
- ETF별 트랜잭션 분리
- 외부 API 장애 대응 포함
```

---

# 13단계. 지표 계산 배치 설계

## 목적

가격 수집 이후 지표를 계산하고 저장하는 배치를 설계합니다.

## 요청 프롬프트

```markdown
ETF 바로미터의 지표 계산 배치를 상세 설계해줘.

배치명은 다음과 같다.

- ETF_INDICATOR_CALC_BATCH

다음 내용을 포함해줘.

1. 배치 목적
2. 실행 시점
3. 기준일 결정 방식
4. 필요한 가격 데이터 조회 범위
5. ETF별 지표 계산 단계
6. 전체 ETF 기준 상대 강도 계산 단계
7. 카테고리별 순위 계산 단계
8. 전체 순위 계산 단계
9. 전주 대비 순위 변화 계산 단계
10. etf_indicator 저장 방식
11. 기존 데이터가 있을 때 재계산 방식
12. 실패 시 재처리 전략
13. 데이터 부족 ETF 처리 방식
14. batch_execution_history 기록 방식
15. Java 코드 구조

조건:

- Java 21, Spring Boot 3.x, JPA 기준
- 계산 로직은 Calculator에 위임
- Service는 프로세스 조율 역할만 수행
- 재실행 가능한 idempotent 구조로 설계
```

---

# 14단계. 바로미터 스냅샷 생성 설계

## 목적

화면에서 빠르게 조회할 수 있는 스냅샷 데이터를 만듭니다.

## 요청 프롬프트

```markdown
ETF 바로미터 스냅샷 생성 기능을 상세 설계해줘.

배치명은 다음과 같다.

- ETF_BAROMETER_SNAPSHOT_BATCH

다음 내용을 포함해줘.

1. 스냅샷의 목적
2. etf_indicator와 etf_barometer_snapshot의 차이
3. 기준일별 스냅샷 생성 방식
4. 카테고리별 그룹핑 방식
5. categoryBest 계산 방식
6. 화면 표시용 필드 구성
7. payload JSON 사용 여부와 장단점
8. 기존 스냅샷이 있을 때 재생성 방식
9. 조회 성능을 위한 인덱스 전략
10. Snapshot 생성 Service 코드 구조
11. Snapshot 조회 Service 코드 구조
12. API 응답 DTO 변환 방식

조건:

- 원천 데이터와 화면 데이터를 분리
- 조회 API는 스냅샷을 읽는 구조
- 재처리 가능한 구조
- MVP에서는 화면에 필요한 최소 필드를 명시적으로 컬럼화
```

---

# 15단계. 시장 요약 리포트 설계

## 목적

강세/약세 ETF와 카테고리를 요약하는 기능을 만듭니다.

## 요청 프롬프트

```markdown
ETF 바로미터의 시장 요약 리포트 기능을 설계해줘.

MVP에서는 AI 요약이 아니라 규칙 기반 요약으로 구현한다.

다음 내용을 포함해줘.

1. 시장 요약 리포트의 목적
2. 입력 데이터
3. 강세 ETF 선정 기준
4. 약세 ETF 선정 기준
5. 강세 카테고리 선정 기준
6. 약세 카테고리 선정 기준
7. 성장주 우위 / 방어주 우위 / 가치주 우위 등 로테이션 해석 규칙
8. summaryText 생성 규칙
9. MarketSummary Entity 저장 방식
10. MarketSummaryService 구조
11. API 응답 예시
12. 향후 AI 요약으로 확장하는 방법

조건:

- MVP에서는 규칙 기반으로 작성
- 실제 투자 조언처럼 보이지 않게 표현
- 자금 흐름은 실제 유입/유출이 아니라 추정이라고 명확히 표현
```

---

# 16단계. Controller / Service 구현

## 목적

실제 백엔드 주요 코드를 작성합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차의 Controller와 Application Service 코드를 작성해줘.

대상 영역은 다음과 같다.

1. EtfCategoryController
2. AdminEtfCategoryController
3. EtfController
4. AdminEtfController
5. BarometerController
6. MarketSummaryController
7. BatchExecutionController

그리고 다음 Service를 작성해줘.

1. EtfCategoryService
2. EtfService
3. BarometerQueryService
4. MarketSummaryQueryService
5. BatchExecutionQueryService
6. BatchManualExecutionService

조건:

- Java 21
- Spring Boot 3.x
- REST API
- DTO 기반 입출력
- Entity 직접 반환 금지
- 트랜잭션 경계 명확히 표시
- Validation 적용
- 관리자 API와 사용자 API 분리
- 예외 처리는 GlobalExceptionHandler로 위임
- 코드가 너무 길면 영역별로 나눠서 작성
```

---

# 17단계. 예외 처리와 공통 응답 설계

## 목적

API 품질을 높이고 에러 응답을 표준화합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 백엔드의 공통 응답과 예외 처리 구조를 설계해줘.

다음 내용을 포함해줘.

1. 공통 성공 응답 포맷
2. 공통 에러 응답 포맷
3. ErrorCode enum
4. BusinessException
5. NotFoundException
6. DuplicateResourceException
7. InvalidDateException
8. ExternalApiException
9. BatchExecutionException
10. GlobalExceptionHandler
11. Validation 에러 처리
12. 예외별 HTTP Status 매핑
13. API 응답 예시

조건:

- Spring Boot 3.x
- Java 21
- record 사용 가능
- 클라이언트가 이해하기 쉬운 에러 코드 사용
- 내부 시스템 오류 메시지를 그대로 노출하지 말 것
```

---

# 18단계. 테스트 전략 수립

## 목적

계산 로직과 배치의 안정성을 검증합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차의 테스트 전략을 작성해줘.

다음 테스트 범위를 포함해줘.

1. Calculator 단위 테스트
2. RelativeStrengthCalculator 테스트
3. FlowEstimateCalculator 테스트
4. RankingCalculator 테스트
5. Repository 테스트
6. Service 테스트
7. Controller 테스트
8. Batch 테스트
9. 외부 Provider Mock 테스트
10. 통합 테스트
11. 회귀 테스트

각 테스트마다 다음 내용을 작성해줘.

- 테스트 목적
- 테스트 대상
- Given/When/Then
- 주요 케이스
- 엣지 케이스
- 예시 테스트 코드

조건:

- JUnit 5
- AssertJ
- Mockito
- Spring Boot Test
- Testcontainers PostgreSQL 사용 여부도 제안
- 수익률 계산의 BigDecimal 비교 기준 포함
```

---

# 19단계. 계산 로직 단위 테스트 코드 작성

## 목적

ETF 바로미터의 핵심인 계산기를 검증합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 계산 로직의 단위 테스트 코드를 작성해줘.

대상 클래스는 다음과 같다.

- ReturnCalculator
- DrawdownCalculator
- RelativeStrengthCalculator
- FlowEstimateCalculator
- RankingCalculator

각 클래스별로 다음 테스트를 작성해줘.

1. 정상 계산 케이스
2. null 입력 케이스
3. 데이터 부족 케이스
4. 0 또는 음수 방어 케이스
5. 경계값 케이스
6. 순위 동률 케이스
7. BigDecimal scale 검증
8. 자금 흐름 추정 등급 검증

조건:

- JUnit 5
- AssertJ
- Mockito는 필요한 경우만 사용
- Calculator는 순수 Java 객체로 테스트
- 테스트 메서드명은 한글 또는 의미 있는 영어로 작성
- 실제 ETF 예시 티커를 사용해도 됨
```

---

# 20단계. 초기 데이터 Seed 설계

## 목적

카테고리와 ETF 초기 데이터를 DB에 넣습니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차의 초기 데이터 Seed 전략을 작성해줘.

초기 카테고리와 ETF는 다음을 사용한다.

섹터 ETF:
- XLK 정보기술
- XLV 헬스케어
- XLF 금융
- XLC 커뮤니케이션
- XLY 임의소비재
- XLP 필수소비재
- XLI 산업재
- XLU 유틸리티
- XLE 에너지
- XLRE 리츠
- XLB 소재

가치/성장 ETF:
- VUG 대형 성장
- IWP 중형 성장
- VTV 대형 가치
- VOE 중형 가치

성장 테마 ETF:
- SOXX 반도체
- SKYY 클라우드
- AIQ AI
- CIBR 사이버보안

배당 ETF:
- VIG 배당 성장
- SCHD 고배당
- VNQ 리츠
- JEPQ 커버드콜

혁신 테마 ETF:
- BOTZ 로봇/AI
- URA 우라늄
- IBIT 비트코인 현물
- ARKK 혁신 성장

다음 내용을 작성해줘.

1. 카테고리 Seed 데이터
2. ETF Seed 데이터
3. data.sql 방식
4. Flyway migration 방식
5. 운영 환경에서 Seed 적용 시 주의사항
6. 중복 실행 방지 전략
7. display_order 부여 기준
8. active 기본값

PostgreSQL 기준 SQL도 함께 작성해줘.
```

---

# 21단계. Flyway 마이그레이션 작성

## 목적

DB 스키마를 코드로 관리합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 기준으로 Flyway 마이그레이션 SQL을 작성해줘.

다음 파일 기준으로 작성해줘.

- V1__create_etf_category.sql
- V2__create_etf.sql
- V3__create_etf_price_history.sql
- V4__create_etf_indicator.sql
- V5__create_etf_barometer_snapshot.sql
- V6__create_etf_market_summary.sql
- V7__create_batch_execution_history.sql
- V8__insert_initial_categories_and_etfs.sql

조건:

- PostgreSQL 기준
- PK는 BIGSERIAL 또는 IDENTITY 중 하나로 일관되게 사용
- created_at, updated_at 포함
- unique, index, check constraint 포함
- ticker는 대문자 저장 기준
- base_date 인덱스 포함
- 중복 실행 방지 가능한 insert 작성
- 각 SQL에 주석 포함
```

---

# 22단계. 프론트엔드 화면 요구사항 작성

## 목적

프론트엔드 개발자에게 전달 가능한 화면 명세를 만듭니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차의 프론트엔드 화면 요구사항을 작성해줘.

대상 화면은 다음과 같다.

1. ETF 바로미터 메인 대시보드
2. 카테고리별 ETF 랭킹 화면
3. ETF 관리 화면
4. ETF 카테고리 관리 화면
5. 배치 실행 이력 화면

각 화면마다 다음 내용을 포함해줘.

- 화면 목적
- 주요 사용자
- 표시 데이터
- API 연동 정보
- 컴포넌트 구성
- 테이블 컬럼
- 카드 UI 구성
- 필터 조건
- 정렬 조건
- 강조 표시 규칙
- 에러 상태
- 로딩 상태
- 빈 데이터 상태

조건:

- 프론트엔드 기술 스택은 특정하지 말 것
- 백엔드 API 응답을 기준으로 작성
- 상승/하락, 강세/약세, 순위 개선/악화 표시 규칙 포함
- 자금 흐름 추정 지표는 실제 Fund Flow가 아님을 화면에서 명확히 표시
```

---

# 23단계. 운영/배포 설계

## 목적

로컬 개발을 넘어 실제 운영 가능한 구조를 만듭니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차의 운영 및 배포 설계를 작성해줘.

다음 내용을 포함해줘.

1. 로컬 개발 환경
2. dev/stage/prod 환경 분리
3. application.yml 구성
4. DB 접속 설정
5. 외부 API Key 관리
6. 배치 실행 시간 설정
7. 로그 전략
8. 장애 모니터링
9. 배치 실패 알림 방식
10. Dockerfile
11. docker-compose.yml
12. PostgreSQL 컨테이너 구성
13. Flyway 실행 방식
14. 운영 배포 체크리스트
15. 백업 전략

조건:

- Java 21
- Spring Boot 3.x
- PostgreSQL
- Docker 기반
- 초기에는 단순 배포 기준
- 추후 클라우드 배포로 확장 가능하게 작성
```

---

# 24단계. 보안 설계

## 목적

관리자 API 보호와 외부 키 관리를 설계합니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차의 보안 설계를 작성해줘.

다음 내용을 포함해줘.

1. 사용자 API와 관리자 API 분리
2. 관리자 인증 방식
3. MVP에서 사용할 수 있는 간단한 인증 방식
4. Spring Security 적용 구조
5. API Key 또는 Basic Auth 사용 가능성 비교
6. 외부 가격 API Key 보호 방식
7. CORS 설정
8. 관리자 API 접근 제한
9. 운영 환경 보안 체크리스트
10. 향후 JWT 또는 OAuth2로 확장하는 방법

조건:

- Spring Boot 3.x
- Spring Security 6 기준
- MVP에서는 과도하게 복잡하지 않게 설계
- 관리자 API는 최소한 보호되어야 함
```

---

# 25단계. 리팩토링 기준 수립

## 목적

구현이 진행되면서 구조가 무너지지 않도록 기준을 세웁니다.

## 요청 프롬프트

```markdown
ETF 바로미터 백엔드 개발 중 지켜야 할 리팩토링 기준과 코드 품질 기준을 작성해줘.

다음 내용을 포함해줘.

1. Controller 책임 기준
2. Application Service 책임 기준
3. Domain Entity 책임 기준
4. Calculator 책임 기준
5. Repository 책임 기준
6. DTO 사용 기준
7. Transaction 경계 기준
8. 예외 처리 기준
9. 테스트 작성 기준
10. 패키지 의존성 규칙
11. 순환 참조 방지 규칙
12. 배치 코드 품질 기준
13. 외부 API Provider 구현 기준
14. 코드 냄새 예시와 개선 방법

조건:

- Java 21, Spring Boot 3.x 기준
- 실무 백엔드 코드 품질 관점
- ETF 바로미터 도메인 예시를 포함
```

---

# 26단계. 구현 순서별 작업 티켓 생성

## 목적

Jira, Notion, GitHub Issues에 넣을 수 있는 작업 목록을 만듭니다.

## 요청 프롬프트

```markdown
ETF 바로미터 MVP 1차 개발을 위한 작업 티켓 목록을 만들어줘.

다음 형식으로 작성해줘.

- Epic
- Story
- Task
- Acceptance Criteria
- 예상 난이도
- 선행 작업
- 산출물
- 테스트 기준

대상 영역은 다음과 같다.

1. 프로젝트 초기 설정
2. DB 마이그레이션
3. Entity 구현
4. Repository 구현
5. ETF 카테고리 관리 API
6. ETF 관리 API
7. 가격 수집 Provider
8. 가격 수집 배치
9. 지표 계산 Calculator
10. 지표 계산 배치
11. 바로미터 스냅샷 생성
12. 바로미터 조회 API
13. 시장 요약 API
14. 배치 실행 이력 API
15. 테스트
16. 운영 설정
17. 배포

조건:

- 실제 개발자가 순서대로 작업할 수 있게 작성
- 각 티켓은 너무 크지 않게 분리
- MVP 1차 완료 기준 포함
```

---

# 27단계. 실제 구현 시작 프롬프트

## 목적

이제 코드를 작성하기 시작합니다.

## 요청 프롬프트

```markdown
이제 ETF 바로미터 MVP 1차 백엔드 구현을 시작하자.

먼저 Spring Boot 프로젝트 초기 구성을 작성해줘.

조건:

- Java 21
- Spring Boot 3.x
- Gradle
- Spring Web
- Spring Data JPA
- Validation
- PostgreSQL Driver
- Flyway
- Lombok
- Spring Security는 일단 의존성만 포함하거나 최소 설정
- 테스트 의존성 포함
- 패키지명은 `com.example.etfbarometer`
- PostgreSQL 기준 application.yml 작성
- dev profile과 local profile 분리
- 기본 Health Check API 포함

출력 내용:

1. build.gradle
2. settings.gradle
3. application.yml
4. application-local.yml
5. application-dev.yml
6. 메인 Application 클래스
7. 기본 패키지 구조
8. HealthCheckController
9. 로컬 실행 방법
```

---

# 추천 진행 순서 요약

아래 순서로 진행하면 됩니다.

| 순서 | 단계 | 산출물 |
|---:|---|---|
| 1 | MVP 범위 확정 | 개발 범위 |
| 2 | 기능 명세서 | 기능별 요구사항 |
| 3 | DB 상세 설계 | 테이블, DDL |
| 4 | API 상세 설계 | REST API 명세 |
| 5 | 패키지 구조 | 프로젝트 구조 |
| 6 | Entity 설계 | JPA Entity |
| 7 | Repository 설계 | 조회/저장 구조 |
| 8 | DTO 설계 | 요청/응답 객체 |
| 9 | 계산 로직 설계 | 공식, 정책 |
| 10 | 계산 코드 작성 | Calculator |
| 11 | Provider 설계 | 외부 가격 수집 |
| 12 | 가격 수집 배치 | 가격 데이터 저장 |
| 13 | 지표 계산 배치 | Indicator 저장 |
| 14 | 스냅샷 생성 | 화면용 데이터 |
| 15 | 시장 요약 | 규칙 기반 리포트 |
| 16 | Controller/Service | API 구현 |
| 17 | 예외/응답 | 공통 API 품질 |
| 18 | 테스트 전략 | 테스트 계획 |
| 19 | 테스트 코드 | 계산 검증 |
| 20 | Seed 데이터 | 초기 ETF 데이터 |
| 21 | Flyway | DB 마이그레이션 |
| 22 | 화면 요구사항 | 프론트 명세 |
| 23 | 운영/배포 | Docker, 환경설정 |
| 24 | 보안 | 관리자 API 보호 |
| 25 | 리팩토링 기준 | 코드 품질 기준 |
| 26 | 작업 티켓 | 개발 일정화 |
| 27 | 구현 시작 | Spring Boot 초기 코드 |

---

# 가장 먼저 요청할 프롬프트

지금 바로 다음 단계로 진행하려면 이 프롬프트부터 쓰는 것이 좋습니다.

```markdown
design.md를 기준으로 ETF 바로미터의 MVP 1차 개발 범위를 확정해줘.

다음 형식으로 정리해줘.

1. MVP 1차에서 반드시 구현할 기능
2. MVP 1차에서 제외할 기능
3. MVP 2차로 넘길 기능
4. 고도화 기능
5. 개발 순서
6. 각 기능별 예상 난이도
7. 각 기능별 선행 조건
8. MVP 1차 완료 기준

조건:

- Java 21, Spring Boot 3.x, JPA, PostgreSQL 기준
- 백엔드 중심으로 작성
- 화면은 백엔드 API가 제공해야 할 데이터 기준으로만 정의
- 너무 이상적인 범위가 아니라 실제 1인 개발 또는 소규모 팀이 만들 수 있는 범위로 줄여줘
- MVP 1차는 “사용자가 카테고리별 ETF 바로미터를 볼 수 있는 상태”까지를 목표로 해줘
```

이후에는 **2단계 기능 명세서 → 3단계 DB 상세 설계 → 4단계 API 상세 설계** 순서로 진행하면 됩니다.
