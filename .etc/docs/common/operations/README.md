# 공통 운영원칙

운영자, 대상 환경, 변경할 자원, 적용 전 상태와 중지 조건을 먼저 확인합니다. 권한과 외부 영향은 [실행 규칙](../harness/tools.md), 검증은 [운영 프로필](../harness/profiles/operations.md)을 적용합니다.

- 패키징·설치 작업은 [배포본 검증](deployment.md#배포본-검증)에서 시작합니다. 배포를 준비할 때는 [버전 결정](versioning.md)과 [릴리스·배포](deployment.md)를 따릅니다.
- 환경을 구성할 때 [설정과 민감값](configuration.md), 장애가 나면 [관측·백업·복구](recovery.md)를 확인합니다.
- 실제 대상과 변경 가능한 값은 [프로젝트 운영](../documentation/structure.md#프로젝트)과 제품별 지원 조합을 확인합니다.

[상위 안내](../README.md) · [문서 소유권](../documentation/structure.md#공통)
