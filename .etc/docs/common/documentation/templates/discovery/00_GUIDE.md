# Product Discovery Pack 에이전트 프롬프트 가이드

이 문서는 discovery pack을 AI 에이전트와 함께 진행할 때 사용하는 프롬프트 예시만 소유합니다.
문서 선택 기준, 진행 순서, 표기 규칙과 기준 문서 이관 규칙은 [README.md](README.md)가 소유합니다.

## 시작 프롬프트

```text
나는 {{PRODUCT_SUMMARY}}를 만들려고 한다.
해결하려는 문제는 {{PROBLEM}}이고 주요 대상은 {{TARGET_USER_OR_CONSUMER}}다.
제공 형태는 {{API_LIBRARY_BATCH_CLI_WEB_APP_ETC}}이며,
현재 알고 있는 핵심 요구사항은 {{CORE_REQUIREMENTS}}다.

먼저 이 discovery pack이 필요한지 판단하고,
필요한 문서만 선택한 이유와 함께 제안해줘.
확신이 없는 부분은 [TBD: 이유]로 표시해줘.
```

## 검증 프롬프트

```text
방금 작성한 {{DOCUMENT_NAME}}을 검토해줘.
- 기존 승인 문서나 함께 작성한 자료와 충돌하는 내용
- 근거가 없거나 적용 여부를 판단하지 않은 항목
- 실패·거부·복구 경로 중 실제로 필요한 누락
- 불필요하게 가정한 사용자 역할, 화면 또는 interface
를 구분하고 수정안을 제시해줘.
```
