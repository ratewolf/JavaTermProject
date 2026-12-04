package final_project.view;

import final_project.controller.MainController;
import final_project.controller.Session;
import final_project.domain.Candidate;
import final_project.domain.StudentVersion;
import final_project.domain.Worldcup;
import final_project.repository.CatalogRepository;
import final_project.repository.WorldcupRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

// [이상형 월드컵] 탭
// 왼쪽: 공개 월드컵 / 내가 만든 월드컵 목록, 오른쪽: 선택한 월드컵의 상세 정보와 버튼
public class WorldcupPanel extends JPanel {
    static final Integer[] BRACKET_SIZES = {4, 8, 16, 32, 64, 128, 256};

    MainController controller;
    WorldcupRepository repository = new WorldcupRepository();
    CatalogRepository catalogRepository = new CatalogRepository();

    JTabbedPane listTabs = new JTabbedPane();

    // 공개 월드컵 목록
    JPanel publicTab = new JPanel(new BorderLayout(5, 5));
    JTextField tfKeyword = new JTextField(10);
    JButton btnSearch = new JButton("검색");
    JComboBox<String> comboSort = new JComboBox<>(new String[]{"최신순", "참여순"});
    JButton btnAllStatistics = new JButton("통합 통계");
    DefaultTableModel publicModel;
    JTable publicTable;
    ArrayList<Worldcup> publicList = new ArrayList<>();

    // 내가 만든 월드컵 목록
    JPanel myTab = new JPanel(new BorderLayout(5, 5));
    JButton btnCreate = new JButton("새 월드컵");
    JButton btnRefresh = new JButton("새로고침");
    DefaultTableModel myModel;
    JTable myTable;
    ArrayList<Worldcup> myList = new ArrayList<>();

    // 오른쪽 상세 화면
    JPanel detailPanel = new JPanel(new BorderLayout(8, 8));
    Worldcup worldcup;                                   // 지금 보고 있는 월드컵
    ArrayList<Candidate> candidates = new ArrayList<>(); // 그 월드컵의 후보
    JTable candidateTable;
    JLabel lblPreview;

    public WorldcupPanel(MainController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(10, 10));

        // ----- 공개 월드컵 탭 -----
        String[] publicHeader = {"제목", "대진", "완료 기록"};
        publicModel = makeModel(publicHeader);
        publicTable = new JTable(publicModel);
        publicTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        JPanel panPublicN = new JPanel(new GridLayout(2, 1));
        JPanel panSearch = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panSearch.add(tfKeyword);
        panSearch.add(btnSearch);
        JPanel panSort = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panSort.add(comboSort);
        panSort.add(btnAllStatistics);
        panPublicN.add(panSearch);
        panPublicN.add(panSort);
        publicTab.add("North", panPublicN);
        publicTab.add("Center", new JScrollPane(publicTable));

        // ----- 내가 만든 월드컵 탭 -----
        String[] myHeader = {"제목", "대진", "상태"};
        myModel = makeModel(myHeader);
        myTable = new JTable(myModel);
        myTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        JPanel panMyN = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panMyN.add(btnCreate);
        panMyN.add(btnRefresh);
        myTab.add("North", panMyN);
        myTab.add("Center", new JScrollPane(myTable));

        listTabs.add("공개 월드컵", publicTab);
        listTabs.setPreferredSize(new Dimension(340, 0));
        add("West", listTabs);

        showMessage("왼쪽 목록에서 월드컵을 선택하세요.");
        add("Center", detailPanel);

        btnSearch.addActionListener(btnListener);
        tfKeyword.addActionListener(btnListener);
        comboSort.addActionListener(btnListener);
        btnAllStatistics.addActionListener(btnListener);
        btnCreate.addActionListener(btnListener);
        btnRefresh.addActionListener(btnListener);

        // 목록에서 줄을 클릭하면 상세 정보를 보여 준다.
        publicTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = publicTable.getSelectedRow();
                if (row >= 0) {
                    showDetail(publicList.get(row).getWorldcupId());
                }
            }
        });
        myTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = myTable.getSelectedRow();
                if (row >= 0) {
                    showDetail(myList.get(row).getWorldcupId());
                }
            }
        });

        refreshLists();
    }

    ActionListener btnListener = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            Object source = e.getSource();
            try {
                if (source == btnSearch || source == tfKeyword || source == comboSort || source == btnRefresh) {
                    refreshLists();
                } else if (source == btnAllStatistics) {
                    new StatisticsFrame(0, "공개 월드컵 통합");
                } else if (source == btnCreate) {
                    createWorldcup();
                }
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    };

    // 로그인 상태가 바뀌면 [내가 만든 월드컵] 탭을 보이거나 숨긴다.
    public void refreshLogin() {
        listTabs.remove(myTab);
        if (Session.isLogin()) {
            listTabs.add("내가 만든 월드컵", myTab);
        }
        worldcup = null;
        showMessage("왼쪽 목록에서 월드컵을 선택하세요.");
        refreshLists();
    }

    // 두 목록을 DB에서 다시 읽는다.
    public void refreshLists() {
        try {
            publicList = repository.getPublicList(tfKeyword.getText(), comboSort.getSelectedIndex() == 1);
            publicModel.setRowCount(publicList.size());
            for (int i = 0; i < publicList.size(); i++) {
                Worldcup w = publicList.get(i);
                publicModel.setValueAt(w.getTitle(), i, 0);
                publicModel.setValueAt(w.getBracketSize() + "강", i, 1);
                publicModel.setValueAt(w.getCompletedCount() + "건", i, 2);
            }

            myList = new ArrayList<>();
            if (Session.isLogin()) {
                myList = repository.getMyList(Session.getMemberId());
            }
            myModel.setRowCount(myList.size());
            for (int i = 0; i < myList.size(); i++) {
                Worldcup w = myList.get(i);
                myModel.setValueAt(w.getTitle(), i, 0);
                myModel.setValueAt(w.getBracketSize() + "강", i, 1);
                myModel.setValueAt(getStatusText(w), i, 2);
            }
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage());
        }
    }

    private String getStatusText(Worldcup w) {
        String text = w.isPublic() ? "공개" : "비공개";
        text += w.isConfirmed() ? " · 구성 확정" : " · 작성 중";
        if (w.isLocked()) {
            text += " · 후보 잠금";
        }
        if (w.getManuallyAdjusted().equals("Y")) {
            text += " · 수동 조정됨";
        }
        return text;
    }

    private boolean isMine(Worldcup w) {
        return Session.isLogin() && w.getMemberId().equals(Session.getMemberId());
    }

    // ===================== 상세 화면 =====================

    private void showDetail(int worldcupId) {
        try {
            worldcup = repository.findById(worldcupId);
            if (!worldcup.isPublic() && !isMine(worldcup)) {
                throw new RuntimeException("이 월드컵을 볼 수 없습니다. 목록을 새로고침하세요.");
            }
            candidates = repository.getCandidates(worldcupId);
        } catch (RuntimeException ex) {
            showMessage("월드컵 정보를 불러올 수 없습니다.");
            showError(ex);
            return;
        }
        detailPanel.removeAll();

        // ----- 위: 제목, 주제, 상태 -----
        JPanel panN = new JPanel(new GridLayout(0, 1, 3, 3));
        JLabel lblTitle = new JLabel(worldcup.getTitle());
        lblTitle.setFont(new Font("맑은 고딕", Font.BOLD, 22));
        panN.add(lblTitle);
        if (worldcup.getTopic() != null) {
            panN.add(new JLabel("주제: " + worldcup.getTopic()));
        }
        panN.add(new JLabel(worldcup.getBracketSize() + "강 · " + getStatusText(worldcup)));
        panN.add(new JLabel("후보 " + candidates.size() + "명 / 확정에 필요한 인원 " + worldcup.getBracketSize() + "명"));
        detailPanel.add("North", panN);

        // ----- 가운데: 후보 표 + 미리보기 이미지 -----
        String[] header = {"후보", "학교", "추가 방법"};
        DefaultTableModel candidateModel = makeModel(header);
        candidateModel.setRowCount(candidates.size());
        for (int i = 0; i < candidates.size(); i++) {
            Candidate c = candidates.get(i);
            candidateModel.setValueAt(c.getDisplayName(), i, 0);
            candidateModel.setValueAt(c.getSchoolName(), i, 1);
            candidateModel.setValueAt(c.getAddMethod().equals("MANUAL") ? "직접 추가" : "자동 추출", i, 2);
        }
        candidateTable = new JTable(candidateModel);
        lblPreview = new JLabel("후보를 클릭하면 이미지를 봅니다.", JLabel.CENTER);
        lblPreview.setPreferredSize(new Dimension(200, 200));
        candidateTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = candidateTable.getSelectedRow();
                if (row >= 0) {
                    Candidate c = candidates.get(row);
                    ImageIcon icon = ImageLoader.getIcon(c.getImageUrl(), 200, 200);
                    lblPreview.setIcon(icon);
                    lblPreview.setText(icon == null ? c.getDisplayName() + " (이미지 없음)" : "");
                }
            }
        });
        JPanel panCenter = new JPanel(new BorderLayout(5, 5));
        panCenter.add("Center", new JScrollPane(candidateTable));
        panCenter.add("East", lblPreview);
        detailPanel.add("Center", panCenter);

        // ----- 아래: 선별 조건 + 버튼 -----
        JPanel panS = new JPanel(new GridLayout(0, 1, 3, 3));
        FilterPanel filterPanel = new FilterPanel();
        filterPanel.setFilters(repository.getFilters(worldcup.getWorldcupId()));
        panS.add(new JLabel("후보 선별 조건: " + filterPanel.getDescription()));

        JPanel panButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (worldcup.isConfirmed()) {
            panButtons.add(makeButton("참여하기"));
        }
        if (worldcup.isPublic()) {
            panButtons.add(makeButton("통계"));
        }
        if (isMine(worldcup)) {
            panButtons.add(makeButton("정보 수정"));
            if (worldcup.isPublic()) {
                panButtons.add(makeButton("비공개로 전환"));
            } else if (worldcup.isConfirmed()) {
                panButtons.add(makeButton("공개하기"));
            }
            panButtons.add(makeButton("삭제"));
            if (!worldcup.isLocked() && worldcup.isConfirmed()) {
                panButtons.add(makeButton("확정 취소"));
            }
        }
        panS.add(panButtons);

        // 작성 중인 내 월드컵이면 후보를 고치는 버튼을 한 줄 더 넣는다.
        if (isMine(worldcup) && !worldcup.isLocked() && !worldcup.isConfirmed()) {
            JPanel panEdit = new JPanel(new FlowLayout(FlowLayout.LEFT));
            panEdit.add(makeButton("조건으로 자동 추출"));
            panEdit.add(makeButton("후보 직접 추가"));
            panEdit.add(makeButton("선택 후보 제외"));
            panEdit.add(makeButton("구성 확정"));
            panS.add(panEdit);
        }
        detailPanel.add("South", panS);

        detailPanel.revalidate();
        detailPanel.repaint();
    }

    private JButton makeButton(String text) {
        JButton button = new JButton(text);
        button.addActionListener(detailListener);
        return button;
    }

    // 상세 화면의 버튼은 버튼 글자로 구분한다.
    ActionListener detailListener = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            JButton button = (JButton) e.getSource();
            int id = worldcup.getWorldcupId();
            try {
                switch (button.getText()) {
                    case "참여하기":
                        controller.playWorldcup(worldcup);
                        return;
                    case "통계":
                        new StatisticsFrame(id, worldcup.getTitle());
                        return;
                    case "정보 수정":
                        editWorldcup();
                        break;
                    case "공개하기":
                        int answer = JOptionPane.showConfirmDialog(null,
                                "공개하면 후보와 대진 규모를 더 이상 바꿀 수 없습니다. 공개할까요?",
                                "월드컵 공개", JOptionPane.OK_CANCEL_OPTION);
                        if (answer == JOptionPane.OK_OPTION) {
                            repository.setPublic(id);
                        }
                        break;
                    case "비공개로 전환":
                        repository.setPrivate(id);
                        break;
                    case "삭제":
                        int answer2 = JOptionPane.showConfirmDialog(null,
                                "'" + worldcup.getTitle() + "' 월드컵을 삭제할까요?", "월드컵 삭제",
                                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
                        if (answer2 == JOptionPane.OK_OPTION) {
                            repository.delete(id);
                            worldcup = null;
                            showMessage("월드컵을 삭제했습니다.");
                            refreshLists();
                            return;
                        }
                        break;
                    case "확정 취소":
                        repository.cancelConfirm(id);
                        break;
                    case "구성 확정":
                        repository.confirm(id);
                        break;
                    case "조건으로 자동 추출":
                        extractCandidates();
                        break;
                    case "후보 직접 추가":
                        addCandidates();
                        break;
                    case "선택 후보 제외":
                        removeCandidates();
                        break;
                }
            } catch (RuntimeException ex) {
                showError(ex);
            }
            // 바뀐 내용을 다시 읽어서 보여 준다.
            refreshLists();
            showDetail(id);
        }
    };

    // ===================== 만들기 / 수정 =====================

    private void createWorldcup() {
        JTextField tfTitle = new JTextField(30);
        JTextArea taTopic = new JTextArea(4, 30);
        JComboBox<Integer> comboBracket = new JComboBox<>(BRACKET_SIZES);
        while (showSettings("새 월드컵", tfTitle, taTopic, comboBracket)) {
            try {
                String title = checkTitle(tfTitle.getText());
                String topic = checkTopic(taTopic.getText());
                repository.insert(title, topic, (Integer) comboBracket.getSelectedItem(), Session.getMemberId());
                refreshLists();
                listTabs.setSelectedComponent(myTab);
                JOptionPane.showMessageDialog(null, "월드컵을 만들었습니다. [내가 만든 월드컵]에서 후보를 구성하세요.");
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void editWorldcup() {
        JTextField tfTitle = new JTextField(worldcup.getTitle(), 30);
        JTextArea taTopic = new JTextArea(worldcup.getTopic(), 4, 30);
        JComboBox<Integer> comboBracket = new JComboBox<>(BRACKET_SIZES);
        comboBracket.setSelectedItem(worldcup.getBracketSize());
        // 확정했거나 잠긴 월드컵은 대진 규모를 바꿀 수 없다.
        comboBracket.setEnabled(!worldcup.isLocked() && !worldcup.isConfirmed());
        while (showSettings("월드컵 정보 수정", tfTitle, taTopic, comboBracket)) {
            try {
                String title = checkTitle(tfTitle.getText());
                String topic = checkTopic(taTopic.getText());
                repository.update(worldcup.getWorldcupId(), title, topic, (Integer) comboBracket.getSelectedItem());
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private boolean showSettings(String dialogTitle, JTextField tfTitle, JTextArea taTopic,
                                 JComboBox<Integer> comboBracket) {
        taTopic.setLineWrap(true);
        JPanel form = new JPanel(new BorderLayout(5, 5));
        JPanel panN = new JPanel(new GridLayout(2, 2, 5, 5));
        panN.add(new JLabel("제목"));
        panN.add(tfTitle);
        panN.add(new JLabel("대진 규모"));
        panN.add(comboBracket);
        form.add("North", panN);
        form.add("West", new JLabel("주제  "));
        form.add("Center", new JScrollPane(taTopic));
        int answer = JOptionPane.showConfirmDialog(null, form, dialogTitle,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return answer == JOptionPane.OK_OPTION;
    }

    private String checkTitle(String title) {
        title = title.trim();
        if (title.equals("") || title.length() > 100) {
            throw new RuntimeException("제목을 1~100자로 입력하세요.");
        }
        return title;
    }

    private String checkTopic(String topic) {
        topic = topic.trim();
        if (topic.length() > 500) {
            throw new RuntimeException("주제는 500자까지 입력할 수 있습니다.");
        }
        return topic;
    }

    // ===================== 후보 구성 =====================

    // 필터 조건을 골라서 맞는 학생 버전을 모두 후보로 등록한다.
    private void extractCandidates() {
        FilterPanel filterPanel = new FilterPanel();
        filterPanel.setFilters(repository.getFilters(worldcup.getWorldcupId()));
        JPanel form = new JPanel(new BorderLayout(5, 5));
        form.add("North", new JLabel("추출하면 지금 후보와 조건이 새 결과로 바뀝니다."));
        form.add("Center", filterPanel);
        int answer = JOptionPane.showConfirmDialog(null, form, "조건으로 자동 추출",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            repository.extract(worldcup.getWorldcupId(), filterPanel.getItems(), filterPanel.getValues());
        }
    }

    // 학생 이름으로 검색해서 고른 학생 버전을 후보로 추가한다. (Ctrl/Shift로 여러 명 선택 가능)
    private void addCandidates() {
        JTextField tfName = new JTextField(15);
        JButton btnFind = new JButton("검색");
        String[] header = {"학생 버전", "학교"};
        DefaultTableModel findModel = makeModel(header);
        JTable findTable = new JTable(findModel);
        ArrayList<StudentVersion> found = new ArrayList<>();

        ActionListener findListener = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                found.clear();
                ArrayList<StudentVersion> result = catalogRepository.search(tfName.getText(),
                        new ArrayList<String>(), new ArrayList<String>());
                // 이미 후보인 학생 버전은 빼고 보여 준다.
                for (int i = 0; i < result.size(); i++) {
                    if (!isCandidate(result.get(i).getVersionId())) {
                        found.add(result.get(i));
                    }
                }
                findModel.setRowCount(found.size());
                for (int i = 0; i < found.size(); i++) {
                    findModel.setValueAt(found.get(i).getDisplayName(), i, 0);
                    findModel.setValueAt(found.get(i).getSchoolName(), i, 1);
                }
            }
        };
        btnFind.addActionListener(findListener);
        tfName.addActionListener(findListener);
        findListener.actionPerformed(null);   // 처음에는 전체 목록을 보여 준다.

        JPanel panSearch = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panSearch.add(new JLabel("학생 이름"));
        panSearch.add(tfName);
        panSearch.add(btnFind);
        JScrollPane scroll = new JScrollPane(findTable);
        scroll.setPreferredSize(new Dimension(450, 300));
        JPanel form = new JPanel(new BorderLayout(5, 5));
        form.add("North", panSearch);
        form.add("Center", scroll);

        int answer = JOptionPane.showConfirmDialog(null, form, "후보 직접 추가",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            int[] rows = findTable.getSelectedRows();
            for (int i = 0; i < rows.length; i++) {
                repository.addCandidate(worldcup.getWorldcupId(), found.get(rows[i]).getVersionId());
            }
        }
    }

    private boolean isCandidate(int versionId) {
        for (int i = 0; i < candidates.size(); i++) {
            if (candidates.get(i).getVersionId() == versionId) {
                return true;
            }
        }
        return false;
    }

    // 후보 표에서 선택한 후보를 뺀다.
    private void removeCandidates() {
        int[] rows = candidateTable.getSelectedRows();
        if (rows.length == 0) {
            throw new RuntimeException("제외할 후보를 표에서 선택하세요.");
        }
        for (int i = 0; i < rows.length; i++) {
            repository.removeCandidate(worldcup.getWorldcupId(), candidates.get(rows[i]).getCandidateId());
        }
    }

    // ===================== 도우미 =====================

    private DefaultTableModel makeModel(String[] header) {
        return new DefaultTableModel(header, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void showMessage(String message) {
        detailPanel.removeAll();
        detailPanel.add("Center", new JLabel(message, JLabel.CENTER));
        detailPanel.revalidate();
        detailPanel.repaint();
    }

    private void showError(RuntimeException ex) {
        JOptionPane.showMessageDialog(null, ex.getMessage(), "이상형 월드컵", JOptionPane.ERROR_MESSAGE);
    }
}
