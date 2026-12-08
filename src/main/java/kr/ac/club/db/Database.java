package kr.ac.club.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Locale;

/** JDBC 연결 설정과 H2 데모 DB의 최초 구성을 담당한다. */
public final class Database {
    private final boolean oracle;
    private final String url;
    private final String user;
    private final String password;

    private Database(boolean oracle, String url, String user, String password) {
        this.oracle = oracle;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database fromEnvironment() {
        String mode = value("DB_MODE", "h2").trim().toLowerCase(Locale.ROOT);
        if (!mode.equals("oracle") && !mode.equals("h2")) {
            throw new IllegalArgumentException("DB_MODE는 h2 또는 oracle이어야 합니다.");
        }
        boolean oracle = mode.equals("oracle");
        String url = oracle ? required("DB_URL")
                : value("DB_URL", "jdbc:h2:./data/club;MODE=Oracle;DATABASE_TO_UPPER=TRUE");
        if (!url.startsWith(oracle ? "jdbc:oracle:" : "jdbc:h2:")) {
            throw new IllegalArgumentException("DB_URL의 JDBC 종류가 DB_MODE와 일치하지 않습니다.");
        }
        return new Database(oracle, url, oracle ? required("DB_USER") : value("DB_USER", "sa"),
                oracle ? required("DB_PASSWORD") : value("DB_PASSWORD", ""));
    }

    public static Database inMemory(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("메모리 DB 이름에는 영문, 숫자, _, -만 사용할 수 있습니다.");
        }
        return new Database(false, "jdbc:h2:mem:" + name
                + ";MODE=Oracle;DATABASE_TO_UPPER=TRUE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000", "sa", "");
    }

    private static String value(String key, String fallback) {
        String value = System.getenv(key);
        return value == null ? fallback : value;
    }

    private static String required(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Oracle 연결에 필요한 환경 변수 " + key + "가 없습니다.");
        }
        return value;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public boolean isOracle() { return oracle; }

    public String description() {
        return oracle ? "Oracle DB" : (url.startsWith("jdbc:h2:mem:") ? "H2 메모리 DB" : "H2 데모 DB (로컬 파일)");
    }

    /** Oracle에서는 제공된 SQL을 SQL Developer에서 먼저 실행한다. */
    public synchronized void initialize() throws SQLException {
        if (oracle) {
            try (Connection connection = connect(); Statement statement = connection.createStatement()) {
                statement.executeQuery("SELECT MEMBER_ID FROM CLUB_MEMBER WHERE 1 = 0").close();
                statement.executeQuery("SELECT EQUIPMENT_ID FROM EQUIPMENT WHERE 1 = 0").close();
                statement.executeQuery("SELECT RENTAL_ID FROM RENTAL WHERE 1 = 0").close();
            }
            return;
        }
        try (Connection connection = connect()) {
            boolean existing;
            try (ResultSet tables = connection.getMetaData().getTables(null, "PUBLIC", "CLUB_MEMBER", null)) {
                existing = tables.next();
            }
            executeResource(connection, "/db/schema-h2.sql");
            if (!existing) {
                connection.setAutoCommit(false);
                try {
                    seed(connection);
                    connection.commit();
                } catch (SQLException error) {
                    connection.rollback();
                    throw error;
                }
            }
        }
    }

    private static void executeResource(Connection connection, String resource) throws SQLException {
        try (InputStream stream = Database.class.getResourceAsStream(resource)) {
            if (stream == null) throw new SQLException("데이터베이스 스키마 리소스를 찾을 수 없습니다.");
            String sql = new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                    .replaceAll("(?m)^\\s*--.*$", "");
            try (Statement statement = connection.createStatement()) {
                for (String command : sql.split(";")) {
                    if (!command.isBlank()) statement.execute(command);
                }
            }
        } catch (IOException error) {
            throw new SQLException("데이터베이스 스키마를 읽을 수 없습니다.", error);
        }
    }

    private static void seed(Connection connection) throws SQLException {
        String[][] members = {
                {"20260001", "김하늘", "컴퓨터공학과", "010-0000-1001"},
                {"20260002", "이도윤", "미디어학과", "010-0000-1002"},
                {"20260003", "박서연", "경영학과", "010-0000-1003"},
                {"20260004", "최지우", "전자공학과", "010-0000-1004"}
        };
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO CLUB_MEMBER (MEMBER_ID, STUDENT_NO, NAME, DEPARTMENT, PHONE) "
                        + "VALUES (MEMBER_SEQ.NEXTVAL, ?, ?, ?, ?)")) {
            for (String[] row : members) {
                for (int i = 0; i < row.length; i++) statement.setString(i + 1, row[i]);
                statement.addBatch();
            }
            statement.executeBatch();
        }
        String[][] equipment = {
                {"CAM-001", "미러리스 카메라", "촬영", "동아리방 A-1", "1"},
                {"TRI-001", "카메라 삼각대", "촬영", "동아리방 A-2", "1"},
                {"MIC-001", "무선 마이크", "음향", "동아리방 B-1", "1"},
                {"PRJ-001", "빔프로젝터", "발표", "동아리방 C-1", "1"},
                {"SPK-001", "휴대용 스피커", "음향", "동아리방 B-2", "0"},
                {"LGT-001", "LED 조명", "촬영", "동아리방 A-3", "1"}
        };
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO EQUIPMENT (EQUIPMENT_ID, ASSET_CODE, NAME, CATEGORY, LOCATION, USABLE) "
                        + "VALUES (EQUIPMENT_SEQ.NEXTVAL, ?, ?, ?, ?, ?)")) {
            for (String[] row : equipment) {
                for (int i = 0; i < 4; i++) statement.setString(i + 1, row[i]);
                statement.setInt(5, Integer.parseInt(row[4]));
                statement.addBatch();
            }
            statement.executeBatch();
        }
        LocalDate today = LocalDate.now();
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO RENTAL (RENTAL_ID, MEMBER_ID, EQUIPMENT_ID, RENTED_ON, DUE_ON, RETURNED_ON, NOTE) "
                        + "VALUES (RENTAL_SEQ.NEXTVAL, ?, ?, ?, ?, ?, ?)")) {
            seedRental(statement, 1, 1, today.minusDays(2), today.plusDays(5), null, "신입생 환영회 촬영");
            seedRental(statement, 2, 3, today.minusDays(7), today.minusDays(1), null, "인터뷰 녹음 · 반납 확인 필요");
            seedRental(statement, 3, 4, today.minusDays(10), today.minusDays(3), today.minusDays(4), "정기 발표회 사용 완료");
        }
    }

    private static void seedRental(PreparedStatement statement, long memberId, long equipmentId,
                                   LocalDate rentedOn, LocalDate dueOn, LocalDate returnedOn, String note)
            throws SQLException {
        statement.setLong(1, memberId);
        statement.setLong(2, equipmentId);
        statement.setDate(3, java.sql.Date.valueOf(rentedOn));
        statement.setDate(4, java.sql.Date.valueOf(dueOn));
        statement.setDate(5, returnedOn == null ? null : java.sql.Date.valueOf(returnedOn));
        statement.setString(6, note);
        statement.executeUpdate();
    }
}
