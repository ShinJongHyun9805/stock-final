# 공통 개발원칙

[구현 판단 기준](implementation_quality.md)은 기능을 정의할 때부터 적용합니다. [코딩 규칙](coding_conventions.md)은 언어와 관계없이 적용합니다.

| 작업 | 판단 순서 |
| --- | --- |
| 요구사항과 설계 | [개발의 출발점](implementation_quality.md#개발의-출발점)에서 사용자·목적·완료 결과를 확인하고 [계층 책임](implementation_quality.md#검증-가능성과-계층-책임)으로 판단과 집행을 나눕니다. |
| 모듈 분리와 API | [목적과 경계](implementation_quality.md#목적과-경계)와 [내부 책임](implementation_quality.md#모듈-내부의-책임-배치)에 따라 공개 범위와 소비자 비용을 확인합니다. |
| 데이터·권한 변경 | [분야별 원칙](../domains/README.md)과 [호환성 검증](../harness/profiles/development.md#버전과-저장-데이터-호환성)으로 실패·복구 결과를 결정합니다. |
| 테스트와 검토 | [검증의 역할](implementation_quality.md#검증의-역할), [테스트의 가치](implementation_quality.md#테스트의-가치), [검토 순서](../harness/profiles/development.md#검토-순서)를 적용합니다. |

실제 영역의 명령과 예외는 [프로젝트의 적용 경로](../../README.md#저장소별-작업-안내)에서 찾습니다.

## 저장소 공통 기준

| 확인할 질문 | 기준 |
| --- | --- |
| 책임, 복잡성, 변경 위험과 검증 방법은 어떻게 판단하는가? | [개발 및 구현 판단 기준](implementation_quality.md) |
| 저장 자료나 통신을 바꿀 때 무엇을 검증하는가? | [호환성 검토와 제품 계약](implementation_quality.md#버전과-저장-데이터-호환성) |
| 코드 주석과 영역별 작성 규칙은 무엇인가? | [코딩 규칙](coding_conventions.md) |

공통 기준은 여러 구현에서 같은 판단을 내리는 방법을 설명합니다. [저장소별 적용](../../README.md#저장소별-작업-안내)에서 제품의 보장 범위와 구현 영역의 책임을 확인합니다. 공통 구성 요소를 바꿀 때는 실제 소비자가 쓰는 입력·결과·실패 조건을 양쪽에서 대조합니다.

작업을 실행·위임하고 검증하는 절차는 [작업 하네스](../harness/README.md), 문서의 상태와 변경 기준은 [문서 안내](../documentation/lifecycle.md#문서-상태와-변경)를 따릅니다.

[상위 안내](../README.md) · [문서 소유권](../documentation/structure.md#공통)
