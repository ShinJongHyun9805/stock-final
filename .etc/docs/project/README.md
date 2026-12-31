# stock 프로젝트 기준

[개인용 차트 자동 작도·알림 시스템의 목표](../../../.docs/목표.md)와 [제품 목록](../products/README.md)에서 목적과 기능 범위를 확인한다. [프로젝트 SSOT](ssot/README.md)는 미확정이다. 강의 해석과 실험 결과의 출처는 [차트 분석 자료](../products/stock/README.md)에 구분해 두었다.

## 구현과 검증

- **웹** — [기존 프론트엔드 규칙](../../../.docs/rules/frontend.md)과 [하위 작업 지침](../../../frontend/AGENTS.md)을 확인한다. Next.js 코드를 작성하기 전에 frontend/node_modules/next/dist/docs/에서 관련 가이드를 읽는다. [패키지와 스크립트](../../../frontend/package.json)를 기준으로 frontend에서 npm run dev, npm run lint, npm run build를 실행한다.
- **자동작도** — frontend에서 `node --test tests/rsi-pivot.test.mjs tests/fibonacci.test.mjs tests/lesson5.test.mjs`로 관련 회귀를 확인한다. 화면을 변경하면 실제 [대시보드](../../../frontend/app/dashboard/page.tsx)에서도 기준점과 표시 가격을 대조한다.
- **서버** — [백엔드 규칙](../../../.docs/rules/backend.md), [Gradle 설정](../../../backend/build.gradle), [Spring 진입점](../../../backend/stock-bo-app/src/main/java/com/tf/stock/StockApplication.java)을 확인한다. 독립 [배치 앱](../../../backend/stock-batch-app/)과 [공통 코드](../../../backend/stock-core/)는 루트에서 `./gradlew :backend:build`로 함께 검증한다.
- **데이터와 실행 환경** — [로컬 DB 및 기동 안내](../../../README.md), [Compose 설정](../../../docker-compose.yml), [DDL 자료](../../../.docs/ddl/)를 참고한다. 설정값과 인증 정보는 문서나 작업 기록에 옮기지 않는다.

[전체 문서 안내](../README.md) · [공통 개발 기준](../common/development/README.md)
