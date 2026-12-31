# 05. 화면 상세 계약

> 적용 조건: 화면별 UI, 상태, 입력 또는 외부 interface를 구현·디자인 계약으로 관리해야 할 때 작성합니다.
> 기존 화면 목록 또는 `04_IA.md`를 사용합니다. 동작은 승인된 흐름이나 `03_USE_CASE.md`에서 확인합니다.

<!--
화면이 없거나 별도의 디자인 시스템·계약 문서가 이미 충분하면 이 문서를 생략할 수 있습니다.
모든 화면에 동일한 상태, API 또는 반응형 규칙을 강제하지 않습니다.
-->

## 1. 공통 원칙

| 구분 | 원칙 | 적용 범위 |
|------|------|-----------|
| UI·상호작용 | {{UI_OR_INTERACTION_PRINCIPLE}} | {{APPLICABLE_SCREEN_IDS}} |
| 접근성 | {{ACCESSIBILITY_PRINCIPLE_OR_NA}} | {{APPLICABLE_SCREEN_IDS}} |
| 오류·복구 | {{ERROR_AND_RECOVERY_PRINCIPLE}} | {{APPLICABLE_SCREEN_IDS}} |
| 콘텐츠 | {{CONTENT_PRINCIPLE_OR_NA}} | {{APPLICABLE_SCREEN_IDS}} |

## 2. 공통 패턴

둘 이상의 화면에서 실제로 재사용하는 패턴만 작성합니다.

| ID | 이름 | 계약 | 적용 화면 |
|----|------|------|-----------|
| PAT-001 | {{PATTERN_NAME}} | {{PATTERN_CONTRACT}} | {{SCREEN_IDS}} |

## 3. 화면 상세

아래 블록을 상세 계약이 필요한 화면 수만큼 복제합니다.

### SCR-001. {{SCREEN_NAME}}

#### 3.1 기본 정보

| 항목 | 내용 |
|------|------|
| 목적 | {{SCREEN_PURPOSE}} |
| 접근 주체 | {{ALLOWED_ACTORS}} |
| 진입 조건 | {{ENTRY_CONDITIONS}} |
| 관련 요구사항 | {{REQ_IDS_OR_SOURCE_LOCATION}} |
| 관련 유스케이스 | {{UC_IDS_OR_NA}} |
| 선행·후행 화면 | {{PREVIOUS_AND_NEXT_IDS_OR_NA}} |
| 시안 확인 | {{PREVIEW_PATH_AND_ACTIONS}} |

#### 3.2 구성 요소

| 요소 ID | 요소 | 표시 내용 또는 입력 | 행동 | 표시·활성 조건 |
|---------|------|---------------------|------|----------------|
| E-001-01 | {{ELEMENT_NAME}} | {{CONTENT_OR_INPUT}} | {{ACTION_OR_NA}} | {{VISIBILITY_OR_ENABLED_RULE}} |

#### 3.3 상태

도달 가능한 상태만 작성합니다.
Default, Loading, Empty, Error, Success는 후보이며 모든 화면의 필수 상태가 아닙니다.

| 상태 | 진입 조건 | UI·응답 계약 | 가능한 행동 | 종료 조건 |
|------|-----------|--------------|-------------|-----------|
| {{STATE_NAME}} | {{ENTRY_CONDITION}} | {{UI_OR_RESPONSE_CONTRACT}} | {{AVAILABLE_ACTIONS}} | {{EXIT_CONDITION}} |

#### 3.4 입력과 검증

사용자 또는 외부 입력이 있을 때만 작성합니다.

| 입력 | 필수 여부 | 형식·범위 | 검증 시점 | 실패 시 계약 |
|------|-----------|-----------|-----------|--------------|
| {{INPUT_NAME}} | {{REQUIRED_OR_OPTIONAL}} | {{FORMAT_OR_RANGE}} | {{VALIDATION_TIMING}} | {{FAILURE_CONTRACT}} |

#### 3.5 외부 interface

API, local storage, device capability, event 등 외부 interface가 있을 때만 작성합니다.

| 용도 | interface | 요청·입력 | 성공 계약 | 실패·복구 계약 |
|------|-----------|-----------|-----------|----------------|
| {{PURPOSE}} | {{INTERFACE_NAME_OR_LOCATION}} | {{REQUEST_OR_INPUT}} | {{SUCCESS_CONTRACT}} | {{FAILURE_AND_RECOVERY}} |

#### 3.6 Viewport·device 차이

여러 viewport 또는 device class에서 동작이나 배치가 달라질 때만 작성합니다.
고정된 breakpoint를 템플릿이 선제적으로 정하지 않습니다.

| 조건 | 레이아웃·동작 차이 | 유지해야 할 계약 |
|------|-------------------|------------------|
| {{VIEWPORT_OR_DEVICE_CONDITION}} | {{ADAPTATION}} | {{INVARIANT}} |

#### 3.7 분석·관측

제품 또는 운영 의사결정에 필요한 event만 작성합니다.

| event | 발생 조건 | 속성 | 목적 |
|-------|-----------|------|------|
| {{EVENT_NAME}} | {{TRIGGER}} | {{PROPERTIES}} | {{PURPOSE}} |

## 4. 객체 상태 전이

복잡한 상태 객체를 화면에서 조작할 때만 작성합니다.

| 현재 상태 | 사용자 행동 또는 사건 | 다음 상태 | UI 피드백 | 실패 시 상태 |
|-----------|----------------------|-----------|-----------|--------------|
| {{CURRENT_STATE}} | {{ACTION_OR_EVENT}} | {{NEXT_STATE}} | {{FEEDBACK}} | {{FAILURE_STATE}} |

## 5. 적용 확인

- 요청한 화면의 상세 계약을 확인하고, 여러 화면을 나누어 작성하는 경우에만 남은 범위와 우선순위를 확인
- 도달 가능한 상태와 각 상태의 진입·종료 조건을 확인
- API, storage 또는 device 연동을 화면마다 관성적으로 추가하지 않았는지 확인
- 반응형 차이를 실제 지원 범위와 계약이 있을 때만 작성했는지 확인
- 입력·오류가 있다면 실패 후 복구 행동이 명확한지 확인
- 화면 ID, 요구사항과 유스케이스 연결이 선택한 문서와 일치하는지 확인
