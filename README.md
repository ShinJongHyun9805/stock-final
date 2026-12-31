# stock-final
부우우우우-자가 되어보자

## 로컬 DB 연결

프로젝트 루트의 `.env`에 `DB_PASSWORD`를 설정한다. 새로 내려받은 PC에서는 `cp -n .env.example .env`로 양식을 만들고, 이미 사용 중인 PostgreSQL 볼륨이 있으면 해당 DB의 기존 비밀번호를 입력한다. 빈 볼륨에는 이 값이 초기 비밀번호로 설정된다. 기존 볼륨의 비밀번호 변경은 별도 작업이다.

```sh
docker compose up -d --wait postgres
./gradlew :backend:stock-bo-app:bootRun
```

IntelliJ에서 백엔드를 실행할 때는 작업 디렉터리를 프로젝트 루트로 지정하거나 실행 구성에 `DB_PASSWORD`를 설정한다. Compose와 Spring이 같은 파일을 읽으므로 새 비밀번호는 따옴표나 이스케이프가 필요 없는 난수 문자열을 권장한다. 기존 값에 파일 형식의 특수문자가 있다면 실행 환경 변수로 직접 전달한다.

기존 앱 계정은 원래 비밀번호로 로그인한다. 새 로컬 DB에서 `admin` 또는 `user` 계정을 처음 만들려면 `.env`에 해당하는 `STOCK_SEED_ADMIN_PASSWORD` 또는 `STOCK_SEED_USER_PASSWORD`를 설정하고 백엔드를 시작한다. 생성 후 해당 설정을 지워도 계정은 유지된다. 토스 키는 백엔드 실행 환경의 `TOSSINVEST_CLIENT_ID`와 `TOSSINVEST_CLIENT_SECRET`으로 설정한다.

## 미국 대표주 일봉 자동 수집

[감시 명단](.etc/docs/products/stock/README.md)과 토스 설정이 있는 독립 배치 앱에서 사용한다. 기존 DB는 구버전 서버를 중지하고 [공통 배치 이전 SQL](.docs/ddl/batch_job.sql)을 psql -v ON_ERROR_STOP=1로 실행한다. 새 DB는 [통합 스키마](.docs/ddl/stock_schema.sql)를 사용한다.

### 실행 구성

백엔드 공통 설정은 `backend/build.gradle`에 둔다. IntelliJ에서 Gradle을 다시 로드하고 StockApplication은 stock-bo-app, com.tf.stock.batch.BatchApplication은 stock-batch-app의 main 클래스 경로로 실행한다. 작업 디렉터리는 두 앱 모두 저장소 루트다.

- `./gradlew :backend:stock-bo-app:bootRun`은 웹 API와 관리자 설정을 제공한다. 이 프로세스만으로는 예약 수집이 실행되지 않는다.
- `./gradlew :backend:stock-batch-app:bootRun`은 별도 JVM에서 Quartz를 실행한다. [일봉 테이블](backend/stock-batch-app/src/main/resources/sql/watch-daily-price.sql)은 배치 기동 시 준비한다. 서버와 같은 PostgreSQL을 사용하며 루트 .env의 DB_PASSWORD와 배치 프로세스의 토스 환경변수가 필요하다. IntelliJ에서는 com.tf.stock.batch.BatchApplication 실행 구성의 작업 디렉터리를 저장소 루트로 지정한다. 기존 통합 서버가 실행 중이면 먼저 종료한다.
- `stock-core`는 두 앱에 공통인 시세 연동과 잡 정의 조회를 제공한다. 앱끼리 의존하지 않는다.
- 실행 가능한 잡은 코드에 등록한 BatchTask의 고유 코드와 batch_job.job_code로 연결한다. 활성 설정은 기동 시와 15초마다 반영한다. 크론은 Quartz 6필드 기준이고 기존 요일 지정식의 일자 *는 ?로 변환한다. 다음 트리거를 기다리며 이전 예약을 재생하지 않는다.
- 배치 앱 내부 제어는 기본 127.0.0.1 포트 8091의 POST /api/v1/au/batch/handle을 사용한다. BATCH_CONTROL_TOKEN을 설정한 경우에만 Authorization Bearer 인증을 허용한다. `{"batchHandleTask":"reset"}`은 설정을 즉시 다시 읽는다. `{"batchHandleTask":"run","batchName":"WATCH_DAILY_COLLECTION"}`은 활성 잡에 한해 마지막 마감 5분이 지난 거래일까지 일회 수집을 요청한다. 202는 요청 접수이며 실제 결과는 DB에서 확인한다.
- 검증 명령은 `./gradlew :backend:build`이다.

관리자로 로그인한 웹 세션에서 다음 API를 호출한다. 초기값은 N이며 재시작해도 DB 값을 유지한다. 기존 STOCK_WATCH_ENABLED 환경 설정은 더 이상 사용하지 않는다.

- GET /api/v1/batch-jobs/WATCH_DAILY_COLLECTION 으로 상태와 크론을 조회한다.
- PATCH /api/v1/batch-jobs/WATCH_DAILY_COLLECTION/use-yn 에 application/json 본문 `{"useYn":"Y"}` 또는 `{"useYn":"N"}`을 보낸다. Y는 다음 예약부터 허용하고 N은 처리 중인 요청까지 저장한 뒤 다음 요청을 막는다.
- 뉴욕 시간 평일 13시 05분과 16시 05분에 오늘의 정규장 마감 +5분인지 확인한다. 휴장일과 놓친 예약은 건너뛴다. 기동 직후 실행과 시간 단위 자동 재시도는 하지 않는다. 자동 실행은 방금 마감된 미국 거래일의 일봉 1건만 요청하며 과거 누락분을 보충하지 않는다.
- 종목별 한 번, 자동 1봉, 기존 수동 실행 최대 200봉, 응답 후 최소 5초 대기. 호출 제한 시 중단한다. 기존 데이터는 보존한다.

### 대표주 과거 2년 수동 적재

BO 앱에서 관리자 로그인 세션으로 POST /api/v1/au/batch/watch-daily/history 에 JSON 본문 `{"ticker":"NVDA"}`를 보낸다. BO에 토스 인증과 기존 대표주 및 실행 이력 테이블이 필요하다. 배치 프로세스와 내부 제어 토큰은 필요 없다. BO 수동 적재는 WATCH_DAILY_COLLECTION의 use_yn이 N이어도 실행되며 이 설정을 변경하지 않는다.

본문에는 대표주 티커 하나가 필수다. 누락 또는 형식 오류는 400, 202는 BO 백그라운드 접수, 401은 미로그인, 403은 관리자 권한 없음, 409는 토스 설정 누락 또는 중복 요청이다. 최근 미국 정규장 마감 후 5분이 지난 거래일을 기준으로 2년 전 같은 날부터 수집한다. 현재 대표주 명단에 있는 해당 종목만 200봉씩 과거 방향으로 조회하며 일봉 응답마다 최소 30초 대기한다. 배치 설정을 N으로 바꿔도 진행 중인 BO 수동 적재는 계속된다. 같은 기준일의 완료 종목은 상세 이력 메시지 WATCH_HISTORY_2Y로 구분해 재시도에서 제외한다. 미완료 종목은 처음부터 다시 조회하며 기존 가격은 보존한다.

```sql
SELECT * FROM batch_run WHERE batch_type = 'WATCH_DAILY_COLLECTION' ORDER BY batch_run_id DESC LIMIT 5;
SELECT * FROM batch_run_item WHERE batch_run_id = (SELECT max(batch_run_id) FROM batch_run WHERE batch_type = 'WATCH_DAILY_COLLECTION');
SELECT stock_symbol, min(trade_date), max(trade_date), count(*) FROM watch_daily_price GROUP BY stock_symbol;
```
