# 검증 기록

실제 수행한 검증과 별도 확인이 필요한 항목을 구분합니다.

## 실행 환경

- Java 소스 호환 기준: Java 17 이상
- H2 2.3.232, Oracle 호환 모드의 독립 메모리 DB
- 실제 Oracle: **Oracle AI Database 26ai Free 23.26.4.0.0**
- Oracle JDBC: ojdbc11 23.6.0.24.10
- 작성한 Oracle 생성 SQL의 대상: Oracle 19c 이상. 실제 실행 검증 버전은 위의 26ai Free입니다.

## 자동 테스트 결과

`RUN_ORACLE_TESTS=true`와 Oracle 연결 환경변수를 설정한 뒤 `mvn clean verify`를 실행했습니다. 결과는 **BUILD SUCCESS**, 테스트 총 **14개 통과 / 실패 0 / 오류 0 / 건너뜀 0**입니다.

| 테스트 클래스 | 실행 수 | 실패 | 오류 | 범위 |
|---|---:|---:|---:|---|
| `ClubServiceTest` | 13 | 0 | 0 | H2에서 CRUD, 유일성, 대여·반납, 참조 보호, 입력 검증, 동시성 |
| `OracleSmokeTest` | 1 | 0 | 0 | 실제 Oracle JDBC에서 회원·비품 CRUD, 대여 생성·수정·반납·삭제, 중복 및 FK 거부 |

H2 테스트에서는 실제 JDBC 연결로 데이터를 저장·조회합니다. 중복 학번·자산번호, 사용 불가 비품의 대여, 대여 중 삭제, 반납 후 재대여, 잘못된 날짜, 따옴표가 포함된 입력, 실패한 요청 후 데이터 유지와 두 요청의 동시 대여 제한을 확인했습니다.

Oracle 테스트는 고유한 식별번호로 검증용 행을 생성하고 자신이 만든 행만 정리합니다. Oracle이 빈 문자열을 NULL로 저장하는 차이도 확인했습니다.

기본 `mvn clean verify`는 H2 테스트만 수행하며 Oracle 테스트는 건너뜁니다. Oracle 검증을 재실행하려면 `DB_MODE=oracle`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `RUN_ORACLE_TESTS=true`를 설정해야 합니다.

## 추가 확인 상태

| 항목 | 상태 | 근거 |
|---|---|---|
| H2 파일 DB 초기화·재실행 | 완료 | 첫 실행 회원 4명 → 검증회원 INSERT → 별도 프로세스 재실행 회원 5명 |
| 주요 Swing 실행 화면 | 완료 | 최종 JAR의 Oracle 모드 창을 네이티브 화면 캡처 |
| SQL Developer 실제 내보내기 | 완료 | SQL Developer 26.2.0 GUI Export 원본 `sql/export/DB_export.sql` |
| 내보내기 SQL 복원 | 완료 | `DB_restore.sql`을 빈 `CLUB_RESTORE` 스키마에 실행 |
| PDF 한글·페이지·이미지 | 완료 | 9쪽 A4 PDF, 한글 텍스트·필수 표지 정보·4개 이미지 확인 |

직접 작성한 Oracle 생성·샘플 SQL과 SQL Developer의 실제 내보내기 결과는 별도 파일로 관리합니다.

## SQL Developer 내보내기와 복원

`DB_export.sql`은 SQL Developer 26.2.0 GUI의 Export 기능으로 생성한 원본이며 수정하지 않고 보관했습니다. `docs/screenshots/05_sql_export.png`는 SQL Developer에서 생성 결과를 열어 확인한 화면입니다.

다른 빈 스키마에서도 실행할 수 있도록 `DB_restore.sql`을 별도로 작성했습니다. `CLUB_APP` 스키마 접두사를 제거하고, 영문 월명 해석을 위해 `NLS_DATE_LANGUAGE=AMERICAN`을 설정했습니다. 원본이 같은 CREATE INDEX 문을 두 번씩 출력하여 중복된 두 번째 문 8개를 생략했으며, 오류 시 중단과 최종 COMMIT을 추가했습니다. 원본 해시와 변환 내용은 파생본의 헤더에 기록했습니다.

복원 후 회원 **4행**, 비품 **6행**, 대여 **3행**을 확인했습니다. 제약조건 **22개 ENABLED**, 인덱스 **8개 VALID**였고, 세 시퀀스의 다음 값 **21**은 각 테이블의 최대 ID **4 / 6 / 3**보다 커서 새 행 등록 시 충돌하지 않습니다. 날짜 값도 원본과 일치했습니다.

복원된 `CLUB_RESTORE` 스키마에 `RUN_ORACLE_TESTS=true mvn -Dtest=OracleSmokeTest test`를 추가 실행해 1개 테스트가 통과했습니다. 원본 스키마 대상 전체 테스트 14개와 별도의 재실행 결과입니다. 패키징한 JAR의 `--check-db`도 복원된 스키마에서 회원 4명·비품 6개·대여 중 2건·연체 1건을 확인했습니다.

H2 파일 영속성은 `/tmp`의 독립 검증 DB로 확인했습니다. 첫 JAR 프로세스에서 회원 4명을 확인한 뒤 별도 JDBC 연결로 검증회원 1명을 추가했고, 새 JAR 프로세스의 회원 수는 5명이었습니다. 재시작 시 저장된 데이터가 유지되고 샘플 초기화가 중복 실행되지 않았습니다.

실행 화면은 실제 Oracle DB에 연결한 Swing 창에서 캡처했습니다. 회원 4행, 비품 6행, 대여 이력 3행이 조회되는지 확인했고, 비품 목록 여섯 행이 모두 보이도록 화면 배치를 조정했습니다. 화면을 재현해 그린 모형 이미지가 아닙니다.

PDF는 최종 HTML에서 Chromium으로 생성하고 pypdf로 9개 A4 페이지·한글 추출·표지 필수 정보·주요 실행 화면 이미지 4개를 확인했습니다. 표지·ERD와 실제 PDF의 실행 화면·검증·내보내기 페이지를 렌더링해 읽고 본문과 꼬리말의 겹침을 점검했습니다.
