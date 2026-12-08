# SQL Developer 내보내기·복원 가이드

과제는 **SQL Developer의 SQL Export(내보내기) 기능을 사용한 SQL 파일**을 요구합니다. 저장소의 스키마·샘플 스크립트는 개발용 원본이며, 실제 내보내기 결과와 구분합니다.

## 이 저장소에 포함된 결과

- **`sql/export/DB_export.sql`**: SQL Developer **26.2.0 GUI Export**로 실제 생성한 원본입니다. 원본 내용은 수정하지 않았습니다.
- **`sql/export/DB_restore.sql`**: 다른 빈 스키마에 복원하기 위한 파생본입니다. `CLUB_APP` 접두사를 제거하고 영문 월명용 `NLS_DATE_LANGUAGE=AMERICAN`을 설정했습니다. 원본에서 두 번씩 출력된 인덱스 생성문 8개의 두 번째 문만 생략했고, 오류 시 중단과 COMMIT을 추가했습니다.
- **`docs/screenshots/05_sql_export.png`**: SQL Developer에서 내보낸 파일을 연 화면입니다.

복원용 파일은 빈 `CLUB_RESTORE` 계정에서 실제 실행했습니다. 회원 4행·비품 6행·대여 3행, 활성 제약조건 22개, 유효 인덱스 8개와 시퀀스 다음 값 21을 확인했습니다. 이 저장소의 내보내기 결과를 복원할 때는 **빈 스키마에서 `DB_restore.sql`을 F5로 실행**합니다. 원본의 특정 소유자·중복 인덱스문을 그대로 실행하는 경우와 구분합니다.

## 1. 내보낼 DB 준비

1. Oracle 프로젝트 계정으로 SQL Developer에 연결합니다.
2. 아직 테이블이 없다면 `sql/01_schema_oracle.sql`, `sql/02_seed_oracle.sql` 순으로 F5(스크립트 실행)합니다. 기존 테이블이 있는 계정에 생성 스크립트를 반복 실행하지 않습니다.
3. 애플리케이션을 Oracle 모드로 실행해 등록·조회·수정·삭제와 대여·반납을 확인합니다.
4. SQL Developer에서 `CLUB_MEMBER`, `EQUIPMENT`, `RENTAL`의 데이터가 보이는지 확인합니다.

## 2. SQL Developer에서 내보내기

SQL Developer 버전에 따라 메뉴 번역과 화면 순서는 조금 다를 수 있습니다. 일반적으로 **도구(Tools) → 데이터베이스 내보내기(Database Export)** 에서 시작합니다.

1. **Connection/접속**에서 프로젝트 계정을 선택합니다.
2. **Export DDL/DDL 내보내기**와 **Export Data/데이터 내보내기**를 선택합니다.
3. 데이터 형식은 **INSERT**, 인코딩은 **UTF-8**, 출력은 **단일 SQL 파일**로 지정합니다.
4. 테이블 세 개(`CLUB_MEMBER`, `EQUIPMENT`, `RENTAL`)와 시퀀스 세 개(`MEMBER_SEQ`, `EQUIPMENT_SEQ`, `RENTAL_SEQ`)를 포함합니다. 기본키·외래키·UNIQUE·CHECK 제약과 인덱스도 포함합니다.
5. 다른 사용자에게 재배포할 파일이면 스키마명 고정 옵션을 검토합니다. 생성 객체가 특정 계정명에 종속되지 않도록 하는 편이 복원에 유리합니다.
6. 저장 위치를 프로젝트의 **`sql/export/DB_export.sql`**로 정합니다.
7. 마침(Finish)을 눌러 실제 내보내기를 실행합니다. 결과 파일이 0바이트가 아닌지 확인하고 SQL Developer에서 다시 엽니다.

SQL 파일의 헤더만 임의로 만들어 “SQL Developer에서 내보낸 파일”처럼 꾸미지 않습니다. 내보내기를 수행한 파일을 원본 그대로 보관합니다.

## 3. 복원 확인

1. 기존 개발 데이터에 영향을 주지 않는 **별도의 빈 Oracle 스키마**를 준비합니다.
2. 이 저장소의 결과는 `sql/export/DB_restore.sql`을 F5로 실행합니다. 새로 내보낸 파일이라면 스키마 접두사·날짜 언어·중복 객체 정의를 먼저 점검하고, 원본은 보관한 채 필요한 조정본을 별도로 만듭니다. 부모 테이블·부모 데이터가 먼저 준비되어야 외래키 오류를 피할 수 있습니다.
3. 세 테이블의 행 수와 주요 샘플 데이터를 원본 DB와 비교합니다.
4. 시퀀스의 다음 값이 해당 테이블의 최대 ID보다 큰지 확인합니다. 데이터가 있는 상태에서 ID가 중복되지 않아야 합니다.
5. 복원한 스키마에 앱을 연결해 새 회원·비품·대여 등록과 반납을 확인합니다.

오류가 있으면 원인을 수정한 후 다시 내보내고 복원을 반복합니다. 검증한 최종 파일을 제출합니다.

## 4. 제출 커밋

PDF와 실제 내보내기 파일을 최종 확인한 후 실행합니다.

```bash
git add docs/NCS_JAVA_기초_2601110282김동현_기말고사과제.pdf sql/export/DB_export.sql sql/export/DB_restore.sql
git commit -m '★ 기말과제제출 ★'
git push
```

GitHub에서 PDF와 SQL 파일이 보이는지, 저장소가 **Public**인지 확인합니다. 제출 저장소는 과제 안내의 지정명과 같은 `JavaTermProject`입니다.
