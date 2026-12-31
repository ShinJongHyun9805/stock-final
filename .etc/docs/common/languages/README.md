# 언어별 개발원칙

공통 코딩 원칙에 더해 언어로 표현할 수 있는 보장을 적용합니다. 실제 컴파일러와 포맷 설정은 구현 영역에서 확인합니다.

언어별로 호출자가 이름·타입·오류를 어떻게 해석할지 정합니다. 여러 언어가 만나는 경계에서는 제공자가 허용하는 값과 실제 소비자가 받는 결과를 함께 확인합니다. 제품의 업무 의미와 외부 규격은 [소유 계약](../documentation/structure.md#책임을-나누는-기준)을 따르고, 문법과 표준 라이브러리의 사용법 전체를 옮겨 적지 않습니다.

| 분야 | 선택할 때 |
| --- | --- |
| [Java](java/README.md) | 타입과 공개 메서드의 계약을 설계할 때 |
| [Kotlin](kotlin/README.md) | 널 가능성과 Java 경계를 구현할 때 |
| [TypeScript](typescript/README.md) | 앱·서버·프로세스 사이의 타입을 정할 때 |
| [JavaScript](javascript/README.md) | 비동기 이벤트와 모듈 경계를 다룰 때 |
| [Python](python/README.md) | 스크립트나 서비스의 입출력 경계를 구현할 때 |
| [Dart](dart/README.md) | 비동기 데이터와 화면 상태를 연결할 때 |

[공통 인덱스](../README.md)에서 함께 적용할 기준을 확인합니다.

[문서 소유권](../documentation/structure.md#공통)
