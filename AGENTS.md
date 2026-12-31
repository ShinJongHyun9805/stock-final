# 저장소 작업 안내

[작업 하네스](.etc/docs/common/harness/README.md)는 작업 절차를, [개발 기준](.etc/docs/common/development/README.md)은 구현 판단을 정합니다. [전체 문서 안내](.etc/docs/README.md)에서 프로젝트·제품·구현 영역의 문서를 찾고 해당 인덱스에서 승인된 기준과 실제 진입점을 확인합니다.

문서 배치와 변경 권한은 [문서별 소유권](.etc/docs/common/documentation/structure.md), 프로젝트의 현행 기준은 [SSOT 안내](.etc/docs/common/documentation/ssot.md), 분야·언어·기술·환경 선택은 [공통 기준](.etc/docs/common/README.md)에서 찾습니다.

## 작업을 시작할 때

위임받은 세션은 아래 [위임](#위임) 절부터 따릅니다. 조정 세션과 직접 작업하는 세션은 이 문서와 [공통 작업 규칙](.etc/docs/common/harness/rules.md), [사용자와 합의한 개발 작업 방식](.etc/docs/common/harness/development-decisions.md#작업을-맡길-때-기대하는-것)의 첫 절을 읽습니다. 첫 절은 대화·검토·구현의 범위와 보고 방식을 정합니다. 나머지는 맡은 작업에 필요한 절만 읽습니다.

| 하려는 일 | 먼저 확인할 곳 |
| --- | --- |
| 사실 조회, 사용법 설명, 작은 표기 수정 | 해당 내용의 소유 문서나 실제 진입점. 표기를 고친 경우 그 위치에서 뜻과 표시를 확인합니다. |
| 기능·계약·사용자 흐름 설계, 구현 또는 리뷰 | [합의한 작업 방식](.etc/docs/common/harness/development-decisions.md)의 관련 절과 해당 기준 문서. 변경 작업은 [작업 절차](.etc/docs/common/harness/workflow.md), 구현·문서·운영 검토는 [해당 프로필](.etc/docs/common/harness/profiles/README.md)의 관련 기준을 적용합니다. |
| 범위 해석, 기준 충돌 또는 변경 권한 판단 | [판단·중지·보고](.etc/docs/common/harness/agent.md). 외부 작업·권한·Git 작업에는 [도구와 권한](.etc/docs/common/harness/tools.md)을 적용합니다. |
| 검증과 인계 | [완료 기준](.etc/docs/common/harness/eval.md)에서 변경 위험에 맞는 확인을 고릅니다. 다른 에이전트에게 맡길 때는 [위임 실행 계약](.etc/docs/common/harness/delegation.md)에 따라 필요한 기준과 이번 작업의 범위를 함께 전달합니다. |

제품 변경은 [**문서 → 시안 → 코드**](.etc/docs/common/harness/workflow.md#표준-흐름) 순서로 진행합니다. 화면이나 그 사용 흐름이 바뀌면 구현 후 실제 제품에서 대조합니다. 화면과 사용 흐름에 영향이 없을 때만 시안을 생략합니다. 현황 조사를 위해 코드를 먼저 읽을 수 있습니다.

## 위임

저장소의 읽기·조사·변경을 다른 에이전트에게 맡기기 전에 [위임 실행 계약](.etc/docs/common/harness/delegation.md)을 읽습니다. 조정 세션이 적용할 기준과 확인 범위를 지정하고 결과를 검증합니다. 저장소를 다루지 않는 단순 도구 호출에는 이 위임 절차를 적용하지 않습니다. 서브 에이전트는 위의 시작 순서를 반복하지 않고 지시서에서 지정한 자료를 읽습니다. 하위 경로에 적용되는 지침과 상위 지시는 그대로 지킵니다. 위임 계약을 다르게 적용해야 하는 경우에는 [보고 계약](.etc/docs/common/harness/agent.md#보고-계약)에 따라 실행 전에 근거를 알립니다.

## 조건부 로드

- 프로젝트 목적·용어·구조·계약을 판단하면 [저장소별 작업 안내](.etc/docs/README.md#저장소별-작업-안내)에서 해당 책임을 소유한 문서를 확인합니다. 문서를 이동하거나 추가할 때는 [파일별 소유권](.etc/docs/common/documentation/structure.md)을 먼저 대조합니다.
- 작업 하네스를 고칠 때는 [하네스 인덱스](.etc/docs/common/harness/README.md)를 먼저 읽습니다. 요구사항을 구체화하거나 합의한 화면의 상세를 정리할 때는 [요구사항·화면 양식](.etc/docs/common/documentation/templates/discovery/README.md)에서 필요한 항목만 참고합니다.
- 화면과 사용 흐름을 설계하거나 바꾸기 전에 [디자인 인덱스와 시안 위치](.etc/docs/common/documentation/structure.md#디자인과-매뉴얼)에서 해당 범위의 [활성 명세](.etc/docs/common/documentation/lifecycle.md#디자인-명세와-시안)만 찾아 읽고 [화면 설계 기준](.etc/docs/common/domains/ui-ux/README.md)을 적용합니다. 사용자 안내를 다룰 때는 매뉴얼 인덱스가 지정한 [활성 매뉴얼](.etc/docs/common/documentation/templates/manual/README.md)을 읽습니다.
- 검증 명령은 해당 프로젝트와 모듈의 안내에서 확인합니다. 저장소에 `.etc/scripts/README.md`가 있으면 관련 실행 전제와 범위를 대조합니다.
- 문서 작성과 개정에는 [문서 검증](.etc/docs/common/harness/profiles/documentation.md#문서-검증)을 적용합니다. 정본과 상태는 [문서 안내](.etc/docs/common/documentation/lifecycle.md#문서-상태와-변경), 공통 기준의 개정 범위는 [하네스 인덱스](.etc/docs/common/harness/README.md#공통-기준과-제품별-적용)에서 확인합니다.
- 현재 상태나 인계가 필요하면 [작업 상태](.agents/README.md), [워크스페이스 안내](.agents/workspace/README.md), [현재 상태](.agents/workspace/current.md) 순으로 읽습니다. 활성 계획과 backlog는 현재 포인터가 가리키는 것만 읽고 이력은 판단에 필요한 기록으로 좁힙니다. `current.md`가 유실됐다면 [작업 상태 복원](.agents/workspace/README.md#처음-사용할-때)에 필요한 후보를 확인합니다.
- 임시 산출물을 만들 때는 [임시 폴더 사용 규칙](.etc/temporary/README.md)을 확인합니다.

특정 절이 지정되면 그 절을 먼저 읽습니다. 그 밖에 선택한 규칙과 인덱스는 전체를 읽고, 긴 명세는 판단에 필요한 절부터 확장합니다.

## 지시 우선순위

충돌은 다음 순서로 해결합니다.

1. 시스템·개발자·실행 환경 지시
2. 사용자의 현재 명시적 요청
3. 루트 `AGENTS.md`와 적용 범위에 있는 하위 `AGENTS.md`
4. 공통 작업 하네스
5. Freeze 또는 승인 상태인 기준과 그 기준이 소유권을 위임한 승인된 세부 계약
6. 사용자가 승인한 활성 계획과 backlog
7. 그 밖의 작업 기록과 참고 자료

계약의 효력은 승인 상태와 소유 범위로 판단합니다. Draft·Archive와 예시는 각각 초안·이력·참고 자료로 읽습니다. 상위 기준과 세부 계약은 각자 위임된 책임을 소유합니다. 같은 효력의 기준이 충돌하고 현재 요청으로 해소할 수 없으면 [중지 조건](.etc/docs/common/harness/agent.md#중지-조건)을 적용합니다. 현재 요청이 명시적으로 승인한 변경은 해당 범위에서 진행합니다.

## 저장소 경계

- 표준 문서는 작업 이력이나 외부 작업 관리 도구 없이 해석할 수 있게 유지합니다. 현재 상태·backlog·계획·기록은 `.agents/`에서 관리합니다.
- 임시 산출물을 영구 문서의 근거나 링크 대상으로 사용하지 않습니다. 보존할 검증 근거는 작업 기록에 정리합니다.
- 미사용 자산을 제거하기 전에 템플릿·가이드·호환성 유지에 쓰이는지 확인합니다.

## 완료 기준

결과와 검증 범위는 [완료 기준](.etc/docs/common/harness/eval.md)에 따라 보고합니다. [CLAUDE.md](CLAUDE.md)는 `@AGENTS.md`만 불러옵니다. 도구별 설정이나 호환 어댑터에 공통 규칙과 스킬 원문을 복제하지 않습니다.
