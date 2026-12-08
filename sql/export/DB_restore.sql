-- DB_restore.sql: SQL Developer Export를 다른 빈 Oracle 스키마에 복원하기 위한 파생본
-- 원본: DB_export.sql (Oracle SQL Developer 26.2.0의 실제 GUI Export 결과)
-- 원본은 수정하지 않았습니다. 아래 변환만 적용했습니다.
-- 1. "CLUB_APP". 및 CLUB_APP. 스키마 접두사 제거: 현재 접속한 스키마로 복원
-- 2. 영문 월명 DEC/NOV 해석을 위한 NLS_DATE_LANGUAGE=AMERICAN 설정
-- 3. Export에 두 번 포함된 동일 CREATE INDEX 문 8개의 두 번째 실행 생략
--    (그대로 재실행하면 ORA-00955가 발생하는 중복이며 최초 정의는 유지)
-- 4. 마지막 COMMIT 추가; SQL 오류 시 즉시 종료하고 미커밋 DML 롤백
-- 사용: 테이블/시퀀스가 없는 전용 스키마에 접속한 뒤 F5로 스크립트 실행
-- 주의: 원본은 CLUB_APP 소유자를 포함하며, 본 파일은 접속 사용자 소유로 생성합니다.
-- 원본 SHA-256: 99e9d03ad5bf0bb0c14c618caa3693d22b589bde16bea48dbaac0d4742b0f2e9

WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK
ALTER SESSION SET NLS_DATE_LANGUAGE='AMERICAN';

--------------------------------------------------------
--  File created - Tuesday-December-08-2026   
--------------------------------------------------------
--------------------------------------------------------
--  DDL for Sequence EQUIPMENT_SEQ
--------------------------------------------------------

   CREATE SEQUENCE  "EQUIPMENT_SEQ"  MINVALUE 1 MAXVALUE 9999999999999999999999999999 INCREMENT BY 1 START WITH 21 CACHE 20 NOORDER  NOCYCLE  NOKEEP  NOSCALE  GLOBAL ;
--------------------------------------------------------
--  DDL for Sequence MEMBER_SEQ
--------------------------------------------------------

   CREATE SEQUENCE  "MEMBER_SEQ"  MINVALUE 1 MAXVALUE 9999999999999999999999999999 INCREMENT BY 1 START WITH 21 CACHE 20 NOORDER  NOCYCLE  NOKEEP  NOSCALE  GLOBAL ;
--------------------------------------------------------
--  DDL for Sequence RENTAL_SEQ
--------------------------------------------------------

   CREATE SEQUENCE  "RENTAL_SEQ"  MINVALUE 1 MAXVALUE 9999999999999999999999999999 INCREMENT BY 1 START WITH 21 CACHE 20 NOORDER  NOCYCLE  NOKEEP  NOSCALE  GLOBAL ;
--------------------------------------------------------
--  DDL for Table CLUB_MEMBER
--------------------------------------------------------

  CREATE TABLE "CLUB_MEMBER" 
   (	"MEMBER_ID" NUMBER(19,0), 
	"STUDENT_NO" VARCHAR2(20 CHAR), 
	"NAME" VARCHAR2(50 CHAR), 
	"DEPARTMENT" VARCHAR2(80 CHAR), 
	"PHONE" VARCHAR2(20 CHAR)
   ) ;

   COMMENT ON COLUMN "CLUB_MEMBER"."STUDENT_NO" IS '중복을 허용하지 않는 학번';
   COMMENT ON TABLE "CLUB_MEMBER"  IS '동아리 회원';
--------------------------------------------------------
--  DDL for Table EQUIPMENT
--------------------------------------------------------

  CREATE TABLE "EQUIPMENT" 
   (	"EQUIPMENT_ID" NUMBER(19,0), 
	"ASSET_CODE" VARCHAR2(30 CHAR), 
	"NAME" VARCHAR2(100 CHAR), 
	"CATEGORY" VARCHAR2(50 CHAR), 
	"LOCATION" VARCHAR2(100 CHAR), 
	"USABLE" NUMBER(1,0) DEFAULT 1
   ) ;

   COMMENT ON COLUMN "EQUIPMENT"."USABLE" IS '1: 사용 가능, 0: 수리 등 사용 불가';
   COMMENT ON TABLE "EQUIPMENT"  IS '동아리 비품 - 한 행은 실물 한 개';
--------------------------------------------------------
--  DDL for Table RENTAL
--------------------------------------------------------

  CREATE TABLE "RENTAL" 
   (	"RENTAL_ID" NUMBER(19,0), 
	"MEMBER_ID" NUMBER(19,0), 
	"EQUIPMENT_ID" NUMBER(19,0), 
	"RENTED_ON" DATE, 
	"DUE_ON" DATE, 
	"RETURNED_ON" DATE, 
	"NOTE" VARCHAR2(500 CHAR)
   ) ;

   COMMENT ON COLUMN "RENTAL"."RETURNED_ON" IS 'NULL이면 아직 반납되지 않은 대여';
   COMMENT ON TABLE "RENTAL"  IS '비품 대여 및 반납 이력';
REM INSERTING into CLUB_MEMBER
SET DEFINE OFF;
Insert into CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (1,'20260001','김하늘','컴퓨터공학과','010-0000-1001');
Insert into CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (2,'20260002','이도윤','미디어학과','010-0000-1002');
Insert into CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (3,'20260003','박서연','경영학과','010-0000-1003');
Insert into CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (4,'20260004','최지우','전자공학과','010-0000-1004');
commit;
REM INSERTING into EQUIPMENT
SET DEFINE OFF;
Insert into EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (1,'CAM-001','미러리스 카메라','촬영','동아리방 A-1',1);
Insert into EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (2,'TRI-001','카메라 삼각대','촬영','동아리방 A-2',1);
Insert into EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (3,'MIC-001','무선 마이크','음향','동아리방 B-1',1);
Insert into EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (4,'PRJ-001','빔프로젝터','발표','동아리방 C-1',1);
Insert into EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (5,'SPK-001','휴대용 스피커','음향','동아리방 B-2',0);
Insert into EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (6,'LGT-001','LED 조명','촬영','동아리방 A-3',1);
commit;
REM INSERTING into RENTAL
SET DEFINE OFF;
Insert into RENTAL (RENTAL_ID,MEMBER_ID,EQUIPMENT_ID,RENTED_ON,DUE_ON,RETURNED_ON,NOTE) values (1,1,1,to_date('06-DEC-26','DD-MON-RR'),to_date('13-DEC-26','DD-MON-RR'),null,'신입생 환영회 촬영');
Insert into RENTAL (RENTAL_ID,MEMBER_ID,EQUIPMENT_ID,RENTED_ON,DUE_ON,RETURNED_ON,NOTE) values (2,2,3,to_date('01-DEC-26','DD-MON-RR'),to_date('07-DEC-26','DD-MON-RR'),null,'인터뷰 녹음 · 반납 확인 필요');
Insert into RENTAL (RENTAL_ID,MEMBER_ID,EQUIPMENT_ID,RENTED_ON,DUE_ON,RETURNED_ON,NOTE) values (3,3,4,to_date('28-NOV-26','DD-MON-RR'),to_date('05-DEC-26','DD-MON-RR'),to_date('04-DEC-26','DD-MON-RR'),'정기 발표회 사용 완료');
commit;
--------------------------------------------------------
--  DDL for Index IX_RENTAL_EQUIPMENT
--------------------------------------------------------

  CREATE INDEX "IX_RENTAL_EQUIPMENT" ON "RENTAL" ("EQUIPMENT_ID", "RETURNED_ON") 
  ;
--------------------------------------------------------
--  DDL for Index IX_RENTAL_MEMBER
--------------------------------------------------------

  CREATE INDEX "IX_RENTAL_MEMBER" ON "RENTAL" ("MEMBER_ID") 
  ;
--------------------------------------------------------
--  DDL for Index PK_CLUB_MEMBER
--------------------------------------------------------

  CREATE UNIQUE INDEX "PK_CLUB_MEMBER" ON "CLUB_MEMBER" ("MEMBER_ID") 
  ;
--------------------------------------------------------
--  DDL for Index PK_EQUIPMENT
--------------------------------------------------------

  CREATE UNIQUE INDEX "PK_EQUIPMENT" ON "EQUIPMENT" ("EQUIPMENT_ID") 
  ;
--------------------------------------------------------
--  DDL for Index PK_RENTAL
--------------------------------------------------------

  CREATE UNIQUE INDEX "PK_RENTAL" ON "RENTAL" ("RENTAL_ID") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_EQUIPMENT_ASSET_CODE
--------------------------------------------------------

  CREATE UNIQUE INDEX "UQ_EQUIPMENT_ASSET_CODE" ON "EQUIPMENT" ("ASSET_CODE") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_MEMBER_STUDENT_NO
--------------------------------------------------------

  CREATE UNIQUE INDEX "UQ_MEMBER_STUDENT_NO" ON "CLUB_MEMBER" ("STUDENT_NO") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_RENTAL_ACTIVE_EQUIPMENT
--------------------------------------------------------

  CREATE UNIQUE INDEX "UQ_RENTAL_ACTIVE_EQUIPMENT" ON "RENTAL" (CASE  WHEN "RETURNED_ON" IS NULL THEN "EQUIPMENT_ID" ELSE NULL END ) 
  ;
--------------------------------------------------------
--  DDL for Index PK_CLUB_MEMBER
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: PK_CLUB_MEMBER
--------------------------------------------------------
--  DDL for Index UQ_MEMBER_STUDENT_NO
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: UQ_MEMBER_STUDENT_NO
--------------------------------------------------------
--  DDL for Index PK_EQUIPMENT
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: PK_EQUIPMENT
--------------------------------------------------------
--  DDL for Index UQ_EQUIPMENT_ASSET_CODE
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: UQ_EQUIPMENT_ASSET_CODE
--------------------------------------------------------
--  DDL for Index PK_RENTAL
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: PK_RENTAL
--------------------------------------------------------
--  DDL for Index IX_RENTAL_MEMBER
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: IX_RENTAL_MEMBER
--------------------------------------------------------
--  DDL for Index IX_RENTAL_EQUIPMENT
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: IX_RENTAL_EQUIPMENT
--------------------------------------------------------
--  DDL for Index UQ_RENTAL_ACTIVE_EQUIPMENT
--------------------------------------------------------

  -- 중복된 동일 인덱스 생성문 생략: UQ_RENTAL_ACTIVE_EQUIPMENT
--------------------------------------------------------
--  Constraints for Table CLUB_MEMBER
--------------------------------------------------------

  ALTER TABLE "CLUB_MEMBER" MODIFY ("STUDENT_NO" NOT NULL ENABLE);
  ALTER TABLE "CLUB_MEMBER" MODIFY ("NAME" NOT NULL ENABLE);
  ALTER TABLE "CLUB_MEMBER" MODIFY ("DEPARTMENT" NOT NULL ENABLE);
  ALTER TABLE "CLUB_MEMBER" ADD CONSTRAINT "PK_CLUB_MEMBER" PRIMARY KEY ("MEMBER_ID")
  USING INDEX  ENABLE;
  ALTER TABLE "CLUB_MEMBER" ADD CONSTRAINT "UQ_MEMBER_STUDENT_NO" UNIQUE ("STUDENT_NO")
  USING INDEX  ENABLE;
--------------------------------------------------------
--  Constraints for Table EQUIPMENT
--------------------------------------------------------

  ALTER TABLE "EQUIPMENT" MODIFY ("ASSET_CODE" NOT NULL ENABLE);
  ALTER TABLE "EQUIPMENT" MODIFY ("NAME" NOT NULL ENABLE);
  ALTER TABLE "EQUIPMENT" MODIFY ("CATEGORY" NOT NULL ENABLE);
  ALTER TABLE "EQUIPMENT" MODIFY ("LOCATION" NOT NULL ENABLE);
  ALTER TABLE "EQUIPMENT" MODIFY ("USABLE" NOT NULL ENABLE);
  ALTER TABLE "EQUIPMENT" ADD CONSTRAINT "CK_EQUIPMENT_USABLE" CHECK (USABLE IN (0, 1)) ENABLE;
  ALTER TABLE "EQUIPMENT" ADD CONSTRAINT "PK_EQUIPMENT" PRIMARY KEY ("EQUIPMENT_ID")
  USING INDEX  ENABLE;
  ALTER TABLE "EQUIPMENT" ADD CONSTRAINT "UQ_EQUIPMENT_ASSET_CODE" UNIQUE ("ASSET_CODE")
  USING INDEX  ENABLE;
--------------------------------------------------------
--  Constraints for Table RENTAL
--------------------------------------------------------

  ALTER TABLE "RENTAL" MODIFY ("MEMBER_ID" NOT NULL ENABLE);
  ALTER TABLE "RENTAL" MODIFY ("EQUIPMENT_ID" NOT NULL ENABLE);
  ALTER TABLE "RENTAL" MODIFY ("RENTED_ON" NOT NULL ENABLE);
  ALTER TABLE "RENTAL" MODIFY ("DUE_ON" NOT NULL ENABLE);
  ALTER TABLE "RENTAL" ADD CONSTRAINT "CK_RENTAL_DUE" CHECK (DUE_ON >= RENTED_ON) ENABLE;
  ALTER TABLE "RENTAL" ADD CONSTRAINT "CK_RENTAL_RETURN" CHECK (RETURNED_ON IS NULL OR RETURNED_ON >= RENTED_ON) ENABLE;
  ALTER TABLE "RENTAL" ADD CONSTRAINT "PK_RENTAL" PRIMARY KEY ("RENTAL_ID")
  USING INDEX  ENABLE;
--------------------------------------------------------
--  Ref Constraints for Table RENTAL
--------------------------------------------------------

  ALTER TABLE "RENTAL" ADD CONSTRAINT "FK_RENTAL_MEMBER" FOREIGN KEY ("MEMBER_ID")
	  REFERENCES "CLUB_MEMBER" ("MEMBER_ID") ENABLE;
  ALTER TABLE "RENTAL" ADD CONSTRAINT "FK_RENTAL_EQUIPMENT" FOREIGN KEY ("EQUIPMENT_ID")
	  REFERENCES "EQUIPMENT" ("EQUIPMENT_ID") ENABLE;

COMMIT;
