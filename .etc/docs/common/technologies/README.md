# 기술별 개발원칙

채택한 기술의 동작이 업무 경계에 영향을 주는 지점을 확인합니다. 실제 사용 버전은 각 프로젝트의 선언을 따릅니다.

여러 프로젝트가 같은 기술을 쓸 때 공통으로 놓치기 쉬운 동작과 확인 지점을 다룹니다. 적용할 기능과 지원 범위는 [프로젝트와 제품](../documentation/structure.md#책임을-나누는-기준)에서 찾습니다. 도구 버전에 따라 설정이나 기본 동작이 달라지면 해당 구현 영역이 실제 선언과 결과를 대조합니다. 다른 제품의 설정값을 그대로 적용하지 않습니다.

| 분야 | 선택할 때 |
| --- | --- |
| [Spring](spring/README.md) | 빈 구성과 요청 처리를 조립할 때 |
| [Gradle](gradle/README.md) | 모듈 의존과 공개 빌드 결과를 바꿀 때 |
| [React](react/README.md) | 상태와 컴포넌트를 나눌 때 |
| [Electron](electron/README.md) | 렌더러가 기기 권한을 사용하거나 앱을 패키징·배포할 때 |
| [pnpm](pnpm/README.md) | 패키지 소비와 설치 결과를 바꿀 때 |
| [PostgreSQL](postgresql/README.md) | 제약·잠금·스키마를 다룰 때 |
| [Docker](docker/README.md) | 이미지를 조립하고 이전할 때 |
| [Flutter](flutter/README.md) | 위젯과 장치 기능을 연결할 때 |

[공통 인덱스](../README.md)에서 함께 적용할 기준을 확인합니다.

[문서 소유권](../documentation/structure.md#공통)
