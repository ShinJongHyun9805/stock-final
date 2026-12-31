# Stock 백엔드 개발 컨벤션

## 프로젝트 구조

stock은 Java 21, Spring Boot 4, Spring MVC, Spring Data JPA, PostgreSQL을 사용한다. backend 하위 stock-bo-app은 웹 API, stock-batch-app은 독립 Quartz 실행 앱, stock-core는 두 앱이 의존하는 공통 라이브러리다. 앱끼리 직접 의존하지 않는다. Gradle 태스크는 프로젝트 루트에서 실행한다.

```text
backend/stock-bo-app/src/main/java/com/tf/stock/
├── handler/api/v1/
│   ├── na/auth/                    로그인
│   └── au/{기능}/                  인증이 필요한 API
│       ├── V1Au…Controller.java    HTTP 매핑과 요청 바인딩
│       ├── docs/                   기능별 ApiDocs 인터페이스
│       ├── dto/                    요청과 응답 record
│       └── service/                조회·검증·변경을 수행하는 서비스
├── dao/data_source_default/
│   ├── …Dao.java                   업무에서 사용하는 데이터 접근 인터페이스
│   ├── jpa/                        DAO 구현과 Spring Data repository
│   └── model/entity/               테이블에 매핑하는 엔티티와 관련 enum
├── common/
│   ├── external/                   외부 조회 인터페이스와 토스 클라이언트
│   ├── manager/                    세션 관리와 백그라운드 수집
│   ├── model/                      여러 기능이 공유하는 차트·인증 모델
│   └── exception/                  공통 예외와 HTTP 오류 처리
└── config/                         보안·캐시·비동기 작업 등 Spring 설정
```

stock-batch-app은 com.tf.stock.batch 아래 manager(스케줄), service(공통 실행), job.common(공통 잡), job.<업무명>(잡별 진입점), job.<업무명>.service(업무 처리), common.dao.data_source_default(DB 접근), handler.api.v1.au.batch(제어 API)로 분류한다.

신규 예약 잡은 stock-batch-app의 BatchTask 구현과 batch_job의 고유 코드로 연결한다. BatchManager가 스케줄을 관리하고 BatchJobExecutor가 실행 전 활성 확인, 동시 실행 방지 및 이력 시작과 종료를 담당한다. 종목별 영속화와 상세 이력은 함께 커밋한다. 모듈 실행과 설정은 루트 README를 따른다.

## 컨트롤러와 API 계약

- 인증이 필요한 기능은 `handler.api.v1.au`, 공개 로그인은 `handler.api.v1.na`에 둔다. stock의 공개 URL은 `/api/v1/auth/login`, `/api/v1/etfs` 등의 기존 리소스 경로를 사용한다. 접근 권한은 `SecurityConfig`에서 HTTP 메서드와 경로별로 정의한다.
- 컨트롤러가 같은 기능의 `docs/V1Au…ApiDocs` 또는 `docs/V1Na…ApiDocs`를 구현한다. HTTP 매핑·파라미터 바인딩·Bean Validation은 컨트롤러에, 고유한 OpenAPI operationId와 응답 설명은 ApiDocs에 둔다.
- 컨트롤러는 서비스를 호출하고 상태 코드, 헤더, 응답 본문을 구성한다. 데이터 접근은 서비스나 공용 매니저를 거친다.
- 응답 형식은 각 API의 계약을 따른다. ETF 등록은 `201`과 `Location` 헤더, 가격 수집 시작은 `202`와 실행 정보, 비활성화·로그아웃은 `204`를 반환한다. 실시간 차트는 `text/event-stream`으로 전송한다.
- 업무 예외는 HTTP 상태와 오류 코드로 변환한다. 프론트가 사용하는 오류 필드와 SSE 이벤트 이름도 API 계약에 포함한다.

## 이름과 DTO

| 대상 | 예시 |
|---|---|
| 인증 컨트롤러·서비스 | `V1AuEtfsController`, `V1AuEtfsService` |
| 공개 컨트롤러 | `V1NaAuthController` |
| 요청 DTO | `ReqEtfsPostIndex`, `ReqEtfsPatchPathDisplayInfo` |
| 응답 DTO | `ResEtfsGetIndex`, 여러 ETF 변경 응답이 공유하는 `ResEtf` |
| API 메서드 | 목록 `getIndex`, 단건 조회 `getDetail`, 경로 변수 수정 `putPath` |
| 데이터 접근 | `EtfPriceDao`, `JpaEtfPriceDao`, `EtfPriceJpaRepository` |

- 기능 패키지는 `etfs`, `etf_categories`처럼 리소스 이름을 따른다. 컨트롤러와 API 전용 서비스의 대응 메서드는 HTTP 동사와 하위 경로로 이름을 정한다. 공용 매니저·DAO의 메서드는 수행하는 업무를 이름에 담는다.
- HTTP 요청·응답에는 Java record를 사용한다. 요청 형식은 Bean Validation으로 검증하고, 중복 티커나 비활성 카테고리처럼 DB 확인이 필요한 조건은 서비스에서 검증한다.
- 엔티티를 응답에 담을 때는 DTO의 `from(...)`에서 필드를 옮긴다. 여러 조회 결과의 조합이나 등락률 계산은 서비스에서 수행한다. 차트 이벤트와 캔들처럼 조회와 스트리밍이 공유하는 모델은 `common.model`에 둔다.

## JPA와 데이터 접근

- 일반 요청은 `Controller → Service → Dao → JpaRepository` 순서로 흐른다. DAO는 조회·저장 동작을 제공하고, Spring Data 메서드 이름과 SQL은 구현 내부에 둔다.
- 단건 조회, 존재 확인, 고정 정렬은 Spring Data 메서드 쿼리로 작성한다. 엔티티 기준 조인·집계는 JPQL, PostgreSQL 고유 기능이 필요한 쿼리는 repository의 native query를 사용한다.
- 엔티티의 식별자·고유 제약·컬럼 매핑은 실제 DDL과 일치시킨다. 상태 변경은 `deactivate()` 같은 업무 메서드로 표현한다. 테이블 간 참조는 ID를 우선하고, 지연 연관관계를 사용할 때는 조회 범위와 트랜잭션 안에서의 접근을 확인한다.
- 거래일, 종목, 실행 상태 같은 필터와 정렬은 DAO 계약에 드러낸다. 비중·등락률 등 화면에 필요한 계산과 HTTP 응답 변환은 DAO 밖에서 처리한다.

## 서비스와 트랜잭션

- 한 서비스 메서드는 하나의 업무 흐름을 담당한다. 요청 검증, 기준 데이터 조회, 상태 변경, 응답 변환을 실행 순서대로 작성한다.
- 함께 커밋해야 하는 변경을 서비스의 `@Transactional` 경계로 묶는다. 읽기 전용 작업은 필요한 경우 `@Transactional(readOnly = true)`를 사용한다.
- 외부 시세 요청, 대기, 재시도는 DB 트랜잭션 밖에서 수행한다. ETF 일봉 수집은 실행 생성, 백그라운드 처리, ETF별 가격 저장, 실행 상태 집계를 구분한다. 같은 종목과 거래일을 다시 수집하면 기존 가격을 갱신한다.
- 다른 트랜잭션이나 비동기 실행이 필요한 작업은 별도 Spring 빈을 통해 호출한다. 캐시를 사용하는 조회는 결과에 영향을 주는 조건을 캐시 키에 포함한다.

## 코드와 검증

- Spring 빈은 생성자로 의존성을 주입한다. 엔드포인트와 공개 서비스 메서드에는 요청 조건, 반환값, 호출자가 알아야 하는 실패 조건을 설명한다.
- 메서드 인자와 호출은 읽기 쉬운 단위로 정렬하고, 주석은 거래일 기준, 마감 판정, 재시도 이유 등 코드만으로 드러나기 어려운 판단을 설명한다.
- 테스트 패키지는 운영 코드의 기능 경로를 따른다. 컨트롤러는 HTTP 상태·헤더·JSON 계약을, 서비스는 업무 결과와 저장 경계를, 토스 클라이언트는 모의 응답을 사용해 요청과 변환을 확인한다.
- 전체 백엔드 검증은 루트에서 `./gradlew :backend:build`로 실행한다.
