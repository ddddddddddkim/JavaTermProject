package kr.ac.club;

import com.formdev.flatlaf.FlatLightLaf;
import kr.ac.club.db.Database;
import kr.ac.club.service.ClubService;
import kr.ac.club.ui.MainWindow;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/** Application entry point. Database credentials are read only from the environment. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        boolean checkOnly = Arrays.asList(args).contains("--check-db");
        if (Arrays.asList(args).contains("--help")) {
            System.out.println("동아리 비품 대여 관리 · DB\n"
                    + "실행: java -jar target/DB-1.0.0.jar [--check-db]\n"
                    + "기본: H2 파일 DB, 첫 실행 시 예제 데이터 생성\n"
                    + "Oracle: DB_MODE=oracle, DB_URL, DB_USER, DB_PASSWORD 설정\n"
                    + "--check-db: 데이터베이스 연결 및 조회 확인 후 종료");
            return;
        }
        try {
            Database database = Database.fromEnvironment();
            database.initialize();
            ClubService service = new ClubService(database);
            if (checkOnly) {
                ClubService.Stats stats = service.stats();
                System.out.printf("DB 연결 성공 · %s%n회원 %d명 / 비품 %d개 / 대여 중 %d건 / 연체 %d건%n",
                        database.description(), stats.members(), stats.equipment(), stats.activeRentals(), stats.overdueRentals());
                return;
            }
            if (GraphicsEnvironment.isHeadless()) {
                System.err.println("GUI를 표시할 화면이 없습니다. 데스크톱에서 실행하거나 --check-db로 연결을 확인하세요.");
                System.exit(1);
            }
            setupLookAndFeel();
            SwingUtilities.invokeLater(() -> new MainWindow(service, database.description()).setVisible(true));
        } catch (Exception error) {
            String message = MainWindow.errorMessage(error);
            System.err.println(message);
            if (!checkOnly && !GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, message,
                        "실행할 수 없습니다", JOptionPane.ERROR_MESSAGE));
            } else {
                System.exit(1);
            }
        }
    }

    public static void setupLookAndFeel() {
        FlatLightLaf.setup();
        String fontFamily = "SansSerif";
        java.util.List<String> fonts = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String candidate : new String[]{"Noto Sans CJK KR", "맑은 고딕", "Malgun Gothic", "Apple SD Gothic Neo"}) {
            if (fonts.contains(candidate)) { fontFamily = candidate; break; }
        }
        UIManager.put("defaultFont", new Font(fontFamily, Font.PLAIN, 13));
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", new Color(13, 148, 136));
        UIManager.put("Table.selectionBackground", new Color(222, 243, 239));
        UIManager.put("Table.selectionForeground", new Color(19, 47, 59));
        UIManager.put("TabbedPane.underlineColor", new Color(13, 148, 136));
        UIManager.put("TabbedPane.selectedBackground", Color.WHITE);
    }
}
