# ETF 실시간 잡 정의 삭제

batch_job에서 ETF_REALTIME_COLLECTION 한 행을 삭제했다. 실행 당시의 batch_type을 유지하기 위해 batch_run에 현재 잡 참조용 생성 열 job_code를 추가하고 외래키를 연결했다. 이전 실행 7건과 상세 139건은 기존 테이블에 그대로 남아 있다. 초기 등록 SQL과 신규 DB 구성을 검증했다. 대표주 예약은 N으로 유지했다.
