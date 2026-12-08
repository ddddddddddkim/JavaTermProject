package kr.ac.club.service;

import kr.ac.club.db.Database;
import kr.ac.club.model.Equipment;
import kr.ac.club.model.Member;
import kr.ac.club.model.Rental;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 화면과 SQL을 분리한 JDBC 서비스. 모든 사용자 입력은 바인드 변수로 전달한다. */
public final class ClubService {
    private final Database database;

    public ClubService(Database database) { this.database = java.util.Objects.requireNonNull(database); }

    public record Stats(long members, long equipment, long activeRentals, long overdueRentals) { }

    public List<Member> members(String query) throws SQLException {
        String search = search(query);
        return read(connection -> {
            List<Member> result = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT MEMBER_ID, STUDENT_NO, NAME, DEPARTMENT, PHONE FROM CLUB_MEMBER "
                            + "WHERE LOWER(STUDENT_NO) LIKE ? ESCAPE '!' OR LOWER(NAME) LIKE ? ESCAPE '!' "
                            + "OR LOWER(DEPARTMENT) LIKE ? ESCAPE '!' OR LOWER(PHONE) LIKE ? ESCAPE '!' "
                            + "ORDER BY MEMBER_ID DESC")) {
                for (int i = 1; i <= 4; i++) statement.setString(i, search);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) result.add(new Member(rows.getLong("MEMBER_ID"),
                            rows.getString("STUDENT_NO"), rows.getString("NAME"),
                            rows.getString("DEPARTMENT"), empty(rows.getString("PHONE"))));
                }
            }
            return result;
        });
    }

    public long addMember(String studentNo, String name, String department, String phone) throws SQLException {
        String student = required(studentNo, "학번", 20);
        String memberName = required(name, "이름", 50);
        String memberDepartment = required(department, "학과", 80);
        String memberPhone = optional(phone, "연락처", 20);
        return transaction(connection -> {
            long id = nextId(connection, "MEMBER_SEQ");
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO CLUB_MEMBER (MEMBER_ID, STUDENT_NO, NAME, DEPARTMENT, PHONE) VALUES (?, ?, ?, ?, ?)")) {
                statement.setLong(1, id);
                statement.setString(2, student);
                statement.setString(3, memberName);
                statement.setString(4, memberDepartment);
                statement.setString(5, memberPhone);
                statement.executeUpdate();
            }
            return id;
        });
    }

    public void updateMember(long id, String studentNo, String name, String department, String phone) throws SQLException {
        positive(id, "회원");
        String student = required(studentNo, "학번", 20);
        String memberName = required(name, "이름", 50);
        String memberDepartment = required(department, "학과", 80);
        String memberPhone = optional(phone, "연락처", 20);
        read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE CLUB_MEMBER SET STUDENT_NO = ?, NAME = ?, DEPARTMENT = ?, PHONE = ? WHERE MEMBER_ID = ?")) {
                statement.setString(1, student);
                statement.setString(2, memberName);
                statement.setString(3, memberDepartment);
                statement.setString(4, memberPhone);
                statement.setLong(5, id);
                requireChanged(statement.executeUpdate(), "회원");
            }
            return null;
        });
    }

    public void deleteMember(long id) throws SQLException {
        positive(id, "회원");
        read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM CLUB_MEMBER WHERE MEMBER_ID = ?")) {
                statement.setLong(1, id);
                requireChanged(statement.executeUpdate(), "회원");
            }
            return null;
        });
    }

    public List<Equipment> equipment(String query) throws SQLException {
        String search = search(query);
        return read(connection -> {
            List<Equipment> result = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT EQUIPMENT_ID, ASSET_CODE, NAME, CATEGORY, LOCATION, USABLE FROM EQUIPMENT "
                            + "WHERE LOWER(ASSET_CODE) LIKE ? ESCAPE '!' OR LOWER(NAME) LIKE ? ESCAPE '!' "
                            + "OR LOWER(CATEGORY) LIKE ? ESCAPE '!' OR LOWER(LOCATION) LIKE ? ESCAPE '!' "
                            + "ORDER BY EQUIPMENT_ID DESC")) {
                for (int i = 1; i <= 4; i++) statement.setString(i, search);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) result.add(new Equipment(rows.getLong("EQUIPMENT_ID"),
                            rows.getString("ASSET_CODE"), rows.getString("NAME"),
                            rows.getString("CATEGORY"), rows.getString("LOCATION"), rows.getInt("USABLE") == 1));
                }
            }
            return result;
        });
    }

    public long addEquipment(String assetCode, String name, String category, String location, boolean usable)
            throws SQLException {
        String code = required(assetCode, "자산번호", 30);
        String equipmentName = required(name, "비품명", 100);
        String equipmentCategory = required(category, "분류", 50);
        String equipmentLocation = required(location, "보관 위치", 100);
        return transaction(connection -> {
            long id = nextId(connection, "EQUIPMENT_SEQ");
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO EQUIPMENT (EQUIPMENT_ID, ASSET_CODE, NAME, CATEGORY, LOCATION, USABLE) "
                            + "VALUES (?, ?, ?, ?, ?, ?)")) {
                statement.setLong(1, id);
                statement.setString(2, code);
                statement.setString(3, equipmentName);
                statement.setString(4, equipmentCategory);
                statement.setString(5, equipmentLocation);
                statement.setInt(6, usable ? 1 : 0);
                statement.executeUpdate();
            }
            return id;
        });
    }

    public void updateEquipment(long id, String assetCode, String name, String category, String location, boolean usable)
            throws SQLException {
        positive(id, "비품");
        String code = required(assetCode, "자산번호", 30);
        String equipmentName = required(name, "비품명", 100);
        String equipmentCategory = required(category, "분류", 50);
        String equipmentLocation = required(location, "보관 위치", 100);
        transaction(connection -> {
            lockEquipment(connection, id);
            if (!usable && hasActiveRental(connection, id)) {
                throw new IllegalArgumentException("대여 중인 비품은 반납 후 사용 불가로 변경할 수 있습니다.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE EQUIPMENT SET ASSET_CODE = ?, NAME = ?, CATEGORY = ?, LOCATION = ?, USABLE = ? "
                            + "WHERE EQUIPMENT_ID = ?")) {
                statement.setString(1, code);
                statement.setString(2, equipmentName);
                statement.setString(3, equipmentCategory);
                statement.setString(4, equipmentLocation);
                statement.setInt(5, usable ? 1 : 0);
                statement.setLong(6, id);
                requireChanged(statement.executeUpdate(), "비품");
            }
            return null;
        });
    }

    public void deleteEquipment(long id) throws SQLException {
        positive(id, "비품");
        transaction(connection -> {
            lockEquipment(connection, id);
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM EQUIPMENT WHERE EQUIPMENT_ID = ?")) {
                statement.setLong(1, id);
                requireChanged(statement.executeUpdate(), "비품");
            }
            return null;
        });
    }

    public List<Rental> rentals(String query) throws SQLException {
        String search = search(query);
        return read(connection -> {
            List<Rental> result = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT R.RENTAL_ID, R.MEMBER_ID, R.EQUIPMENT_ID, M.NAME AS MEMBER_NAME, E.NAME AS EQUIPMENT_NAME, "
                            + "R.RENTED_ON, R.DUE_ON, R.RETURNED_ON, R.NOTE FROM RENTAL R "
                            + "JOIN CLUB_MEMBER M ON M.MEMBER_ID = R.MEMBER_ID "
                            + "JOIN EQUIPMENT E ON E.EQUIPMENT_ID = R.EQUIPMENT_ID "
                            + "WHERE LOWER(M.NAME) LIKE ? ESCAPE '!' OR LOWER(M.STUDENT_NO) LIKE ? ESCAPE '!' "
                            + "OR LOWER(E.NAME) LIKE ? ESCAPE '!' OR LOWER(E.ASSET_CODE) LIKE ? ESCAPE '!' "
                            + "OR LOWER(R.NOTE) LIKE ? ESCAPE '!' ORDER BY R.RENTAL_ID DESC")) {
                for (int i = 1; i <= 5; i++) statement.setString(i, search);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) result.add(new Rental(rows.getLong("RENTAL_ID"), rows.getLong("MEMBER_ID"),
                            rows.getLong("EQUIPMENT_ID"), rows.getString("MEMBER_NAME"), rows.getString("EQUIPMENT_NAME"),
                            rows.getDate("RENTED_ON").toLocalDate(), rows.getDate("DUE_ON").toLocalDate(),
                            date(rows.getDate("RETURNED_ON")), empty(rows.getString("NOTE"))));
                }
            }
            return result;
        });
    }

    public long rent(long memberId, long equipmentId, LocalDate dueOn, String note) throws SQLException {
        positive(memberId, "회원");
        positive(equipmentId, "비품");
        LocalDate today = LocalDate.now();
        validateDue(dueOn, today);
        String rentalNote = optional(note, "메모", 500);
        return transaction(connection -> {
            // 동일 비품의 대여 요청을 행 잠금으로 직렬화한다. 검사와 INSERT는 한 트랜잭션이다.
            if (!lockEquipment(connection, equipmentId)) {
                throw new IllegalArgumentException("사용 불가 상태의 비품은 대여할 수 없습니다.");
            }
            if (hasActiveRental(connection, equipmentId)) {
                throw new IllegalArgumentException("이미 대여 중인 비품입니다. 반납 후 다시 대여해주세요.");
            }
            try (PreparedStatement member = connection.prepareStatement("SELECT MEMBER_ID FROM CLUB_MEMBER WHERE MEMBER_ID = ?")) {
                member.setLong(1, memberId);
                try (ResultSet rows = member.executeQuery()) {
                    if (!rows.next()) throw new IllegalArgumentException("선택한 회원을 찾을 수 없습니다. 목록을 새로고침해주세요.");
                }
            }
            long id = nextId(connection, "RENTAL_SEQ");
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO RENTAL (RENTAL_ID, MEMBER_ID, EQUIPMENT_ID, RENTED_ON, DUE_ON, RETURNED_ON, NOTE) "
                            + "VALUES (?, ?, ?, ?, ?, NULL, ?)")) {
                statement.setLong(1, id);
                statement.setLong(2, memberId);
                statement.setLong(3, equipmentId);
                statement.setDate(4, Date.valueOf(today));
                statement.setDate(5, Date.valueOf(dueOn));
                statement.setString(6, rentalNote);
                statement.executeUpdate();
            }
            return id;
        });
    }

    public void updateRental(long id, LocalDate dueOn, String note) throws SQLException {
        positive(id, "대여 기록");
        String rentalNote = optional(note, "메모", 500);
        transaction(connection -> {
            try (PreparedStatement check = connection.prepareStatement(
                    "SELECT RENTED_ON, RETURNED_ON FROM RENTAL WHERE RENTAL_ID = ? FOR UPDATE")) {
                check.setLong(1, id);
                try (ResultSet rows = check.executeQuery()) {
                    if (!rows.next()) throw new IllegalArgumentException("대여 기록을 찾을 수 없습니다.");
                    if (rows.getDate("RETURNED_ON") != null) {
                        throw new IllegalArgumentException("반납 완료된 기록은 수정할 수 없습니다.");
                    }
                    validateDue(dueOn, rows.getDate("RENTED_ON").toLocalDate());
                }
            }
            try (PreparedStatement statement = connection.prepareStatement("UPDATE RENTAL SET DUE_ON = ?, NOTE = ? WHERE RENTAL_ID = ?")) {
                statement.setDate(1, Date.valueOf(dueOn));
                statement.setString(2, rentalNote);
                statement.setLong(3, id);
                requireChanged(statement.executeUpdate(), "대여 기록");
            }
            return null;
        });
    }

    public void returnRental(long id) throws SQLException {
        positive(id, "대여 기록");
        read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE RENTAL SET RETURNED_ON = ? WHERE RENTAL_ID = ? AND RETURNED_ON IS NULL")) {
                statement.setDate(1, Date.valueOf(LocalDate.now()));
                statement.setLong(2, id);
                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException("이미 반납되었거나 존재하지 않는 대여 기록입니다.");
                }
            }
            return null;
        });
    }

    public void deleteRental(long id) throws SQLException {
        positive(id, "대여 기록");
        read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM RENTAL WHERE RENTAL_ID = ? AND RETURNED_ON IS NOT NULL")) {
                statement.setLong(1, id);
                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException("반납 완료된 기록만 삭제할 수 있습니다. 목록을 확인해주세요.");
                }
            }
            return null;
        });
    }

    public Stats stats() throws SQLException {
        return read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT (SELECT COUNT(*) FROM CLUB_MEMBER) AS MEMBER_COUNT, "
                            + "(SELECT COUNT(*) FROM EQUIPMENT) AS EQUIPMENT_COUNT, "
                            + "(SELECT COUNT(*) FROM RENTAL WHERE RETURNED_ON IS NULL) AS ACTIVE_COUNT, "
                            + "(SELECT COUNT(*) FROM RENTAL WHERE RETURNED_ON IS NULL AND DUE_ON < ?) AS OVERDUE_COUNT "
                            + "FROM DUAL")) {
                statement.setDate(1, Date.valueOf(LocalDate.now()));
                try (ResultSet rows = statement.executeQuery()) {
                    rows.next();
                    return new Stats(rows.getLong("MEMBER_COUNT"), rows.getLong("EQUIPMENT_COUNT"),
                            rows.getLong("ACTIVE_COUNT"), rows.getLong("OVERDUE_COUNT"));
                }
            }
        });
    }

    private static boolean lockEquipment(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT USABLE FROM EQUIPMENT WHERE EQUIPMENT_ID = ? FOR UPDATE")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) throw new IllegalArgumentException("선택한 비품을 찾을 수 없습니다. 목록을 새로고침해주세요.");
                return rows.getInt("USABLE") == 1;
            }
        }
    }

    private static boolean hasActiveRental(Connection connection, long equipmentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM RENTAL WHERE EQUIPMENT_ID = ? AND RETURNED_ON IS NULL")) {
            statement.setLong(1, equipmentId);
            try (ResultSet rows = statement.executeQuery()) { rows.next(); return rows.getLong(1) > 0; }
        }
    }

    private static long nextId(Connection connection, String sequence) throws SQLException {
        // sequence는 호출부에 고정된 세 상수만 사용하며 사용자 입력을 받지 않는다.
        try (PreparedStatement statement = connection.prepareStatement("SELECT " + sequence + ".NEXTVAL FROM DUAL");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private <T> T read(SqlWork<T> work) throws SQLException {
        try (Connection connection = database.connect()) {
            return work.run(connection);
        } catch (SQLException error) { throw friendly(error); }
    }

    private <T> T transaction(SqlWork<T> work) throws SQLException {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException error) {
                try { connection.rollback(); } catch (SQLException rollback) { error.addSuppressed(rollback); }
                throw error;
            }
        } catch (SQLException error) { throw friendly(error); }
    }

    @FunctionalInterface private interface SqlWork<T> { T run(Connection connection) throws SQLException; }

    private static SQLException friendly(SQLException error) {
        int code = error.getErrorCode();
        String state = error.getSQLState();
        String message;
        if (code == 1 || "23505".equals(state)) {
            message = "이미 등록된 학번 또는 자산번호입니다. 다른 값을 입력해주세요.";
        } else if (code == 2292 || "23503".equals(state)) {
            message = "대여 이력이 연결되어 있어 삭제할 수 없습니다. 관련 기록을 먼저 확인해주세요.";
        } else if (code == 2291 || "23506".equals(state)) {
            message = "연결할 회원 또는 비품이 없습니다. 목록을 새로고침해주세요.";
        } else if (code == 2290 || "23513".equals(state)) {
            message = "입력값이 데이터베이스 제약조건을 만족하지 않습니다.";
        } else if ("HYT00".equals(state) || code == 30006 || code == 54) {
            message = "다른 작업이 진행 중입니다. 잠시 후 다시 시도해주세요.";
        } else {
            message = "데이터베이스 작업에 실패했습니다. 연결 설정과 스키마를 확인해주세요. (오류 코드: " + code + ")";
        }
        return new SQLException(message, state, code, error);
    }

    private static String required(String value, String label, int limit) {
        String result = optional(value, label, limit);
        if (result.isEmpty()) throw new IllegalArgumentException(label + " 항목을 입력해주세요.");
        return result;
    }

    private static String optional(String value, String label, int limit) {
        String result = value == null ? "" : value.trim();
        if (result.codePointCount(0, result.length()) > limit) {
            throw new IllegalArgumentException(label + " 항목은 " + limit + "자 이내로 입력해주세요.");
        }
        return result;
    }

    private static String search(String query) {
        return "%" + empty(query).trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private static String empty(String value) { return value == null ? "" : value; }
    private static LocalDate date(Date value) { return value == null ? null : value.toLocalDate(); }
    private static void positive(long id, String label) {
        if (id <= 0) throw new IllegalArgumentException(label + " 항목을 선택해주세요.");
    }
    private static void requireChanged(int count, String label) {
        if (count == 0) throw new IllegalArgumentException(label + " 항목을 찾을 수 없습니다. 목록을 새로고침해주세요.");
    }
    private static void validateDue(LocalDate dueOn, LocalDate minimum) {
        if (dueOn == null) throw new IllegalArgumentException("반납 예정일을 입력해주세요.");
        if (dueOn.isBefore(minimum)) throw new IllegalArgumentException("반납 예정일은 대여일보다 빠를 수 없습니다.");
    }
}
