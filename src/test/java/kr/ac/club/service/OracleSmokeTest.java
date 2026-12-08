package kr.ac.club.service;

import kr.ac.club.db.Database;
import kr.ac.club.model.Equipment;
import kr.ac.club.model.Member;
import kr.ac.club.model.Rental;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** 명시적으로 설정한 실제 Oracle 연결에서만 실행한다. 기존 샘플 데이터는 변경하지 않는다. */
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_TESTS", matches = "true")
class OracleSmokeTest {
    @Test
    void oracleCrudAndRentalLifecycle() throws Exception {
        Database database = Database.fromEnvironment();
        assertTrue(database.isOracle(), "Oracle 테스트에는 DB_MODE=oracle이 필요합니다.");
        database.initialize();
        ClubService service = new ClubService(database);
        String suffix = Long.toUnsignedString(System.nanoTime(), 36);
        String studentNo = "T" + suffix;
        String assetCode = "TEST-" + suffix;
        long memberId = 0;
        long equipmentId = 0;
        long rentalId = 0;
        try {
            memberId = service.addMember(studentNo, "Oracle 검증회원", "검증학과", "010-0000-0000");
            equipmentId = service.addEquipment(assetCode, "Oracle 검증비품", "검증", "검증 위치", true);
            service.updateMember(memberId, studentNo, "Oracle 수정회원", "컴퓨터공학과", "");
            service.updateEquipment(equipmentId, assetCode, "Oracle 수정비품", "촬영", "검증 위치 2", true);
            Member member = service.members(studentNo).stream().findFirst().orElseThrow();
            Equipment equipment = service.equipment(assetCode).stream().findFirst().orElseThrow();
            assertEquals("Oracle 수정회원", member.name());
            assertEquals("", member.phone(), "Oracle은 빈 문자열을 NULL로 저장하므로 읽을 때 정규화해야 한다.");
            assertEquals("Oracle 수정비품", equipment.name());
            assertThrows(SQLException.class,
                    () -> service.addMember(studentNo, "중복회원", "검증학과", ""));
            rentalId = service.rent(memberId, equipmentId, LocalDate.now().plusDays(7), "Oracle JDBC 검증");
            long finalMemberId = memberId;
            long finalEquipmentId = equipmentId;
            assertThrows(IllegalArgumentException.class,
                    () -> service.rent(finalMemberId, finalEquipmentId, LocalDate.now().plusDays(7), "중복 대여"));
            assertThrows(SQLException.class, () -> service.deleteMember(finalMemberId));
            assertThrows(SQLException.class, () -> service.deleteEquipment(finalEquipmentId));
            service.updateRental(rentalId, LocalDate.now().plusDays(10), "예정일 변경");
            Rental rental = service.rentals(assetCode).stream().findFirst().orElseThrow();
            assertEquals(LocalDate.now().plusDays(10), rental.dueOn());
            assertNull(rental.returnedOn());
            service.returnRental(rentalId);
            assertNotNull(service.rentals(assetCode).get(0).returnedOn());
            assertTrue(service.stats().members() > 0);
            service.deleteRental(rentalId);
            rentalId = 0;
            service.deleteEquipment(equipmentId);
            equipmentId = 0;
            service.deleteMember(memberId);
            memberId = 0;
            assertTrue(service.members(studentNo).isEmpty());
            assertTrue(service.equipment(assetCode).isEmpty());
        } finally {
            // 실패한 검증도 이 테스트가 만든 행만 정리한다. 기존 데이터는 건드리지 않는다.
            if (rentalId != 0) {
                long targetId = rentalId;
                Rental rental = service.rentals(assetCode).stream()
                        .filter(row -> row.id() == targetId).findFirst().orElse(null);
                if (rental != null) {
                    if (rental.returnedOn() == null) service.returnRental(rentalId);
                    service.deleteRental(rentalId);
                }
            }
            if (equipmentId != 0) service.deleteEquipment(equipmentId);
            if (memberId != 0) service.deleteMember(memberId);
        }
    }
}
