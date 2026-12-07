# stock-final
부우우우우-자가 되어보자

## 로컬 DB 연결

프로젝트 루트의 `.env`에 `DB_PASSWORD`를 설정한다. 새로 내려받은 PC에서는 `cp -n .env.example .env`로 양식을 만들고, 이미 사용 중인 PostgreSQL 볼륨이 있으면 해당 DB의 기존 비밀번호를 입력한다. 빈 볼륨에는 이 값이 초기 비밀번호로 설정된다. 기존 볼륨의 비밀번호 변경은 별도 작업이다.

```sh
docker compose up -d --wait postgres
./gradlew :backend:bootRun
```

IntelliJ에서 백엔드를 실행할 때는 작업 디렉터리를 프로젝트 루트로 지정하거나 실행 구성에 `DB_PASSWORD`를 설정한다. Compose와 Spring이 같은 파일을 읽으므로 새 비밀번호는 따옴표나 이스케이프가 필요 없는 난수 문자열을 권장한다. 기존 값에 파일 형식의 특수문자가 있다면 실행 환경 변수로 직접 전달한다.

기존 앱 계정은 원래 비밀번호로 로그인한다. 새 로컬 DB에서 `admin` 또는 `user` 계정을 처음 만들려면 `.env`에 해당하는 `STOCK_SEED_ADMIN_PASSWORD` 또는 `STOCK_SEED_USER_PASSWORD`를 설정하고 백엔드를 시작한다. 생성 후 해당 설정을 지워도 계정은 유지된다. 토스 키는 백엔드 실행 환경의 `TOSSINVEST_CLIENT_ID`와 `TOSSINVEST_CLIENT_SECRET`으로 설정한다.
