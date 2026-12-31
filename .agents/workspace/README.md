# Agent Workspace

이 폴더에서 진행 중인 작업과 실행 계획을 관리합니다.
제품 기준과 사용자 안내는 `.etc/docs/`, 수행 결과는 [history](../history/README.md)에서 찾습니다.

## 구성

| 위치 | 역할 |
| --- | --- |
| [current.md](current.md) | active backlog, active plan, latest work history 포인터 |
| [backlog/](backlog/README.md) | 미완료 작업과 우선순위, 완료 항목의 제거 |
| [plans/](plans/README.md) | 접근 방법, 단계와 완료 조건, 계획의 종료 |

## 처음 사용할 때

새 저장소의 [현재 상태](current.md)는 작성 시각이 `초기 상태`이고 세 포인터가 모두 `없음`입니다. 첫 작업으로 포인터가 생기면 초기 표시를 지우고 해당 값만 갱신합니다. 실제 작업 전에는 계획이나 수행 기록을 만들지 않습니다.

기존 저장소에서는 공통 문서를 갱신해도 `current.md`를 유지합니다. 파일이 없을 때는 진행 중인 작업 목록·승인된 계획·최근 수행 기록이 있는지 먼저 확인합니다. 세 포인터를 확인할 수 있으면 실제 경로 또는 대상이 없다고 확인한 항목의 `없음`으로 복원하고 초기 작성 시각 표시는 제거합니다. 판단이 남은 항목이 있으면 복원을 보류하고 확인된 근거와 미결 항목을 보고합니다. 작업 자료가 전혀 없을 때만 초기본을 사용합니다.

## Current 포인터

1. 각 포인터는 저장소 루트 기준 상대 경로 하나 또는 `없음`만 가집니다.
2. Active backlog는 `.agents/workspace/backlog/`, active plan은 `.agents/workspace/plans/`,
   latest work history는 `.agents/history/work_history/`의 실제 파일을 가리킵니다.
3. 대상의 생성·교체·종료·삭제로 현재 상태가 바뀌면 같은 변경에서 해당 포인터를 갱신합니다. 종료 대상과 무관한 포인터는 유지합니다.
4. Current는 탐색용 상태만 소유하며 작업 목록, 계획 본문이나 수행 로그를 누적하지 않습니다.

## 조회

현재 상태는 `current.md`에서 시작해 지정된 backlog·plan으로 좁혀 읽습니다.
과거 근거가 필요할 때만 latest history 또는 관련 특정 기록을 읽습니다.
각 문서의 형식과 수명은 위 하위 인덱스가 소유합니다.

[전체 문서 구조와 소유권](../../.etc/docs/common/documentation/structure.md#작업-관리)
