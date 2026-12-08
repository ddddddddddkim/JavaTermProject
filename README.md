# DB · 동아리 비품 대여 관리 시스템

Java Swing과 JDBC로 구현한 기말 프로젝트입니다. 회원과 비품의 등록·조회·수정·삭제, 비품 대여·반납과 대여 이력 관리를 제공합니다.

- **작성자:** 인공지능소프트웨어 1학년 김동현 · 2601110282
- **과목:** JDBC Programming을 활용한 프로젝트 · **담당교수:** 민경주
- **저장소:** https://github.com/ddddddddddkim/DB
- **제출 기한:** 2026년 12월 10일 23:59 이전, 한국 시간

> 과제 안내의 저장소 지정명은 `JavaTermProject`입니다. 이 저장소는 작성자의 별도 요청에 따라 `DB`라는 이름을 사용합니다. 제출 시 저장소 이름 조건 충족 여부를 확인해야 합니다.

## 빠른 실행

**JDK 17 이상**과 **Maven 3.9 이상**을 설치합니다. Java Swing 화면을 표시할 수 있는 Windows, macOS 또는 Linux 데스크톱 환경이 필요합니다.

```bash
git clone https://github.com/ddddddddddkim/DB.git
cd DB
mvn clean verify
java -Dfile.encoding=UTF-8 -jar target/DB-1.0.0.jar
```

Windows에서는 `run.bat`, macOS·Linux에서는 `./run.sh`로도 실행할 수 있습니다. 실행 스크립트는 배포용 `DB.jar`가 있으면 먼저 사용하고, 없으면 `target/DB-1.0.0.jar`를 사용합니다. 아직 빌드되지 않았다면 Maven으로 빌드합니다.

기본값은 **H2 파일 DB**입니다. 별도 DB 서버 없이 최초 실행 시 테이블과 시연용 데이터를 생성하며, 변경 사항은 실행 디렉터리의 `data/club.mv.db`에 저장됩니다. 샘플 데이터의 이름과 연락처는 시연용입니다.

화면 없이 DB 연결만 확인하려면 다음 명령을 사용합니다.

```bash
java -jar target/DB-1.0.0.jar --check-db
```

## 기능

| 화면 | 제공 기능 |
|---|---|
| 비품 관리 | 비품 검색, 등록, 수정, 삭제, 자산번호·분류·보관 위치·사용 가능 여부 관리 |
| 회원 관리 | 회원 검색, 등록, 수정, 삭제, 학번·학과·연락처 관리 |
| 대여 관리 | 회원·비품 선택 대여, 반납, 반납예정일·메모 수정, 반납 완료 이력 삭제 |
| 현황 | 회원 수, 비품 수, 대여 중 건수, 연체 건수 표시 |

같은 비품을 동시에 두 번 대여하거나, 사용 불가 비품을 대여할 수 없습니다. 대여 중인 비품은 사용 불가로 전환할 수 없으며, 대여 이력이 있는 회원·비품은 먼저 관련 이력을 정리해야 삭제할 수 있습니다. 대여 중 이력은 바로 삭제할 수 없고 반납 처리가 먼저 필요합니다.

## DB 설계

![회원·비품·대여 E-R Diagram](docs/erd.svg)

`CLUB_MEMBER`와 `EQUIPMENT`는 각각 `RENTAL`과 1:N 관계입니다. 한 대여 기록에는 반드시 회원 한 명과 비품 한 개가 연결됩니다. 회원과 비품의 N:M 관계를 대여 기록 테이블로 해소했습니다.

| 테이블 | 기본키 | 주요 속성·제약 |
|---|---|---|
| `CLUB_MEMBER` | `MEMBER_ID` | `STUDENT_NO` UNIQUE, 이름, 학과, 연락처 |
| `EQUIPMENT` | `EQUIPMENT_ID` | `ASSET_CODE` UNIQUE, 비품명, 분류, 위치, `USABLE` 0/1 |
| `RENTAL` | `RENTAL_ID` | 회원·비품 FK, 대여일, 반납예정일, 실제 반납일, 메모 |

기본키는 `MEMBER_SEQ`, `EQUIPMENT_SEQ`, `RENTAL_SEQ`에서 발급합니다. 반납예정일과 실제 반납일은 대여일보다 빠를 수 없습니다. 외래키는 대여 이력이 남아 있는 부모 행의 삭제를 제한합니다.

## Oracle로 실행

H2 데모 실행과 Oracle 서버 실행은 별개의 모드입니다. Oracle 19c 이상용 스크립트를 포함하며, 실제 연동은 **Oracle AI Database 26ai Free 23.26.4.0.0**에서 검증했습니다. 자세한 범위는 [검증 기록](docs/verification.md)을 참고하세요.

1. Oracle에 프로젝트용 사용자/스키마를 준비하고 SQL Developer로 연결합니다.
2. 새 스키마에서 [`sql/01_schema_oracle.sql`](sql/01_schema_oracle.sql)을 **스크립트 실행(F5)** 합니다.
3. [`sql/02_seed_oracle.sql`](sql/02_seed_oracle.sql)을 실행해 시연용 데이터를 넣습니다.
4. 아래 환경변수를 설정하고 애플리케이션을 실행합니다. URL의 호스트·포트·서비스명과 사용자명은 본인 환경에 맞게 변경합니다.

```bash
export DB_MODE=oracle
export DB_URL='jdbc:oracle:thin:@//localhost:1521/XEPDB1'
export DB_USER='club_app'
read -rsp 'Oracle 비밀번호: ' DB_PASSWORD
export DB_PASSWORD
java -jar target/DB-1.0.0.jar --check-db
java -jar target/DB-1.0.0.jar
```

Windows PowerShell에서는 `$env:DB_MODE = 'oracle'` 형식으로 환경변수를 설정합니다. 비밀번호는 본인 실행 환경에서만 설정하며 저장소에 올리지 않습니다.

| 환경변수 | H2 기본값 | Oracle 모드 |
|---|---|---|
| `DB_MODE` | `h2` | `oracle` |
| `DB_URL` | `jdbc:h2:./data/club;MODE=Oracle;DATABASE_TO_UPPER=TRUE` | 필수 |
| `DB_USER` | `sa` | 필수 |
| `DB_PASSWORD` | 빈 문자열 | 필수 |

`.env.example`은 설정 예시이며 자동으로 읽히지 않습니다. 애플리케이션은 **프로세스 환경변수**를 읽습니다. Oracle 모드에서는 테이블을 자동 생성하지 않으므로 SQL 스크립트를 먼저 실행해야 합니다. H2 파일 DB와 Oracle 서버의 데이터는 서로 공유되지 않습니다.

## JDBC 구현

- SQL 입력값을 `PreparedStatement`의 바인딩 파라미터로 전달합니다.
- `Connection`, `PreparedStatement`, `ResultSet`은 `try-with-resources`로 닫습니다.
- 대여 시 비품 행을 `SELECT ... FOR UPDATE`로 잠근 뒤 사용 가능 여부와 기존 대여를 확인합니다. 검사와 INSERT를 하나의 트랜잭션으로 묶어 중복 대여를 방지합니다.
- 오류가 발생한 트랜잭션은 `rollback`, 성공한 트랜잭션은 `commit`합니다.
- 유일성·외래키·날짜 제약을 DB에 두고, 화면과 서비스에서 필수값·길이·날짜를 검증합니다.

## 프로젝트 구조

```text
DB/
├── pom.xml                       Maven 및 JDBC/UI 의존성
├── run.sh / run.bat               실행 스크립트
├── src/main/java/kr/ac/club/
│   ├── Main.java                  실행 진입점
│   ├── db/                        DB 연결·초기화
│   ├── model/                     회원·비품·대여 모델
│   ├── service/                   JDBC CRUD·트랜잭션
│   └── ui/                        Swing 화면
├── src/main/resources/db/         H2 스키마
├── src/test/java/                 자동 검증
├── sql/                          Oracle 생성·샘플 스크립트
│   └── export/                   실제 SQL Developer 원본·복원용 SQL
└── docs/
    ├── 보고서_김동현.pdf           PDF 보고서
    ├── report.html               보고서 원본
    ├── build_report.py           PDF 생성 스크립트
    ├── erd.svg                   E-R Diagram
    ├── screenshots/              실행 화면
    ├── sql-developer-export.md   SQL Developer 내보내기 절차
    └── verification.md           검증 범위와 결과
```

## 테스트와 보고서 재생성

```bash
mvn clean verify
```

기본 JUnit 자동 테스트는 별도 H2 메모리 DB를 사용합니다. H2 테스트 13개와 실제 Oracle 연동 테스트 1개가 통과했습니다. 사용자 실행 데이터와 분리되며, 자세한 검증 범위는 [검증 기록](docs/verification.md)에 정리했습니다. 실행 결과는 `target/surefire-reports/`에서 확인할 수 있습니다. Oracle 테스트는 기본 실행에서 건너뛰며, Oracle 연결 환경변수와 `RUN_ORACLE_TESTS=true`를 설정한 경우에만 실행합니다. 아래 명령은 앞 절의 Oracle 연결 설정을 마친 별도 검증 환경에서 사용합니다.

```bash
RUN_ORACLE_TESTS=true mvn clean verify
```

PDF는 한글 글꼴, Python, Playwright와 Chromium이 있는 환경에서 다시 생성할 수 있습니다.

```bash
python -m pip install playwright
python docs/build_report.py
```

시스템 Chromium이 없으면 `python -m playwright install chromium`을 먼저 실행합니다. `CHROMIUM_PATH`로 브라우저 실행 파일을 지정할 수도 있습니다. 보고서 생성에는 `docs/screenshots/`의 세 애플리케이션 실행 화면과 SQL Developer Export 화면 파일이 필요합니다.

## 제출 체크리스트

- [ ] 저장소 `DB`의 public 공유 및 원격 업로드 확인
- [ ] 과제 지정 저장소명 `JavaTermProject`와 실제 `DB`의 차이 확인
- [x] 표지의 제목·저장소 주소·과목명·담당교수명·학과·학년·학번·성명 확인
- [x] 9쪽 PDF의 E-R Diagram과 주요 실행 화면 확인
- [x] Oracle에서 스키마 생성·데이터 입력·JDBC CRUD 확인
- [x] **SQL Developer 26.2.0의 내보내기 기능**으로 `sql/export/DB_export.sql` 생성
- [x] 원본에서 파생한 `DB_restore.sql`을 빈 Oracle 스키마에 실행해 복원 확인
- [ ] PDF와 내보내기 SQL을 포함해 `★ 기말과제제출 ★`로 커밋·push

직접 작성한 `01_schema_oracle.sql`과 `02_seed_oracle.sql`은 초기화용 파일입니다. 이 파일만으로는 과제의 **SQL Developer SQL Export** 요구를 수행했다고 볼 수 없습니다. 이 프로젝트는 실제 SQL Developer Export 원본인 [`DB_export.sql`](sql/export/DB_export.sql)을 포함합니다. 원본에 있는 계정 접두사와 중복 인덱스 생성문 등을 조정한 [`DB_restore.sql`](sql/export/DB_restore.sql)도 제공하며, 빈 스키마 복원을 검증했습니다. 재현 절차와 두 파일의 차이는 [SQL Developer 가이드](docs/sql-developer-export.md)를 참고하세요.
