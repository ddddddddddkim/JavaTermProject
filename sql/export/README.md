# SQL Developer 내보내기와 복원 결과

제출 저장소: **https://github.com/ddddddddddkim/JavaTermProject**

이 폴더에는 SQL Developer **26.2.0 GUI Export**로 실제 생성한 원본과 별도 복원용 파생본이 있습니다.

| 파일 | 용도 |
|---|---|
| `DB_export.sql` | SQL Developer의 실제 내보내기 원본. 생성 내용은 수정하지 않고 보관했습니다. |
| `DB_restore.sql` | 다른 빈 Oracle 스키마에 실행하기 위한 복원용 파생본. 실제 복원을 검증했습니다. |

## 내보낸 내용

- 테이블: `CLUB_MEMBER`, `EQUIPMENT`, `RENTAL`
- 시퀀스: `MEMBER_SEQ`, `EQUIPMENT_SEQ`, `RENTAL_SEQ`
- 기본키·외래키·UNIQUE·CHECK 제약, 인덱스, INSERT 형식의 데이터

실제 생성 결과를 SQL Developer에서 연 화면은 [`docs/screenshots/05_sql_export.png`](../../docs/screenshots/05_sql_export.png)에 보관했습니다. 상세 내보내기 절차는 [SQL Developer 가이드](../../docs/sql-developer-export.md)를 참고합니다.

## 원본과 복원용 파생본의 차이

`DB_restore.sql`에는 다음 조정만 적용했습니다.

1. `CLUB_APP` 스키마 접두사를 제거해 현재 접속한 빈 스키마에 복원합니다.
2. 영문 월명 DEC/NOV를 해석하도록 `NLS_DATE_LANGUAGE=AMERICAN`을 설정합니다.
3. 원본에서 동일하게 두 번 출력된 인덱스 생성문 8개의 두 번째 실행을 생략합니다.
4. SQL 오류 시 중단과 마지막 COMMIT을 추가합니다.

원본 해시와 변환 내용은 `DB_restore.sql` 헤더에 기록되어 있습니다. `DB_export.sql` 자체는 변경하지 않았습니다.

## 복원 검증

Oracle AI Database 26ai Free의 별도 빈 `CLUB_RESTORE` 스키마에 복원용 SQL을 실행했습니다.

- 회원 **4행**, 비품 **6행**, 대여 **3행**과 날짜 값 확인
- 제약조건 **22개 ENABLED**, 인덱스 **8개 VALID** 확인
- 세 시퀀스의 다음 값 **21**이 각 최대 ID **4 / 6 / 3**보다 큼을 확인
- 복원된 스키마에서 실제 JDBC CRUD·대여·반납 테스트 **1개 통과**

재실행할 때는 테이블·시퀀스가 없는 전용 스키마에 접속하고 `DB_restore.sql`을 F5로 실행합니다. 기존 운영 데이터를 가진 스키마에 반복 실행하지 않습니다. 상위 폴더의 `01_schema_oracle.sql`, `02_seed_oracle.sql`은 직접 작성한 초기화 스크립트이며 이 내보내기 원본과 구분합니다.
