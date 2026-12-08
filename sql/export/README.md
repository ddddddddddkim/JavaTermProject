# SQL Developer 내보내기 파일 위치

**현재 이 폴더에는 SQL Developer로 실제 내보낸 SQL 파일이 없습니다.**
상위 폴더의 `01_schema_oracle.sql`, `02_seed_oracle.sql`은 개발용으로 직접 작성한 SQL이며,
과제에서 요구하는 SQL Developer 내보내기 절차를 대신했다고 표시하면 안 됩니다.

1. SQL Developer에서 프로젝트용 Oracle 사용자로 접속합니다.
2. 최초 구성 시 `01_schema_oracle.sql`, `02_seed_oracle.sql`을 순서대로 F5로 실행합니다.
3. Java 프로젝트를 Oracle 모드로 연결하고 CRUD와 대여·반납을 확인합니다.
4. **도구(Tools) → 데이터베이스 익스포트(Database Export)**를 엽니다. 버전에 따라 메뉴 표현은 다를 수 있습니다.
5. 해당 연결을 선택하고 **DDL 내보내기**, **데이터 내보내기**, 데이터 형식 **INSERT**, 인코딩 **UTF-8**을 설정합니다.
6. `CLUB_MEMBER`, `EQUIPMENT`, `RENTAL` 테이블과 `MEMBER_SEQ`, `EQUIPMENT_SEQ`, `RENTAL_SEQ` 시퀀스를 선택합니다.
   PK·FK·CHECK 제약조건 및 인덱스가 포함되는지도 확인합니다.
7. 내보내기 파일을 이 폴더의 `JavaTermProject_export.sql`로 저장합니다.
8. 새 시험용 스키마에서 재실행해 회원·비품·대여 건수와 제약조건, 다음 시퀀스 값이 기존 PK와 충돌하지 않는지 확인합니다.
   데이터 복원 순서는 회원 → 비품 → 대여입니다. 필요하면 FK 생성은 데이터 INSERT 뒤에 배치합니다.
9. 파일에 계정 비밀번호·접속 문자열·불필요한 실제 개인정보가 없는지 확인하고 Git에 추가합니다.

실제 내보내기를 수행한 뒤 이 문서의 완료 상태와 보고서의 검증 상태를 갱신하세요.
