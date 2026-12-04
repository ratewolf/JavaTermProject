package final_project.view;

import final_project.controller.Session;
import final_project.domain.StudentVersion;
import final_project.repository.CatalogRepository;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// [학생 도감] 탭: 학생 검색 / 좋아요·즐겨찾기(회원) / 학생 데이터 관리(관리자)
public class CatalogPanel extends JPanel {
    static final int PAGE_SIZE = 12;    // 한 페이지에 보여 줄 학생 수

    CatalogRepository repository = new CatalogRepository();
    JTabbedPane innerTabs = new JTabbedPane();

    // 학생 검색 탭
    JPanel searchTab = new JPanel(new BorderLayout(5, 5));
    JTextField tfKeyword = new JTextField(20);
    JButton btnSearch = new JButton("검색");
    JButton btnReset = new JButton("필터 초기화");
    FilterPanel filterPanel = new FilterPanel();
    JPanel searchCards = new JPanel(new GridLayout(0, 4, 8, 8));
    JButton btnPrev = new JButton("이전");
    JButton btnNext = new JButton("다음");
    JLabel lblPage = new JLabel(" ");
    ArrayList<StudentVersion> searchList = new ArrayList<>();
    int page = 0;

    // 좋아요·즐겨찾기 탭
    JPanel markTab = new JPanel(new BorderLayout(5, 5));
    JComboBox<String> comboMark = new JComboBox<>(CatalogRepository.MARK_NAMES);
    JButton btnMarkRefresh = new JButton("새로고침");
    JPanel markCards = new JPanel(new GridLayout(0, 4, 8, 8));
    JLabel lblMark = new JLabel(" ");

    // 학생 데이터 관리 탭 (관리자)
    CatalogAdminPanel adminPanel;

    public CatalogPanel() {
        setLayout(new BorderLayout());

        // ----- 학생 검색 탭 -----
        JPanel panSearchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panSearchBar.add(new JLabel("학생 이름: "));
        panSearchBar.add(tfKeyword);
        panSearchBar.add(btnSearch);
        panSearchBar.add(btnReset);

        JPanel panN = new JPanel(new BorderLayout());
        panN.add("North", panSearchBar);
        panN.add("Center", filterPanel);

        JPanel panS = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panS.add(btnPrev);
        panS.add(btnNext);
        panS.add(lblPage);

        searchTab.add("North", panN);
        searchTab.add("Center", makeScroll(searchCards));
        searchTab.add("South", panS);

        // ----- 좋아요·즐겨찾기 탭 -----
        JPanel panMarkBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panMarkBar.add(comboMark);
        panMarkBar.add(btnMarkRefresh);
        markTab.add("North", panMarkBar);
        markTab.add("Center", makeScroll(markCards));
        markTab.add("South", lblMark);

        adminPanel = new CatalogAdminPanel(this);

        innerTabs.add("학생 검색", searchTab);
        add("Center", innerTabs);

        btnSearch.addActionListener(btnListener);
        tfKeyword.addActionListener(btnListener);   // 검색어 칸에서 Enter
        btnReset.addActionListener(btnListener);
        btnPrev.addActionListener(btnListener);
        btnNext.addActionListener(btnListener);
        comboMark.addActionListener(btnListener);
        btnMarkRefresh.addActionListener(btnListener);

        search();
    }

    ActionListener btnListener = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            Object source = e.getSource();
            if (source == btnSearch || source == tfKeyword) {
                search();
            } else if (source == btnReset) {
                filterPanel.reset();
                search();
            } else if (source == btnPrev) {
                page--;
                showSearchPage();
            } else if (source == btnNext) {
                page++;
                showSearchPage();
            } else if (source == comboMark || source == btnMarkRefresh) {
                loadMarks();
            }
        }
    };

    // 로그인 상태에 따라 [좋아요·즐겨찾기], [학생 데이터 관리] 탭을 보이거나 숨긴다.
    public void refreshLogin() {
        innerTabs.remove(markTab);
        innerTabs.remove(adminPanel);
        if (Session.isLogin()) {
            innerTabs.add("좋아요 · 즐겨찾기", markTab);
            loadMarks();
        }
        if (Session.isAdmin()) {
            innerTabs.add("학생 데이터 관리", adminPanel);
            adminPanel.loadContext();
        }
    }

    // 관리자가 데이터를 바꾸면 필터 선택지와 검색 결과를 새로 읽는다.
    public void catalogChanged() {
        filterPanel.loadOptions();
        search();
    }

    public void search() {
        try {
            searchList = repository.search(tfKeyword.getText(), filterPanel.getItems(), filterPanel.getValues());
            page = 0;
            showSearchPage();
        } catch (RuntimeException ex) {
            searchList = new ArrayList<>();
            searchCards.removeAll();
            searchCards.revalidate();
            searchCards.repaint();
            btnPrev.setEnabled(false);
            btnNext.setEnabled(false);
            lblPage.setText(ex.getMessage());
        }
    }

    // searchList 중에서 현재 페이지에 해당하는 학생만 카드로 보여 준다.
    private void showSearchPage() {
        searchCards.removeAll();
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, searchList.size());
        for (int i = start; i < end; i++) {
            searchCards.add(makeCard(searchList.get(i), -1));
        }
        searchCards.revalidate();
        searchCards.repaint();

        btnPrev.setEnabled(page > 0);
        btnNext.setEnabled(end < searchList.size());
        if (searchList.size() == 0) {
            lblPage.setText("조건에 맞는 학생 버전이 없습니다.");
        } else {
            int lastPage = (searchList.size() - 1) / PAGE_SIZE + 1;
            lblPage.setText((page + 1) + " / " + lastPage + " 페이지 · 전체 " + searchList.size() + "건");
        }
    }

    public void loadMarks() {
        if (!Session.isLogin()) {
            return;
        }
        int markIndex = comboMark.getSelectedIndex();
        markCards.removeAll();
        try {
            ArrayList<StudentVersion> markList = repository.getMarkedVersions(markIndex, Session.getMemberId());
            for (int i = 0; i < markList.size(); i++) {
                markCards.add(makeCard(markList.get(i), markIndex));
            }
            if (markList.size() == 0) {
                lblMark.setText(CatalogRepository.MARK_NAMES[markIndex] + " 목록이 비어 있습니다.");
            } else {
                lblMark.setText(markList.size() + "건");
            }
        } catch (RuntimeException ex) {
            lblMark.setText(ex.getMessage());
        }
        markCards.revalidate();
        markCards.repaint();
    }

    // 학생 카드 한 장: 이미지, 이름, 학교, [상세 보기] 버튼
    // markIndex가 0 이상이면 [등록 취소] 버튼도 넣는다. (좋아요·즐겨찾기 탭)
    private JPanel makeCard(StudentVersion version, int markIndex) {
        JPanel card = new JPanel(new BorderLayout(3, 3));
        card.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        JLabel lblImage = ImageLoader.makeImageLabel(version.getImageUrl(), "이미지 없음", 150, 120);
        card.add("Center", lblImage);

        JPanel panInfo = new JPanel(new GridLayout(0, 1, 2, 2));
        panInfo.add(new JLabel(version.getDisplayName(), JLabel.CENTER));
        panInfo.add(new JLabel(version.getSchoolName(), JLabel.CENTER));

        JButton btnDetail = new JButton("상세 보기");
        btnDetail.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    new StudentDetailFrame(version.getVersionId());
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(null, ex.getMessage(), "학생 상세", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        panInfo.add(btnDetail);

        if (markIndex >= 0) {
            JButton btnCancel = new JButton("등록 취소");
            btnCancel.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    repository.removeMark(markIndex, Session.getMemberId(), version.getVersionId());
                    loadMarks();
                }
            });
            panInfo.add(btnCancel);
        }
        card.add("South", panInfo);
        return card;
    }

    // 카드 패널을 스크롤 안에 넣는다. (카드가 위쪽부터 채워지도록 North에 둔다)
    private JScrollPane makeScroll(JPanel cards) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add("North", cards);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }
}
