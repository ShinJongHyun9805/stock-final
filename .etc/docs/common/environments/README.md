# 실행환경별 원칙

환경의 차이가 사용자 자료와 실행 결과에 영향을 주는 경우 적용합니다.

개발자 계정과 실제 실행 계정, 최초 실행과 재시작, 개발 폴더와 설치 위치의 차이를 다룹니다. 여러 환경을 거치면 각각의 영향을 확인합니다. 예를 들어 Linux 컨테이너의 이미지 구성은 [Docker](../technologies/docker/README.md), 실행 계정과 권한은 [Linux](linux/README.md), 교체 시 자료 보존은 [컨테이너](container/README.md)에서 판단합니다. 실제 경로와 계정 설정은 구현 영역에 둡니다.

| 분야 | 선택할 때 |
| --- | --- |
| [macOS](macos/README.md) | 사용자 앱과 설치 파일을 만들거나 교체할 때 |
| [Linux](linux/README.md) | 서비스와 파일 권한을 구성할 때 |
| [Windows](windows/README.md) | 로컬 경로와 파일 교체를 구현할 때 |
| [컨테이너](container/README.md) | 교체 가능한 프로세스를 운영할 때 |

[공통 인덱스](../README.md)에서 함께 적용할 기준을 확인합니다.

[문서 소유권](../documentation/structure.md#공통)
