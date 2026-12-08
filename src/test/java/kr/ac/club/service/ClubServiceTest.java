package kr.ac.club.service;

import kr.ac.club.db.Database;
import kr.ac.club.model.Equipment;
import kr.ac.club.model.Member;
import kr.ac.club.model.Rental;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises actual JDBC connections against isolated H2 databases in Oracle mode. */
class ClubServiceTest {
    private Database database;
    private ClubService service;

    @BeforeEach
    void initializeDatabase() throws SQLException {
        database = Database.inMemory("test_" + UUID.randomUUID().toString().replace("-", ""));
        database.initialize();
        service = new ClubService(database);
    }

    @Test
    void memberCrudAndSearchPersistAcrossServiceInstances() throws SQLException {
        long initialCount = service.stats().members();
        long id = addMember();
        assertEquals(initialCount + 1, service.stats().members());
        Member created = new ClubService(database).members("20990001").stream()
                .filter(member -> member.id() == id).findFirst().orElseThrow();
        assertEquals("테스트 회원", created.name());
        service.updateMember(id, "20990002", "수정된 회원", "소프트웨어학과", "010-9999-0002");
        Member updated = service.members("수정된 회원").stream()
                .filter(member -> member.id() == id).findFirst().orElseThrow();
        assertEquals("20990002", updated.studentNo());
        assertEquals("소프트웨어학과", updated.department());
        assertEquals("010-9999-0002", updated.phone());
        assertTrue(service.members("20990001").isEmpty());
        service.deleteMember(id);
        assertEquals(initialCount, service.stats().members());
        assertTrue(service.members("수정된 회원").isEmpty());
    }

    @Test
    void equipmentCrudPersistsAllEditableFields() throws SQLException {
        long initialCount = service.stats().equipment();
        long id = addEquipment();
        assertEquals(initialCount + 1, service.stats().equipment());
        service.updateEquipment(id, "TEST-002", "수정된 카메라", "영상 장비", "동아리방 B", false);
        Equipment updated = new ClubService(database).equipment("TEST-002").stream()
                .filter(equipment -> equipment.id() == id).findFirst().orElseThrow();
        assertEquals("수정된 카메라", updated.name());
        assertEquals("영상 장비", updated.category());
        assertEquals("동아리방 B", updated.location());
        assertFalse(updated.usable());
        assertTrue(service.equipment("TEST-001").isEmpty());
        service.deleteEquipment(id);
        assertEquals(initialCount, service.stats().equipment());
        assertTrue(service.equipment("TEST-002").isEmpty());
    }

    @Test
    void duplicateStudentAndAssetNumbersAreRejectedWithoutAddingRows() throws SQLException {
        addMember();
        addEquipment();
        ClubService.Stats before = service.stats();
        assertRejected(this::addMember);
        assertRejected(this::addEquipment);
        assertEquals(before, service.stats());
    }

    @Test
    void rentalCanBeCreatedEditedReturnedAndDeleted() throws SQLException {
        long memberId = addMember();
        long equipmentId = addEquipment();
        long activeBefore = service.stats().activeRentals();
        long rentalId = service.rent(memberId, equipmentId, LocalDate.now().plusDays(3), "촬영 연습");
        Rental created = rental(rentalId);
        assertEquals(memberId, created.memberId());
        assertEquals(equipmentId, created.equipmentId());
        assertEquals("테스트 회원", created.memberName());
        assertEquals("테스트 카메라", created.equipmentName());
        assertNull(created.returnedOn());
        assertEquals(activeBefore + 1, service.stats().activeRentals());
        service.updateRental(rentalId, LocalDate.now().plusDays(7), "반납기한 연장");
        assertEquals(LocalDate.now().plusDays(7), rental(rentalId).dueOn());
        assertEquals("반납기한 연장", rental(rentalId).note());
        service.returnRental(rentalId);
        assertEquals(LocalDate.now(), rental(rentalId).returnedOn());
        assertEquals(activeBefore, service.stats().activeRentals());
        assertRejected(() -> service.returnRental(rentalId));
        service.deleteRental(rentalId);
        assertTrue(service.rentals("").stream().noneMatch(value -> value.id() == rentalId));
    }

    @Test
    void activeRentalCannotBeDeletedOrDuplicated() throws SQLException {
        long memberId = addMember();
        long equipmentId = addEquipment();
        long rentalId = service.rent(memberId, equipmentId, LocalDate.now().plusDays(1), "첫 대여");
        assertRejected(() -> service.deleteRental(rentalId));
        assertRejected(() -> service.rent(memberId, equipmentId, LocalDate.now().plusDays(2), "중복 대여"));
        assertEquals(1, activeRentalsFor(equipmentId));
        assertNull(rental(rentalId).returnedOn());
    }

    @Test
    void returnedEquipmentCanBeRentedAgain() throws SQLException {
        long memberId = addMember();
        long equipmentId = addEquipment();
        long first = service.rent(memberId, equipmentId, LocalDate.now().plusDays(1), "1차");
        service.returnRental(first);
        long second = service.rent(memberId, equipmentId, LocalDate.now().plusDays(2), "2차");
        assertNotEquals(first, second);
        assertNotNull(rental(first).returnedOn());
        assertNull(rental(second).returnedOn());
        assertEquals(1, activeRentalsFor(equipmentId));
    }

    @Test
    void rentalHistoryProtectsMembersAndEquipmentFromDeletion() throws SQLException {
        long memberId = addMember();
        long equipmentId = addEquipment();
        long rentalId = service.rent(memberId, equipmentId, LocalDate.now().plusDays(2), "이력 보존");
        assertRejected(() -> service.deleteMember(memberId));
        assertRejected(() -> service.deleteEquipment(equipmentId));
        service.returnRental(rentalId);
        assertRejected(() -> service.deleteMember(memberId));
        assertRejected(() -> service.deleteEquipment(equipmentId));
        service.deleteRental(rentalId);
        service.deleteMember(memberId);
        service.deleteEquipment(equipmentId);
        assertTrue(service.members("20990001").isEmpty());
        assertTrue(service.equipment("TEST-001").isEmpty());
    }

    @Test
    void unusableEquipmentCannotBeRented() throws SQLException {
        long memberId = addMember();
        long equipmentId = service.addEquipment("REPAIR-001", "수리 중 장비", "카메라", "수리실", false);
        assertRejected(() -> service.rent(memberId, equipmentId, LocalDate.now().plusDays(1), ""));
        assertEquals(0, activeRentalsFor(equipmentId));
    }

    @Test
    void activeEquipmentCannotBeMarkedUnusableAndFailedUpdateDoesNotPartiallySave() throws SQLException {
        long memberId = addMember();
        long equipmentId = addEquipment();
        service.rent(memberId, equipmentId, LocalDate.now().plusDays(1), "");
        assertRejected(() -> service.updateEquipment(equipmentId, "CHANGED-001", "변경 시도", "기타", "다른 위치", false));
        Equipment persisted = service.equipment("TEST-001").stream()
                .filter(value -> value.id() == equipmentId).findFirst().orElseThrow();
        assertTrue(persisted.usable());
        assertEquals("테스트 카메라", persisted.name());
        assertTrue(service.equipment("CHANGED-001").isEmpty());
    }

    @Test
    void invalidMemberRollsBackRentalAndLeavesEquipmentAvailable() throws SQLException {
        long memberId = addMember();
        long equipmentId = addEquipment();
        long before = service.stats().activeRentals();
        assertRejected(() -> service.rent(Long.MAX_VALUE, equipmentId, LocalDate.now().plusDays(2), "실패해야 함"));
        assertEquals(before, service.stats().activeRentals());
        assertEquals(0, activeRentalsFor(equipmentId));
        long rentalId = service.rent(memberId, equipmentId, LocalDate.now().plusDays(2), "롤백 후 정상 대여");
        assertEquals(memberId, rental(rentalId).memberId());
        assertEquals(1, activeRentalsFor(equipmentId));
    }

    @Test
    void requiredValuesAndPastDueDatesAreRejected() throws SQLException {
        assertRejected(() -> service.addMember("", "이름", "학과", "010-9999-0001"));
        assertRejected(() -> service.addMember("20990001", null, "학과", "010-9999-0001"));
        assertRejected(() -> service.addEquipment("", "장비", "분류", "위치", true));
        assertRejected(() -> service.addEquipment("TEST-001", "  ", "분류", "위치", true));
        long memberId = addMember();
        long equipmentId = addEquipment();
        assertRejected(() -> service.rent(memberId, equipmentId, LocalDate.now().minusDays(1), ""));
        assertRejected(() -> service.rent(memberId, equipmentId, null, ""));
        assertEquals(0, activeRentalsFor(equipmentId));
    }

    @Test
    void quotedTextIsStoredAsDataAndSearchDoesNotExecuteSql() throws SQLException {
        String name = "O'Brien 장비 ' OR '1'='1";
        long id = service.addEquipment("QUOTE-001", name, "촬영", "동아리방", true);
        Equipment saved = service.equipment("QUOTE-001").stream()
                .filter(value -> value.id() == id).findFirst().orElseThrow();
        assertEquals(name, saved.name());
        assertTrue(service.members("' OR 1=1 --").isEmpty());
        assertEquals(name, service.equipment("O'Brien").get(0).name());
    }

    @Test
    void twoConcurrentRequestsCannotRentTheSameEquipment() throws Exception {
        long memberId = addMember();
        long equipmentId = addEquipment();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Boolean> attempt = () -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new AssertionError("대여 요청 시작 대기 시간 초과");
                }
                try {
                    new ClubService(database).rent(memberId, equipmentId, LocalDate.now().plusDays(2), "동시 요청");
                    return true;
                } catch (SQLException | IllegalArgumentException expected) {
                    return false;
                }
            };
            Future<Boolean> first = executor.submit(attempt);
            Future<Boolean> second = executor.submit(attempt);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int successes = (first.get(20, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(20, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successes, "동일 비품의 활성 대여는 하나만 허용되어야 합니다.");
            assertEquals(1, activeRentalsFor(equipmentId));
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private long addMember() throws SQLException {
        return service.addMember("20990001", "테스트 회원", "컴퓨터학과", "010-9999-0001");
    }

    private long addEquipment() throws SQLException {
        return service.addEquipment("TEST-001", "테스트 카메라", "촬영 장비", "동아리방 A", true);
    }

    private Rental rental(long id) throws SQLException {
        return service.rentals("").stream().filter(value -> value.id() == id).findFirst().orElseThrow();
    }

    private long activeRentalsFor(long equipmentId) throws SQLException {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM RENTAL WHERE EQUIPMENT_ID = ? AND RETURNED_ON IS NULL")) {
            statement.setLong(1, equipmentId);
            try (ResultSet rows = statement.executeQuery()) {
                assertTrue(rows.next());
                return rows.getLong(1);
            }
        }
    }

    private static void assertRejected(Executable operation) {
        Exception rejected = assertThrows(Exception.class, operation);
        assertTrue(rejected instanceof SQLException || rejected instanceof IllegalArgumentException,
                () -> "업무 규칙 또는 DB 제약 위반이 아닌 예외: " + rejected);
    }
}
