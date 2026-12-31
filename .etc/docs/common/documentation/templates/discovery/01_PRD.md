# 01. 제품 요구사항 정의

> 적용 조건: 해결할 문제, 범위 또는 성공 기준을 합의해야 할 때 작성합니다.
> 이 문서는 discovery 입력이며, 승인된 최종 기준은 프로젝트나 제품의 해당 소유 문서에 반영합니다.

## 문서 정보

| 항목 | 내용 |
|------|------|
| 제품 또는 프로젝트 | {{PRODUCT_OR_PROJECT_NAME}} |
| 요구사항 검토 상태 | {{DRAFT_OR_REVIEW_OR_APPROVED}} |
| 작성일 | {{YYYY-MM-DD}} |
| 작성자 | {{AUTHOR}} |
| 의사결정자 | {{DECISION_OWNER}} |

## 1. 배경과 문제

### 1.1 배경

{{BACKGROUND_AND_CONTEXT}}

### 1.2 해결할 문제

{{PROBLEM_STATEMENT}}

### 1.3 문제의 근거

| 근거 | 출처 | 확인된 사실 | 한계 또는 신뢰도 |
|------|------|-------------|------------------|
| {{EVIDENCE}} | {{SOURCE}} | {{OBSERVATION}} | {{LIMITATION}} |

## 2. 목표와 성공 기준

| 목표 | 측정 방법 | 현재 기준 | 목표값 | 확인 시점 |
|------|-----------|-----------|--------|-----------|
| {{OBJECTIVE}} | {{MEASUREMENT}} | {{BASELINE_OR_UNKNOWN}} | {{TARGET}} | {{CHECKPOINT}} |

<!-- 정량화할 수 없는 목표는 검증 가능한 정성 기준과 승인 주체를 작성합니다. -->

## 3. 대상과 사용 맥락

사람 사용자뿐 아니라 호출 시스템, 운영 주체 또는 개발자도 실제 소비자라면 포함합니다.
세부 사용자 유형이 제품 결정에 영향을 줄 때만 `02_PERSONA.md`를 추가합니다.

| 대상 | 해결하려는 일 | 사용 또는 호출 맥락 | 핵심 제약 |
|------|---------------|---------------------|-----------|
| {{USER_OR_CONSUMER}} | {{JOB_TO_BE_DONE}} | {{USAGE_CONTEXT}} | {{CONSTRAINT}} |

## 4. 범위

### 4.1 포함 범위

- {{IN_SCOPE_ITEM}}

### 4.2 제외 범위

- {{OUT_OF_SCOPE_ITEM_AND_REASON}}

### 4.3 전제와 의존성

| 구분 | 내용 | 검증 또는 대응 |
|------|------|----------------|
| 전제 | {{ASSUMPTION}} | {{VALIDATION_PLAN}} |
| 의존성 | {{DEPENDENCY}} | {{OWNER_OR_FALLBACK}} |

## 5. 요구사항

추적이 필요한 항목에만 ID를 부여합니다.
MoSCoW는 예시이며 프로젝트가 이미 사용하는 우선순위 기준이 있다면 그 기준을 따릅니다.
행 개수는 고정하지 않습니다.

| ID | 요구사항 | 우선순위 | 수용 기준 | 근거 |
|----|----------|----------|-----------|------|
| REQ-001 | {{REQUIREMENT}} | {{PRIORITY}} | {{ACCEPTANCE_CRITERIA}} | {{RATIONALE_OR_SOURCE}} |

## 6. 비기능 요구사항

실제 위험과 운영 환경에 적용되는 범주만 작성합니다.
적용되는 범주만 남깁니다.

| 범주 | 요구사항 또는 목표 | 측정·검증 방법 | 관련 요구사항 |
|------|-------------------|----------------|-----------------|
| 성능 | {{PERFORMANCE_REQUIREMENT_OR_NA}} | {{VERIFICATION}} | {{REQ_IDS_OR_NA}} |
| 보안·개인정보 | {{SECURITY_REQUIREMENT_OR_NA}} | {{VERIFICATION}} | {{REQ_IDS_OR_NA}} |
| 가용성·복구 | {{AVAILABILITY_REQUIREMENT_OR_NA}} | {{VERIFICATION}} | {{REQ_IDS_OR_NA}} |
| 호환성·접근성 | {{COMPATIBILITY_REQUIREMENT_OR_NA}} | {{VERIFICATION}} | {{REQ_IDS_OR_NA}} |
| 운영·관측성 | {{OPERABILITY_REQUIREMENT_OR_NA}} | {{VERIFICATION}} | {{REQ_IDS_OR_NA}} |

## 7. 전달 표면과 기술 제약

웹 화면, 모바일 앱, API, 배치, 라이브러리 등 실제 전달 표면만 작성합니다.

| 전달 표면 또는 구성요소 | 책임 | 외부 계약 | 제약 |
|-------------------------|------|-----------|------|
| {{SURFACE_OR_COMPONENT}} | {{RESPONSIBILITY}} | {{EXTERNAL_CONTRACT_OR_NA}} | {{CONSTRAINT}} |

## 8. 위험과 대응

| 위험 | 영향 | 가능성 | 대응 또는 확인 계획 | 담당 |
|------|------|--------|---------------------|------|
| {{RISK}} | {{IMPACT}} | {{LIKELIHOOD}} | {{MITIGATION_OR_VALIDATION}} | {{OWNER}} |

## 9. 용어

| 용어 | 정의 | 비고 |
|------|------|------|
| {{TERM}} | {{DEFINITION}} | {{NOTE}} |

## 10. 미결 사항

| ID | 질문 또는 결정 | 선택지·영향 | 담당 | 목표일 | 상태 |
|----|---------------|-------------|------|--------|------|
| OPEN-001 | {{QUESTION_OR_DECISION}} | {{OPTIONS_AND_IMPACT}} | {{OWNER}} | {{YYYY-MM-DD}} | {{STATUS}} |

## 11. 승인

| 역할 | 이름 | 결정 | 날짜 | 비고 |
|------|------|------|------|------|
| {{APPROVER_ROLE}} | {{APPROVER_NAME}} | {{APPROVED_OR_REJECTED}} | {{YYYY-MM-DD}} | {{NOTE}} |
