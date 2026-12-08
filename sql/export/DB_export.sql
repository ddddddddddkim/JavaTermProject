--------------------------------------------------------
--  File created - Tuesday-December-08-2026   
--------------------------------------------------------
--------------------------------------------------------
--  DDL for Sequence EQUIPMENT_SEQ
--------------------------------------------------------

   CREATE SEQUENCE  "CLUB_APP"."EQUIPMENT_SEQ"  MINVALUE 1 MAXVALUE 9999999999999999999999999999 INCREMENT BY 1 START WITH 21 CACHE 20 NOORDER  NOCYCLE  NOKEEP  NOSCALE  GLOBAL ;
--------------------------------------------------------
--  DDL for Sequence MEMBER_SEQ
--------------------------------------------------------

   CREATE SEQUENCE  "CLUB_APP"."MEMBER_SEQ"  MINVALUE 1 MAXVALUE 9999999999999999999999999999 INCREMENT BY 1 START WITH 21 CACHE 20 NOORDER  NOCYCLE  NOKEEP  NOSCALE  GLOBAL ;
--------------------------------------------------------
--  DDL for Sequence RENTAL_SEQ
--------------------------------------------------------

   CREATE SEQUENCE  "CLUB_APP"."RENTAL_SEQ"  MINVALUE 1 MAXVALUE 9999999999999999999999999999 INCREMENT BY 1 START WITH 21 CACHE 20 NOORDER  NOCYCLE  NOKEEP  NOSCALE  GLOBAL ;
--------------------------------------------------------
--  DDL for Table CLUB_MEMBER
--------------------------------------------------------

  CREATE TABLE "CLUB_APP"."CLUB_MEMBER" 
   (	"MEMBER_ID" NUMBER(19,0), 
	"STUDENT_NO" VARCHAR2(20 CHAR), 
	"NAME" VARCHAR2(50 CHAR), 
	"DEPARTMENT" VARCHAR2(80 CHAR), 
	"PHONE" VARCHAR2(20 CHAR)
   ) ;

   COMMENT ON COLUMN "CLUB_APP"."CLUB_MEMBER"."STUDENT_NO" IS '중복을 허용하지 않는 학번';
   COMMENT ON TABLE "CLUB_APP"."CLUB_MEMBER"  IS '동아리 회원';
--------------------------------------------------------
--  DDL for Table EQUIPMENT
--------------------------------------------------------

  CREATE TABLE "CLUB_APP"."EQUIPMENT" 
   (	"EQUIPMENT_ID" NUMBER(19,0), 
	"ASSET_CODE" VARCHAR2(30 CHAR), 
	"NAME" VARCHAR2(100 CHAR), 
	"CATEGORY" VARCHAR2(50 CHAR), 
	"LOCATION" VARCHAR2(100 CHAR), 
	"USABLE" NUMBER(1,0) DEFAULT 1
   ) ;

   COMMENT ON COLUMN "CLUB_APP"."EQUIPMENT"."USABLE" IS '1: 사용 가능, 0: 수리 등 사용 불가';
   COMMENT ON TABLE "CLUB_APP"."EQUIPMENT"  IS '동아리 비품 - 한 행은 실물 한 개';
--------------------------------------------------------
--  DDL for Table RENTAL
--------------------------------------------------------

  CREATE TABLE "CLUB_APP"."RENTAL" 
   (	"RENTAL_ID" NUMBER(19,0), 
	"MEMBER_ID" NUMBER(19,0), 
	"EQUIPMENT_ID" NUMBER(19,0), 
	"RENTED_ON" DATE, 
	"DUE_ON" DATE, 
	"RETURNED_ON" DATE, 
	"NOTE" VARCHAR2(500 CHAR)
   ) ;

   COMMENT ON COLUMN "CLUB_APP"."RENTAL"."RETURNED_ON" IS 'NULL이면 아직 반납되지 않은 대여';
   COMMENT ON TABLE "CLUB_APP"."RENTAL"  IS '비품 대여 및 반납 이력';
REM INSERTING into CLUB_APP.CLUB_MEMBER
SET DEFINE OFF;
Insert into CLUB_APP.CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (1,'20260001','김하늘','컴퓨터공학과','010-0000-1001');
Insert into CLUB_APP.CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (2,'20260002','이도윤','미디어학과','010-0000-1002');
Insert into CLUB_APP.CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (3,'20260003','박서연','경영학과','010-0000-1003');
Insert into CLUB_APP.CLUB_MEMBER (MEMBER_ID,STUDENT_NO,NAME,DEPARTMENT,PHONE) values (4,'20260004','최지우','전자공학과','010-0000-1004');
commit;
REM INSERTING into CLUB_APP.EQUIPMENT
SET DEFINE OFF;
Insert into CLUB_APP.EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (1,'CAM-001','미러리스 카메라','촬영','동아리방 A-1',1);
Insert into CLUB_APP.EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (2,'TRI-001','카메라 삼각대','촬영','동아리방 A-2',1);
Insert into CLUB_APP.EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (3,'MIC-001','무선 마이크','음향','동아리방 B-1',1);
Insert into CLUB_APP.EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (4,'PRJ-001','빔프로젝터','발표','동아리방 C-1',1);
Insert into CLUB_APP.EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (5,'SPK-001','휴대용 스피커','음향','동아리방 B-2',0);
Insert into CLUB_APP.EQUIPMENT (EQUIPMENT_ID,ASSET_CODE,NAME,CATEGORY,LOCATION,USABLE) values (6,'LGT-001','LED 조명','촬영','동아리방 A-3',1);
commit;
REM INSERTING into CLUB_APP.RENTAL
SET DEFINE OFF;
Insert into CLUB_APP.RENTAL (RENTAL_ID,MEMBER_ID,EQUIPMENT_ID,RENTED_ON,DUE_ON,RETURNED_ON,NOTE) values (1,1,1,to_date('06-DEC-26','DD-MON-RR'),to_date('13-DEC-26','DD-MON-RR'),null,'신입생 환영회 촬영');
Insert into CLUB_APP.RENTAL (RENTAL_ID,MEMBER_ID,EQUIPMENT_ID,RENTED_ON,DUE_ON,RETURNED_ON,NOTE) values (2,2,3,to_date('01-DEC-26','DD-MON-RR'),to_date('07-DEC-26','DD-MON-RR'),null,'인터뷰 녹음 · 반납 확인 필요');
Insert into CLUB_APP.RENTAL (RENTAL_ID,MEMBER_ID,EQUIPMENT_ID,RENTED_ON,DUE_ON,RETURNED_ON,NOTE) values (3,3,4,to_date('28-NOV-26','DD-MON-RR'),to_date('05-DEC-26','DD-MON-RR'),to_date('04-DEC-26','DD-MON-RR'),'정기 발표회 사용 완료');
commit;
--------------------------------------------------------
--  DDL for Index IX_RENTAL_EQUIPMENT
--------------------------------------------------------

  CREATE INDEX "CLUB_APP"."IX_RENTAL_EQUIPMENT" ON "CLUB_APP"."RENTAL" ("EQUIPMENT_ID", "RETURNED_ON") 
  ;
--------------------------------------------------------
--  DDL for Index IX_RENTAL_MEMBER
--------------------------------------------------------

  CREATE INDEX "CLUB_APP"."IX_RENTAL_MEMBER" ON "CLUB_APP"."RENTAL" ("MEMBER_ID") 
  ;
--------------------------------------------------------
--  DDL for Index PK_CLUB_MEMBER
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."PK_CLUB_MEMBER" ON "CLUB_APP"."CLUB_MEMBER" ("MEMBER_ID") 
  ;
--------------------------------------------------------
--  DDL for Index PK_EQUIPMENT
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."PK_EQUIPMENT" ON "CLUB_APP"."EQUIPMENT" ("EQUIPMENT_ID") 
  ;
--------------------------------------------------------
--  DDL for Index PK_RENTAL
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."PK_RENTAL" ON "CLUB_APP"."RENTAL" ("RENTAL_ID") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_EQUIPMENT_ASSET_CODE
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."UQ_EQUIPMENT_ASSET_CODE" ON "CLUB_APP"."EQUIPMENT" ("ASSET_CODE") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_MEMBER_STUDENT_NO
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."UQ_MEMBER_STUDENT_NO" ON "CLUB_APP"."CLUB_MEMBER" ("STUDENT_NO") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_RENTAL_ACTIVE_EQUIPMENT
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."UQ_RENTAL_ACTIVE_EQUIPMENT" ON "CLUB_APP"."RENTAL" (CASE  WHEN "RETURNED_ON" IS NULL THEN "EQUIPMENT_ID" ELSE NULL END ) 
  ;
--------------------------------------------------------
--  DDL for Index PK_CLUB_MEMBER
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."PK_CLUB_MEMBER" ON "CLUB_APP"."CLUB_MEMBER" ("MEMBER_ID") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_MEMBER_STUDENT_NO
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."UQ_MEMBER_STUDENT_NO" ON "CLUB_APP"."CLUB_MEMBER" ("STUDENT_NO") 
  ;
--------------------------------------------------------
--  DDL for Index PK_EQUIPMENT
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."PK_EQUIPMENT" ON "CLUB_APP"."EQUIPMENT" ("EQUIPMENT_ID") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_EQUIPMENT_ASSET_CODE
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."UQ_EQUIPMENT_ASSET_CODE" ON "CLUB_APP"."EQUIPMENT" ("ASSET_CODE") 
  ;
--------------------------------------------------------
--  DDL for Index PK_RENTAL
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."PK_RENTAL" ON "CLUB_APP"."RENTAL" ("RENTAL_ID") 
  ;
--------------------------------------------------------
--  DDL for Index IX_RENTAL_MEMBER
--------------------------------------------------------

  CREATE INDEX "CLUB_APP"."IX_RENTAL_MEMBER" ON "CLUB_APP"."RENTAL" ("MEMBER_ID") 
  ;
--------------------------------------------------------
--  DDL for Index IX_RENTAL_EQUIPMENT
--------------------------------------------------------

  CREATE INDEX "CLUB_APP"."IX_RENTAL_EQUIPMENT" ON "CLUB_APP"."RENTAL" ("EQUIPMENT_ID", "RETURNED_ON") 
  ;
--------------------------------------------------------
--  DDL for Index UQ_RENTAL_ACTIVE_EQUIPMENT
--------------------------------------------------------

  CREATE UNIQUE INDEX "CLUB_APP"."UQ_RENTAL_ACTIVE_EQUIPMENT" ON "CLUB_APP"."RENTAL" (CASE  WHEN "RETURNED_ON" IS NULL THEN "EQUIPMENT_ID" ELSE NULL END ) 
  ;
--------------------------------------------------------
--  Constraints for Table CLUB_MEMBER
--------------------------------------------------------

  ALTER TABLE "CLUB_APP"."CLUB_MEMBER" MODIFY ("STUDENT_NO" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."CLUB_MEMBER" MODIFY ("NAME" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."CLUB_MEMBER" MODIFY ("DEPARTMENT" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."CLUB_MEMBER" ADD CONSTRAINT "PK_CLUB_MEMBER" PRIMARY KEY ("MEMBER_ID")
  USING INDEX  ENABLE;
  ALTER TABLE "CLUB_APP"."CLUB_MEMBER" ADD CONSTRAINT "UQ_MEMBER_STUDENT_NO" UNIQUE ("STUDENT_NO")
  USING INDEX  ENABLE;
--------------------------------------------------------
--  Constraints for Table EQUIPMENT
--------------------------------------------------------

  ALTER TABLE "CLUB_APP"."EQUIPMENT" MODIFY ("ASSET_CODE" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."EQUIPMENT" MODIFY ("NAME" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."EQUIPMENT" MODIFY ("CATEGORY" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."EQUIPMENT" MODIFY ("LOCATION" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."EQUIPMENT" MODIFY ("USABLE" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."EQUIPMENT" ADD CONSTRAINT "CK_EQUIPMENT_USABLE" CHECK (USABLE IN (0, 1)) ENABLE;
  ALTER TABLE "CLUB_APP"."EQUIPMENT" ADD CONSTRAINT "PK_EQUIPMENT" PRIMARY KEY ("EQUIPMENT_ID")
  USING INDEX  ENABLE;
  ALTER TABLE "CLUB_APP"."EQUIPMENT" ADD CONSTRAINT "UQ_EQUIPMENT_ASSET_CODE" UNIQUE ("ASSET_CODE")
  USING INDEX  ENABLE;
--------------------------------------------------------
--  Constraints for Table RENTAL
--------------------------------------------------------

  ALTER TABLE "CLUB_APP"."RENTAL" MODIFY ("MEMBER_ID" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."RENTAL" MODIFY ("EQUIPMENT_ID" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."RENTAL" MODIFY ("RENTED_ON" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."RENTAL" MODIFY ("DUE_ON" NOT NULL ENABLE);
  ALTER TABLE "CLUB_APP"."RENTAL" ADD CONSTRAINT "CK_RENTAL_DUE" CHECK (DUE_ON >= RENTED_ON) ENABLE;
  ALTER TABLE "CLUB_APP"."RENTAL" ADD CONSTRAINT "CK_RENTAL_RETURN" CHECK (RETURNED_ON IS NULL OR RETURNED_ON >= RENTED_ON) ENABLE;
  ALTER TABLE "CLUB_APP"."RENTAL" ADD CONSTRAINT "PK_RENTAL" PRIMARY KEY ("RENTAL_ID")
  USING INDEX  ENABLE;
--------------------------------------------------------
--  Ref Constraints for Table RENTAL
--------------------------------------------------------

  ALTER TABLE "CLUB_APP"."RENTAL" ADD CONSTRAINT "FK_RENTAL_MEMBER" FOREIGN KEY ("MEMBER_ID")
	  REFERENCES "CLUB_APP"."CLUB_MEMBER" ("MEMBER_ID") ENABLE;
  ALTER TABLE "CLUB_APP"."RENTAL" ADD CONSTRAINT "FK_RENTAL_EQUIPMENT" FOREIGN KEY ("EQUIPMENT_ID")
	  REFERENCES "CLUB_APP"."EQUIPMENT" ("EQUIPMENT_ID") ENABLE;
