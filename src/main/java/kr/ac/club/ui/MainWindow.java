package kr.ac.club.ui;

import kr.ac.club.model.Equipment;
import kr.ac.club.model.Member;
import kr.ac.club.model.Rental;
import kr.ac.club.service.ClubService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Swing view. All JDBC calls run outside the Event Dispatch Thread. */
public final class MainWindow extends JFrame {
    private static final Color NAVY = new Color(17, 39, 55);
    private static final Color TEAL = new Color(13, 130, 119);
    private static final Color BG = new Color(244, 247, 249);
    private static final Color MUTED = new Color(103, 119, 132);
    private static final Color BORDER = new Color(226, 232, 237);
    private final ClubService service;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel status = new JLabel("데이터를 불러오고 있습니다…");
    private final JLabel[] statValues = new JLabel[4];
    private final java.util.List<AbstractButton> actionButtons = new java.util.ArrayList<>();
    private final DataPanel memberPanel;
    private final DataPanel equipmentPanel;
    private final DataPanel rentalPanel;
    private List<Member> memberRows = List.of();
    private List<Equipment> equipmentRows = List.of();
    private List<Rental> rentalRows = List.of();
    private volatile boolean busy;

    public MainWindow(ClubService service, String databaseDescription) {
        super("CLUB DESK · 동아리 비품 대여 관리");
        this.service = service;
        setFont(UIManager.getFont("Label.font"));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 750));
        setSize(1280, 860);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(header(databaseDescription), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(20, 30, 12, 30));
        content.add(overview(), BorderLayout.NORTH);

        memberPanel = new DataPanel("회원 목록", "학번·이름·학과로 검색", new String[]{"번호", "학번", "이름", "학과", "연락처"});
        memberPanel.addPrimary("＋ 회원 등록", () -> editMember(null));
        memberPanel.addAction("선택 회원 수정", () -> withMember(this::editMember));
        memberPanel.addAction("삭제", () -> withMember(this::deleteMember));
        memberPanel.tip.setText("대여 이력이 있는 회원은 삭제할 수 없습니다. 개인정보는 필요한 항목만 입력하세요.");
        memberPanel.table.getColumnModel().getColumn(0).setPreferredWidth(60);

        equipmentPanel = new DataPanel("비품 목록", "관리번호·비품명·분류·위치로 검색", new String[]{"번호", "관리번호", "비품명", "분류", "보관 위치", "상태"});
        equipmentPanel.addPrimary("＋ 비품 등록", () -> editEquipment(null));
        equipmentPanel.addAction("선택 비품 수정", () -> withEquipment(this::editEquipment));
        equipmentPanel.addAction("삭제", () -> withEquipment(this::deleteEquipment));
        equipmentPanel.tip.setText("비품 1개마다 고유 관리번호를 부여합니다. 대여 중인 비품은 중복으로 대여할 수 없습니다.");
        equipmentPanel.table.getColumnModel().getColumn(2).setPreferredWidth(230);

        rentalPanel = new DataPanel("대여 기록", "회원명·비품명·메모로 검색", new String[]{"번호", "회원", "비품", "대여일", "반납 예정일", "반납일", "상태", "메모"});
        rentalPanel.addPrimary("＋ 대여 등록", this::newRental);
        rentalPanel.addAction("반납 처리", () -> withRental(this::returnRental));
        rentalPanel.addAction("예정일 / 메모 수정", () -> withRental(this::editRental));
        rentalPanel.addAction("반납 이력 삭제", () -> withRental(this::deleteRental));
        rentalPanel.tip.setText("예정일이 지난 미반납 건은 연체로 표시됩니다. 반납을 완료한 기록만 삭제할 수 있습니다.");
        rentalPanel.table.getColumnModel().getColumn(2).setPreferredWidth(170);
        rentalPanel.table.getColumnModel().getColumn(7).setPreferredWidth(180);

        tabs.addTab("  비품 관리  ", equipmentPanel);
        tabs.addTab("  회원 관리  ", memberPanel);
        tabs.addTab("  대여 · 반납  ", rentalPanel);
        tabs.setFont(getFont().deriveFont(Font.BOLD, 14f));
        content.add(tabs, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER), new EmptyBorder(8, 30, 8, 30)));
        status.setForeground(MUTED);
        footer.add(status, BorderLayout.WEST);
        JLabel product = new JLabel("DB  /  JDBC + Swing");
        product.setForeground(MUTED);
        footer.add(product, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        refreshAll();
    }

    public JTabbedPane tabs() { return tabs; }
    public boolean isBusy() { return busy; }

    private JComponent header(String databaseDescription) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(16, 30, 16, 30));
        JPanel name = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 0));
        name.setOpaque(false);
        JLabel brand = new JLabel("CLUB DESK");
        brand.setFont(getFont().deriveFont(Font.BOLD, 25f));
        brand.setForeground(Color.WHITE);
        name.add(brand);
        JLabel divider = new JLabel("│"); divider.setForeground(new Color(70, 93, 109)); name.add(divider);
        JLabel subtitle = new JLabel("동아리 비품 대여 관리");
        subtitle.setForeground(new Color(194, 213, 225));
        subtitle.setFont(getFont().deriveFont(15f)); name.add(subtitle);
        header.add(name, BorderLayout.WEST);
        JLabel db = new JLabel(databaseDescription);
        db.setForeground(new Color(178, 232, 218));
        db.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(65, 105, 112)), new EmptyBorder(7, 12, 7, 12)));
        header.add(db, BorderLayout.EAST);
        return header;
    }

    private JComponent overview() {
        JPanel overview = new JPanel(new BorderLayout(0, 12));
        overview.setOpaque(false);
        JPanel title = new JPanel(new BorderLayout()); title.setOpaque(false);
        JPanel text = new JPanel(); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS)); text.setOpaque(false);
        JLabel heading = new JLabel("비품과 대여 현황을 한눈에"); heading.setFont(getFont().deriveFont(Font.BOLD, 23f)); heading.setForeground(NAVY);
        JLabel description = new JLabel("함께 쓰는 물품을 기록하고, 필요한 사람에게 연결하세요."); description.setForeground(MUTED);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT); description.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(heading); text.add(Box.createVerticalStrut(4)); text.add(description); title.add(text, BorderLayout.WEST);
        JButton refresh = button("새로고침", this::refreshAll, false); title.add(refresh, BorderLayout.EAST);
        overview.add(title, BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0)); cards.setOpaque(false);
        String[] labels = {"등록 회원", "전체 비품", "현재 대여 중", "반납 지연"};
        String[] units = {"명", "개", "건", "건"};
        for (int i = 0; i < labels.length; i++) {
            JPanel card = new JPanel(new BorderLayout(0, 6)); card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), new EmptyBorder(10, 20, 10, 20)));
            JLabel label = new JLabel(labels[i]); label.setForeground(MUTED); card.add(label, BorderLayout.NORTH);
            JPanel amount = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); amount.setOpaque(false);
            statValues[i] = new JLabel("—"); statValues[i].setFont(getFont().deriveFont(Font.BOLD, 26f)); statValues[i].setForeground(i == 3 ? new Color(184, 84, 48) : NAVY);
            amount.add(statValues[i]); JLabel unit = new JLabel(units[i]); unit.setForeground(MUTED); amount.add(unit);
            card.add(amount, BorderLayout.CENTER); cards.add(card);
        }
        overview.add(cards, BorderLayout.CENTER);
        return overview;
    }

    /** Refresh all visible data in one background operation. */
    public void refreshAll() {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(this::refreshAll); return; }
        String memberQuery = memberPanel.search.getText().strip();
        String equipmentQuery = equipmentPanel.search.getText().strip();
        String rentalQuery = rentalPanel.search.getText().strip();
        run("최신 데이터를 불러오고 있습니다…", () -> new Snapshot(service.stats(), service.members(memberQuery),
                service.equipment(equipmentQuery), service.rentals(rentalQuery), service.rentals("")), data -> {
            statValues[0].setText(Long.toString(data.stats.members()));
            statValues[1].setText(Long.toString(data.stats.equipment()));
            statValues[2].setText(Long.toString(data.stats.activeRentals()));
            statValues[3].setText(Long.toString(data.stats.overdueRentals()));
            memberRows = data.members; equipmentRows = data.equipment; rentalRows = data.rentals;
            memberPanel.model.setRowCount(0);
            for (Member member : memberRows) memberPanel.model.addRow(new Object[]{member.id(), member.studentNo(), member.name(), member.department(), member.phone()});
            Set<Long> rentedEquipment = data.allRentals.stream().filter(r -> r.returnedOn() == null).map(Rental::equipmentId).collect(Collectors.toSet());
            equipmentPanel.model.setRowCount(0);
            for (Equipment item : equipmentRows) equipmentPanel.model.addRow(new Object[]{item.id(), item.assetCode(), item.name(), item.category(), item.location(),
                    !item.usable() ? "점검 중" : rentedEquipment.contains(item.id()) ? "대여 중" : "대여 가능"});
            rentalPanel.model.setRowCount(0);
            for (Rental rental : rentalRows) rentalPanel.model.addRow(new Object[]{rental.id(), rental.memberName(), rental.equipmentName(), rental.rentedOn(), rental.dueOn(),
                    rental.returnedOn() == null ? "—" : rental.returnedOn().toString(), rentalStatus(rental), rental.note()});
            memberPanel.count.setText(memberRows.size() + "명의 회원");
            equipmentPanel.count.setText(equipmentRows.size() + "개의 비품");
            rentalPanel.count.setText(rentalRows.size() + "건의 기록");
            status.setText("조회 완료 · 행을 선택하면 수정과 삭제 기능을 사용할 수 있습니다.");
        });
    }

    private String rentalStatus(Rental rental) {
        return rental.returnedOn() != null ? "반납 완료" : rental.dueOn().isBefore(LocalDate.now()) ? "연체" : "대여 중";
    }

    private void editMember(Member member) {
        Form form = new Form();
        JTextField studentNo = form.text("학번 *", member == null ? "" : member.studentNo());
        JTextField name = form.text("이름 *", member == null ? "" : member.name());
        JTextField department = form.text("학과 *", member == null ? "" : member.department());
        JTextField phone = form.text("연락처", member == null ? "" : member.phone());
        form.hint("* 필수 항목 · 학번은 중복될 수 없습니다.");
        if (!form.show(member == null ? "새 회원 등록" : "회원 정보 수정")) return;
        mutate(member == null ? "회원을 등록하고 있습니다…" : "회원 정보를 저장하고 있습니다…", () -> {
            if (member == null) service.addMember(studentNo.getText(), name.getText(), department.getText(), phone.getText());
            else service.updateMember(member.id(), studentNo.getText(), name.getText(), department.getText(), phone.getText());
        });
    }

    private void deleteMember(Member member) {
        if (confirm("회원 삭제", "‘" + member.name() + "’ 회원을 삭제할까요?\n대여 이력이 남아 있으면 삭제할 수 없습니다."))
            mutate("회원을 삭제하고 있습니다…", () -> service.deleteMember(member.id()));
    }

    private void editEquipment(Equipment equipment) {
        Form form = new Form();
        JTextField assetCode = form.text("관리번호 *", equipment == null ? "" : equipment.assetCode());
        JTextField name = form.text("비품명 *", equipment == null ? "" : equipment.name());
        JTextField category = form.text("분류 *", equipment == null ? "" : equipment.category());
        JTextField location = form.text("보관 위치 *", equipment == null ? "" : equipment.location());
        JCheckBox usable = new JCheckBox("대여 가능 상태로 관리", equipment == null || equipment.usable());
        form.add("운영 상태", usable);
        form.hint("체크를 해제하면 점검 중으로 표시됩니다. 대여 중에는 변경할 수 없습니다.");
        if (!form.show(equipment == null ? "새 비품 등록" : "비품 정보 수정")) return;
        mutate("비품 정보를 저장하고 있습니다…", () -> {
            if (equipment == null) service.addEquipment(assetCode.getText(), name.getText(), category.getText(), location.getText(), usable.isSelected());
            else service.updateEquipment(equipment.id(), assetCode.getText(), name.getText(), category.getText(), location.getText(), usable.isSelected());
        });
    }

    private void deleteEquipment(Equipment equipment) {
        if (confirm("비품 삭제", "‘" + equipment.name() + "’ 비품을 삭제할까요?\n대여 이력이 남아 있으면 삭제할 수 없습니다."))
            mutate("비품을 삭제하고 있습니다…", () -> service.deleteEquipment(equipment.id()));
    }

    private void newRental() {
        run("대여 가능한 회원과 비품을 확인하고 있습니다…", () -> new RentalOptions(service.members(""), service.equipment(""), service.rentals("")), options -> {
            Set<Long> occupied = options.rentals.stream().filter(r -> r.returnedOn() == null).map(Rental::equipmentId).collect(Collectors.toSet());
            List<Equipment> available = options.equipment.stream().filter(e -> e.usable() && !occupied.contains(e.id())).toList();
            if (options.members.isEmpty() || available.isEmpty()) {
                info("대여 등록", options.members.isEmpty() ? "먼저 회원을 등록해 주세요." : "현재 대여 가능한 비품이 없습니다. 비품 상태와 반납 여부를 확인해 주세요.");
                return;
            }
            Form form = new Form();
            JComboBox<Choice<Member>> members = new JComboBox<>();
            for (Member member : options.members) members.addItem(new Choice<>(member.name() + "  ·  " + member.studentNo(), member));
            JComboBox<Choice<Equipment>> equipment = new JComboBox<>();
            for (Equipment item : available) equipment.addItem(new Choice<>(item.name() + "  ·  " + item.assetCode(), item));
            form.add("회원 *", members); form.add("비품 *", equipment);
            JTextField due = form.text("반납 예정일 *", LocalDate.now().plusDays(7).toString());
            JTextField note = form.text("메모", "");
            form.hint("날짜 형식: YYYY-MM-DD · 대여일은 오늘 날짜로 기록됩니다.");
            while (form.show("새 대여 등록")) {
                try {
                    LocalDate dueOn = parseDate(due.getText());
                    Member selectedMember = members.getItemAt(members.getSelectedIndex()).value;
                    Equipment selectedEquipment = equipment.getItemAt(equipment.getSelectedIndex()).value;
                    mutate("대여를 등록하고 있습니다…", () -> service.rent(selectedMember.id(), selectedEquipment.id(), dueOn, note.getText()));
                    return;
                } catch (IllegalArgumentException error) { info("입력 확인", error.getMessage()); }
            }
        });
    }

    private void editRental(Rental rental) {
        if (rental.returnedOn() != null) { info("수정할 수 없습니다", "반납이 완료된 대여 기록은 수정할 수 없습니다."); return; }
        Form form = new Form();
        form.hint(rental.memberName() + "  /  " + rental.equipmentName());
        JTextField due = form.text("반납 예정일 *", rental.dueOn().toString());
        JTextField note = form.text("메모", rental.note());
        form.hint("날짜 형식: YYYY-MM-DD");
        while (form.show("반납 예정일 / 메모 수정")) {
            try {
                LocalDate dueOn = parseDate(due.getText());
                mutate("대여 정보를 저장하고 있습니다…", () -> service.updateRental(rental.id(), dueOn, note.getText()));
                return;
            } catch (IllegalArgumentException error) { info("입력 확인", error.getMessage()); }
        }
    }

    private void returnRental(Rental rental) {
        if (rental.returnedOn() != null) { info("반납 완료", "이미 반납을 완료한 기록입니다."); return; }
        if (confirm("반납 처리", "‘" + rental.equipmentName() + "’ 비품의 반납을 처리할까요?\n반납일: " + LocalDate.now()))
            mutate("반납을 처리하고 있습니다…", () -> service.returnRental(rental.id()));
    }

    private void deleteRental(Rental rental) {
        if (rental.returnedOn() == null) { info("삭제할 수 없습니다", "대여 중인 기록은 삭제할 수 없습니다. 먼저 반납을 처리해 주세요."); return; }
        if (confirm("반납 이력 삭제", "‘" + rental.equipmentName() + "’의 반납 기록을 삭제할까요?\n삭제한 기록은 복구할 수 없습니다."))
            mutate("반납 이력을 삭제하고 있습니다…", () -> service.deleteRental(rental.id()));
    }

    private LocalDate parseDate(String value) {
        try { return LocalDate.parse(value.strip()); }
        catch (DateTimeParseException error) { throw new IllegalArgumentException("날짜를 YYYY-MM-DD 형식으로 입력해 주세요. 예: 2026-12-10"); }
    }

    private void withMember(Consumer<Member> action) { int index = selected(memberPanel); if (index >= 0) action.accept(memberRows.get(index)); }
    private void withEquipment(Consumer<Equipment> action) { int index = selected(equipmentPanel); if (index >= 0) action.accept(equipmentRows.get(index)); }
    private void withRental(Consumer<Rental> action) { int index = selected(rentalPanel); if (index >= 0) action.accept(rentalRows.get(index)); }
    private int selected(DataPanel panel) {
        int row = panel.table.getSelectedRow();
        if (row < 0) { info("행 선택", "작업할 행을 먼저 선택해 주세요."); return -1; }
        return panel.table.convertRowIndexToModel(row);
    }

    private void mutate(String message, SqlAction action) {
        run(message, () -> { action.run(); return null; }, ignored -> refreshAll());
    }

    private <T> void run(String message, Work<T> work, Consumer<T> done) {
        if (busy) return;
        setBusy(true); status.setText(message);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return work.execute(); }
            @Override protected void done() {
                setBusy(false);
                try { T result = get(); status.setText("작업을 완료했습니다."); done.accept(result); }
                catch (InterruptedException error) { Thread.currentThread().interrupt(); status.setText("작업이 중단되었습니다."); }
                catch (ExecutionException error) { status.setText("작업을 완료하지 못했습니다. 입력 내용을 확인해 주세요."); JOptionPane.showMessageDialog(MainWindow.this,
                        errorMessage(error.getCause()), "작업 확인", JOptionPane.WARNING_MESSAGE); }
            }
        }.execute();
    }

    private void setBusy(boolean value) {
        busy = value;
        for (AbstractButton button : actionButtons) button.setEnabled(!value);
        memberPanel.search.setEnabled(!value);
        equipmentPanel.search.setEnabled(!value);
        rentalPanel.search.setEnabled(!value);
        setCursor(value ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    public static String errorMessage(Throwable error) {
        if (error instanceof IllegalArgumentException || error instanceof IllegalStateException) return error.getMessage();
        if (error instanceof SQLException sql) {
            String state = sql.getSQLState() == null ? "" : sql.getSQLState();
            if (state.equals("23505") || sql.getErrorCode() == 1) return "이미 등록된 학번 또는 관리번호입니다. 다른 값을 입력해 주세요.";
            if (state.equals("23503") || state.equals("23506") || sql.getErrorCode() == 2292 || sql.getErrorCode() == 2291)
                return "연결된 대여 기록이 있거나 참조하는 정보가 없습니다. 대여 이력과 회원·비품 정보를 확인해 주세요.";
            if (state.equals("23513") || sql.getErrorCode() == 2290) return "입력한 값이 데이터베이스의 저장 조건을 충족하지 않습니다. 날짜와 필수 항목을 확인해 주세요.";
            if (state.startsWith("08")) return "데이터베이스에 연결할 수 없습니다. DB 실행 상태와 연결 설정을 확인해 주세요.";
            return "데이터베이스 작업에 실패했습니다. 연결 설정과 테이블 구성을 확인해 주세요. (오류 코드: " + sql.getErrorCode() + ")";
        }
        return "작업을 완료할 수 없습니다. 입력과 실행 환경을 확인한 후 다시 시도해 주세요.";
    }

    private boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }
    private void info(String title, String message) { JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE); }

    private JButton button(String text, Runnable action, boolean primary) {
        JButton button = new JButton(text);
        button.setMargin(new Insets(6, 16, 6, 16));
        if (primary) { button.setBackground(TEAL); button.setForeground(Color.WHITE); button.setFont(button.getFont().deriveFont(Font.BOLD)); }
        button.addActionListener(event -> action.run());
        actionButtons.add(button);
        return button;
    }

    private final class DataPanel extends JPanel {
        final JTextField search = new JTextField(27);
        final DefaultTableModel model;
        final JTable table;
        final JLabel count = new JLabel("불러오는 중");
        final JLabel tip = new JLabel(" ");
        final JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

        DataPanel(String title, String placeholder, String[] columns) {
            super(new BorderLayout(0, 12));
            setBackground(Color.WHITE); setBorder(new EmptyBorder(14, 22, 12, 22));
            JPanel top = new JPanel(new BorderLayout(0, 10)); top.setOpaque(false);
            JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0)); heading.setOpaque(false);
            JLabel name = new JLabel(title); name.setFont(getFont().deriveFont(Font.BOLD, 18f)); name.setForeground(NAVY);
            count.setForeground(MUTED); heading.add(name); heading.add(count); top.add(heading, BorderLayout.NORTH);
            JPanel toolbar = new JPanel(new BorderLayout(8, 0)); toolbar.setOpaque(false);
            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); left.setOpaque(false);
            search.putClientProperty("JTextField.placeholderText", placeholder); search.setPreferredSize(new Dimension(330, 34));
            search.addActionListener(event -> refreshAll());
            left.add(search); left.add(button("검색", MainWindow.this::refreshAll, false));
            left.add(button("초기화", () -> { search.setText(""); refreshAll(); }, false));
            toolbar.add(left, BorderLayout.WEST); right.setOpaque(false); toolbar.add(right, BorderLayout.EAST);
            top.add(toolbar, BorderLayout.CENTER); add(top, BorderLayout.NORTH);
            model = new DefaultTableModel(columns, 0) {
                @Override public boolean isCellEditable(int row, int column) { return false; }
                @Override public Class<?> getColumnClass(int column) { return column == 0 ? Long.class : Object.class; }
            };
            table = new JTable(model); table.setName(title);
            table.setRowHeight(36); table.setShowGrid(false); table.setIntercellSpacing(new Dimension(0, 0));
            table.setAutoCreateRowSorter(true); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setFillsViewportHeight(true); table.getTableHeader().setReorderingAllowed(false);
            table.getTableHeader().setPreferredSize(new Dimension(1, 36));
            table.getTableHeader().setFont(table.getFont().deriveFont(Font.BOLD));
            table.getTableHeader().setBackground(new Color(246, 248, 250));
            table.setDefaultRenderer(Object.class, new Cells()); table.setDefaultRenderer(Long.class, new Cells());
            JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createLineBorder(BORDER)); add(scroll, BorderLayout.CENTER);
            JPanel bottom = new JPanel(new BorderLayout(0, 10)); bottom.setOpaque(false);
            actions.setOpaque(false); bottom.add(actions, BorderLayout.NORTH);
            tip.setForeground(MUTED); tip.setFont(tip.getFont().deriveFont(12f)); bottom.add(tip, BorderLayout.SOUTH); add(bottom, BorderLayout.SOUTH);
        }
        void addPrimary(String text, Runnable action) { right.add(button(text, action, true)); }
        void addAction(String text, Runnable action) { actions.add(button(text, action, false)); }
    }

    private static final class Cells extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 10));
            setForeground(NAVY); setBackground(selected ? new Color(222, 243, 239) : row % 2 == 0 ? Color.WHITE : new Color(250, 252, 253));
            String text = String.valueOf(value);
            if (Set.of("대여 가능", "반납 완료").contains(text)) setForeground(TEAL);
            if (Set.of("연체", "점검 중").contains(text)) setForeground(new Color(183, 83, 41));
            if (text.equals("대여 중")) setForeground(new Color(42, 102, 169));
            setToolTipText(value == null ? null : value.toString());
            return this;
        }
    }

    private final class Form extends JPanel {
        private int row;
        Form() { super(new GridBagLayout()); setBorder(new EmptyBorder(8, 8, 8, 8)); }
        JTextField text(String label, String value) { JTextField input = new JTextField(value, 26); add(label, input); return input; }
        void add(String label, JComponent input) {
            GridBagConstraints c = new GridBagConstraints(); c.gridx = 0; c.gridy = row; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(8, 0, 8, 18);
            add(new JLabel(label), c); c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(8, 0, 8, 0);
            input.setPreferredSize(new Dimension(330, 35)); add(input, c); row++;
        }
        void hint(String message) {
            GridBagConstraints c = new GridBagConstraints(); c.gridx = 0; c.gridy = row++; c.gridwidth = 2; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(8, 0, 8, 0);
            JLabel hint = new JLabel("<html><div style='width:360px'>" + html(message) + "</div></html>"); hint.setForeground(MUTED); hint.setFont(hint.getFont().deriveFont(12f)); add(hint, c);
        }
        boolean show(String title) { return JOptionPane.showConfirmDialog(MainWindow.this, this, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION; }
    }

    private static String html(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    @FunctionalInterface private interface Work<T> { T execute() throws Exception; }
    @FunctionalInterface private interface SqlAction { void run() throws Exception; }
    private record Snapshot(ClubService.Stats stats, List<Member> members, List<Equipment> equipment, List<Rental> rentals, List<Rental> allRentals) { }
    private record RentalOptions(List<Member> members, List<Equipment> equipment, List<Rental> rentals) { }
    private record Choice<T>(String label, T value) { @Override public String toString() { return label; } }
}
