# 문서 안내

이 안내와 [공통 원칙](common/README.md)은 모든 프로젝트가 같은 내용으로 유지합니다. **기존 저장소에 처음 적용할 때는 복사 전에** 이 경로의 고유한 목록과 승인 기록을 [해당 하위 인덱스](#저장소별-작업-안내)로 옮기고 [원문과 링크를 대조합니다](common/harness/README.md#공통-기준과-제품별-적용).

[공통 정본의 목적](common/README.md#공통-정본을-두는-이유)에서 어떤 판단을 함께 유지하는지 확인합니다. 문서를 고칠 때는 [책임을 나누는 기준](common/documentation/structure.md#책임을-나누는-기준)으로 원문을 정하고, 아래의 실제 경로를 따라갑니다.

## 한눈에 보는 배치

```text
/
├── README.md                         프로젝트 소개와 시작 방법
├── AGENTS.md · CLAUDE.md             에이전트 작업 안내
├── .etc/
│   ├── docs/
│   │   ├── README.md                 전체 문서 구조와 탐색 순서
│   │   ├── common/                   공통 작업·개발·운영 원칙과 문서 작성법
│   │   ├── project/                  프로젝트 목표·용어·구조와 채택한 기준
│   │   │   ├── README.md             프로젝트별 적용 기준과 실제 경로
│   │   │   ├── ssot/README.md        승인 상태와 현행본 위치
│   │   │   ├── ssot/drafts/initial.md 첫 기준을 정리하는 미승인 초안
│   │   │   ├── ssot/ssot.md          최초 승인 후 현행 프로젝트 기준
│   │   │   └── extensions/           프로젝트 전용 상세
│   │   └── products/
│   │       ├── README.md             제품 목록과 계약 경로
│   │       └── <id>/                 제품별 사용자·정책·기능·지원 범위
│   │           └── extensions/       제품별 디자인 명세와 매뉴얼
│   ├── design/<id>/                  제품 시안과 관련 자산
│   └── temporary/                    재생성 가능한 임시 결과
├── .agents/                          작업 상태와 검토·수행 기록
│   └── workspace/current.md          활성 작업 목록·계획과 최근 수행 기록의 위치
└── <workspace>/                      실제 구현 단위
    ├── README.md · .etc/docs/        실행 방법과 세부 설계·계약
    └── <module>/README.md            공개 기능과 사용·검증 방법
```

`<id>`는 제품, `<workspace>`는 구현 단위입니다. 한 제품이 여러 구현 영역을 이용하거나 한 구현 영역이 여러 제품을 담을 수 있습니다. [공통 파일](common/documentation/structure.md#공통)은 모두 함께 가져옵니다. [초기 파일](common/documentation/structure.md#처음에만-제공하는-파일)은 새 저장소에서 한 번만 설치하고 이후에는 각 저장소가 관리합니다. 프로젝트별 상세 문서는 해당 내용을 관리할 때 마련합니다.

## 저장소별 작업 안내

에이전트는 [작업 안내](../../AGENTS.md)에서 시작합니다. 아래 경로는 저장소 루트 기준입니다. 대상의 인덱스에서 승인 상태와 적용 범위를 확인하고 그 인덱스가 지정한 원문과 실제 구현 진입점까지 따라갑니다.

| 확인할 내용 | 먼저 읽을 곳 |
| --- | --- |
| 공통 절차와 개발 원칙 | [공통 기준](common/README.md)에서 작업에 해당하는 분야·언어·기술·환경을 찾습니다. |
| 프로젝트 목표·용어·구조·제약 | [프로젝트 인덱스](project/README.md)에서 채택한 기준을, [SSOT 인덱스](project/ssot/README.md)에서 현행 기준과 승인 상태를 확인합니다. |
| 제품의 동작과 계약 | [제품 목록](products/README.md)에서 대상 제품을 찾고 해당 제품의 정책·기능·인수 조건과 [디자인 명세·시안·매뉴얼](common/documentation/structure.md#디자인과-매뉴얼)을 확인합니다. |
| 구현과 검증 | `<workspace>/README.md`와 `<workspace>/.etc/docs/README.md`에서 실행 전제, 세부 계약과 검증 방법을 찾습니다. |
| 진행 중인 작업과 수행 근거 | [작업 상태와 이력](../../.agents/README.md)에서 필요한 포인터를 따라갑니다. |

저장소 루트가 구현 영역을 겸한다면 [루트 구현 문서 배치](common/documentation/structure.md#구현-영역)를 따릅니다.

기존 `.etc/docs/reference/ssot.md`는 [SSOT 이전 절차](common/documentation/ssot.md#기존-ssot-이전)에 따라 현행 승인본과 첫 초안을 구분해 위의 해당 위치로 옮깁니다. 다른 기준은 기존 인덱스가 지정한 `project_goal.md`, `architecture.md`, `architecture_constraints.md` 등의 경로와 적용 상태를 확인합니다. `.etc/docs/samples/README.md`를 쓰는 저장소에서는 예제와 승인된 제품 계약의 범위를 구분합니다.

문서를 작성할 때는 [표준 문서 작성 방법](common/documentation/README.md#프로젝트-표준-문서-작성-방법)과 [파일별 소유권](common/documentation/structure.md)을 확인합니다. 정본을 옮길 때는 [변경 순서](common/documentation/structure.md#readme와-변경-순서)에 따라 적용 범위와 승인 이력을 보존합니다.
