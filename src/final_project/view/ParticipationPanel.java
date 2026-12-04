package final_project.view;

import final_project.controller.MainController;
import final_project.controller.Session;
import final_project.domain.Candidate;
import final_project.domain.Game;
import final_project.domain.Match;
import final_project.domain.ParticipationRecord;
import final_project.domain.Worldcup;
import final_project.repository.ParticipationRepository;
import final_project.repository.WorldcupRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// [참여 및 결과] 탭: 월드컵 진행 화면, 결과 화면, 참여 기록, 공유 링크 열기
public class ParticipationPanel extends JPanel {
    MainController controller;
    ParticipationRepository repository = new ParticipationRepository();
    WorldcupRepository worldcupRepository = new WorldcupRepository();

    JButton btnHistory = new JButton("참여 기록");
    JButton btnOpenLink = new JButton("공유 링크 열기");
    JPanel content = new JPanel(new BorderLayout(10, 10));   // 상황에 따라 내용을 바꿔 끼운다.
    Game game;   // 지금 진행 중인 게임 (비회원 게임은 recordId가 0)

    public ParticipationPanel(MainController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(10, 10));

        JPanel panN = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panN.add(btnHistory);
        panN.add(btnOpenLink);
        add("North", panN);
        add("Center", content);

        btnHistory.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showHistory();
            }
        });
        btnOpenLink.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String link = JOptionPane.showInputDialog(null, "공유받은 결과 링크를 입력하세요.", "공유 링크 열기",
                        JOptionPane.QUESTION_MESSAGE);
                if (link != null) {
                    openSharedLink(link);
                }
            }
        });

        showWelcome();
    }

    public void refreshLogin() {
        game = null;
        showWelcome();
    }

    private void showWelcome() {
        String text = "월드컵 탭에서 월드컵을 골라 [참여하기]를 누르세요.";
        if (!Session.isLogin()) {
            text += " (비회원 진행은 저장되지 않습니다)";
        }
        setContent(new JLabel(text, JLabel.CENTER));
    }

    // content 영역을 새 화면으로 바꾼다.
    private void setContent(JComponent component) {
        content.removeAll();
        content.add("Center", component);
        content.revalidate();
        content.repaint();
    }

    private void showError(RuntimeException ex) {
        JOptionPane.showMessageDialog(null, ex.getMessage(), "참여 및 결과", JOptionPane.ERROR_MESSAGE);
    }

    // ===================== 게임 시작 =====================

    public void play(Worldcup worldcup) {
        try {
            checkPlayable(worldcup);
            ArrayList<Candidate> candidates = worldcupRepository.getCandidates(worldcup.getWorldcupId());
            if (candidates.size() != worldcup.getBracketSize()) {
                throw new RuntimeException("후보 수가 대진 규모와 맞지 않습니다.");
            }

            if (!Session.isLogin()) {
                // 비회원: DB에 저장하지 않고 메모리에서만 진행한다.
                game = new Game();
                game.setWorldcupId(worldcup.getWorldcupId());
                game.setTitle(worldcup.getTitle());
                game.setMatches(Game.makeFirstRound(candidates));
                showGame();
                return;
            }

            String memberId = Session.getMemberId();
            int recordId = repository.findInProgressRecord(memberId, worldcup.getWorldcupId());
            if (recordId != 0) {
                String[] options = {"이어서 진행", "기록 삭제 후 새로 시작", "취소"};
                int answer = JOptionPane.showOptionDialog(null, "이 월드컵에 진행 중인 기록이 있습니다.", "월드컵 참여",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                if (answer == 1) {
                    repository.deleteRecord(recordId);
                    recordId = 0;
                } else if (answer != 0) {
                    return;
                }
            }
            if (recordId == 0) {
                recordId = repository.start(memberId, worldcup.getWorldcupId(), candidates);
            }
            game = repository.loadGame(recordId);
            showGame();
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    // 후보 구성이 확정되었고, 공개 월드컵이거나 내가 만든 월드컵이어야 참여할 수 있다.
    private void checkPlayable(Worldcup worldcup) {
        Worldcup latest = worldcupRepository.findById(worldcup.getWorldcupId());   // 최신 상태로 다시 확인
        boolean mine = Session.isLogin() && latest.getMemberId().equals(Session.getMemberId());
        if (!latest.isConfirmed() || !(latest.isPublic() || mine)) {
            throw new RuntimeException("지금은 참여할 수 없는 월드컵입니다.");
        }
    }

    // ===================== 게임 진행 =====================

    private void showGame() {
        if (game.getWinner() != null) {
            showResult(game, true);
            return;
        }
        Match match = game.getCurrentMatch();

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel panN = new JPanel(new GridLayout(0, 1, 3, 3));
        JLabel lblTitle = new JLabel(game.getTitle(), JLabel.CENTER);
        lblTitle.setFont(new Font("맑은 고딕", Font.BOLD, 22));
        panN.add(lblTitle);
        panN.add(new JLabel(match.getRoundName() + " · 대결 " + match.getMatchOrder() + " / "
                + match.getRoundSize() / 2, JLabel.CENTER));
        if (game.getRecordId() == 0) {
            panN.add(new JLabel("비회원 진행은 저장되지 않습니다.", JLabel.CENTER));
        }
        panel.add("North", panN);

        JPanel panChoices = new JPanel(new GridLayout(1, 2, 20, 0));
        panChoices.add(makeChoicePanel(match, match.getFirst()));
        panChoices.add(makeChoicePanel(match, match.getSecond()));
        panel.add("Center", panChoices);

        setContent(panel);
    }

    // 후보 한 명: 이름, 학교, 이미지, [선택] 버튼
    private JPanel makeChoicePanel(Match match, Candidate candidate) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        JPanel panName = new JPanel(new GridLayout(2, 1));
        JLabel lblName = new JLabel(candidate.getDisplayName(), JLabel.CENTER);
        lblName.setFont(new Font("맑은 고딕", Font.BOLD, 18));
        panName.add(lblName);
        panName.add(new JLabel(candidate.getSchoolName(), JLabel.CENTER));
        panel.add("North", panName);
        panel.add("Center", ImageLoader.makeImageLabel(candidate.getImageUrl(), "이미지 없음", 320, 300));

        JButton btnSelect = new JButton("선택");
        btnSelect.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                choose(match, candidate);
            }
        });
        panel.add("South", btnSelect);
        return panel;
    }

    private void choose(Match match, Candidate candidate) {
        ArrayList<Match> nextRound = game.choose(match, candidate);
        if (game.getRecordId() != 0) {
            // 회원 게임: 선택할 때마다 DB에 저장하고, 저장된 내용으로 다시 읽는다.
            try {
                repository.saveChoice(game, match, nextRound);
            } catch (RuntimeException ex) {
                showError(ex);
            }
            game = repository.loadGame(game.getRecordId());
            if (game.getWinner() != null) {
                controller.worldcupChanged();   // 월드컵 목록의 완료 기록 수 갱신
            }
        }
        showGame();
    }

    // ===================== 결과 =====================

    // myRecord가 true면 내 기록이므로 [결과 공유] 버튼을 보여 준다. (회원 기록일 때만)
    private void showResult(Game result, boolean myRecord) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        Candidate winner = result.getWinner();
        JPanel panN = new JPanel(new BorderLayout(10, 10));
        panN.add("West", ImageLoader.makeImageLabel(winner.getImageUrl(), "이미지 없음", 150, 130));
        JPanel panText = new JPanel(new GridLayout(0, 1, 3, 3));
        JLabel lblTitle = new JLabel(result.getTitle());
        lblTitle.setFont(new Font("맑은 고딕", Font.BOLD, 22));
        panText.add(lblTitle);
        panText.add(new JLabel("우승: " + winner.getDisplayName() + " (" + winner.getSchoolName() + ")"));
        panN.add("Center", panText);
        panel.add("North", panN);

        String[] header = {"라운드", "대결", "첫째 후보", "둘째 후보", "승리 후보"};
        DefaultTableModel model = makeModel(header);
        ArrayList<Match> matches = result.getMatches();
        model.setRowCount(matches.size());
        for (int i = 0; i < matches.size(); i++) {
            Match m = matches.get(i);
            model.setValueAt(m.getRoundName(), i, 0);
            model.setValueAt(m.getMatchOrder(), i, 1);
            model.setValueAt(m.getFirst().getDisplayName(), i, 2);
            model.setValueAt(m.getSecond().getDisplayName(), i, 3);
            model.setValueAt(m.getWinner().getDisplayName(), i, 4);
        }
        panel.add("Center", new JScrollPane(new JTable(model)));

        if (myRecord && result.getRecordId() != 0) {
            panel.add("South", makeSharePanel(result));
        }
        setContent(panel);
    }

    // 결과 공유 버튼과 공유 링크 칸
    private JPanel makeSharePanel(Game result) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        String token = repository.getShareToken(result.getRecordId());
        if (token == null) {
            JButton btnShare = new JButton("결과 공유");
            btnShare.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    try {
                        repository.share(result);
                        showResult(result, true);
                    } catch (RuntimeException ex) {
                        showError(ex);
                    }
                }
            });
            panel.add(btnShare);
        } else {
            JTextField tfLink = new JTextField(ParticipationRepository.LINK_PREFIX + token, 35);
            tfLink.setEditable(false);   // 복사는 가능하다. (Ctrl+A, Ctrl+C)
            JButton btnUnshare = new JButton("공유 해제");
            btnUnshare.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    repository.unshare(result.getRecordId());
                    showResult(result, true);
                }
            });
            panel.add(new JLabel("공유 링크:"));
            panel.add(tfLink);
            panel.add(btnUnshare);
        }
        return panel;
    }

    public void openSharedLink(String link) {
        try {
            int recordId = repository.findSharedRecord(link);
            if (recordId == 0) {
                throw new RuntimeException("이 공유 결과를 열 수 없습니다. 링크를 확인하세요.");
            }
            showResult(repository.loadGame(recordId), false);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    // ===================== 참여 기록 =====================

    private void showHistory() {
        if (!Session.isLogin()) {
            setContent(new JLabel("참여 기록을 보려면 로그인하세요.", JLabel.CENTER));
            return;
        }
        ArrayList<ParticipationRecord> all;
        try {
            all = repository.getHistory(Session.getMemberId());
        } catch (RuntimeException ex) {
            showError(ex);
            return;
        }
        // 진행 중 / 완료 기록으로 나눈다.
        ArrayList<ParticipationRecord> inProgress = new ArrayList<>();
        ArrayList<ParticipationRecord> completed = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isCompleted()) {
                completed.add(all.get(i));
            } else {
                inProgress.add(all.get(i));
            }
        }

        JTabbedPane tabs = new JTabbedPane();
        tabs.add("진행 중 (" + inProgress.size() + ")", makeInProgressTab(inProgress));
        tabs.add("완료 (" + completed.size() + ")", makeCompletedTab(completed));
        setContent(tabs);
    }

    private JPanel makeInProgressTab(ArrayList<ParticipationRecord> records) {
        String[] header = {"월드컵", "시작", "마지막 저장"};
        DefaultTableModel model = makeModel(header);
        model.setRowCount(records.size());
        for (int i = 0; i < records.size(); i++) {
            model.setValueAt(records.get(i).getTitle(), i, 0);
            model.setValueAt(records.get(i).getStartedAt(), i, 1);
            model.setValueAt(records.get(i).getLastSavedAt(), i, 2);
        }
        JTable table = new JTable(model);

        JButton btnResume = new JButton("이어서 진행");
        btnResume.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) {
                    JOptionPane.showMessageDialog(null, "참여 기록을 선택하세요.");
                    return;
                }
                try {
                    checkPlayable(worldcupRepository.findById(records.get(row).getWorldcupId()));
                    game = repository.loadGame(records.get(row).getRecordId());
                    showGame();
                } catch (RuntimeException ex) {
                    showError(ex);
                }
            }
        });
        JButton btnDelete = new JButton("진행 기록 삭제");
        btnDelete.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) {
                    JOptionPane.showMessageDialog(null, "참여 기록을 선택하세요.");
                    return;
                }
                int answer = JOptionPane.showConfirmDialog(null, "이 진행 기록을 삭제할까요?", "진행 기록 삭제",
                        JOptionPane.OK_CANCEL_OPTION);
                if (answer == JOptionPane.OK_OPTION) {
                    repository.deleteRecord(records.get(row).getRecordId());
                    showHistory();
                }
            }
        });
        return makeTablePanel(table, btnResume, btnDelete);
    }

    private JPanel makeCompletedTab(ArrayList<ParticipationRecord> records) {
        String[] header = {"월드컵", "시작", "완료", "우승", "공유"};
        DefaultTableModel model = makeModel(header);
        model.setRowCount(records.size());
        for (int i = 0; i < records.size(); i++) {
            ParticipationRecord r = records.get(i);
            model.setValueAt(r.getTitle(), i, 0);
            model.setValueAt(r.getStartedAt(), i, 1);
            model.setValueAt(r.getCompletedAt(), i, 2);
            model.setValueAt(r.getChampionName(), i, 3);
            model.setValueAt(r.getShared().equals("Y") ? "공유 중" : "-", i, 4);
        }
        JTable table = new JTable(model);

        JButton btnResult = new JButton("결과 보기");
        btnResult.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) {
                    JOptionPane.showMessageDialog(null, "참여 기록을 선택하세요.");
                    return;
                }
                try {
                    showResult(repository.loadGame(records.get(row).getRecordId()), true);
                } catch (RuntimeException ex) {
                    showError(ex);
                }
            }
        });
        return makeTablePanel(table, btnResult, null);
    }

    // 표 + 아래쪽 버튼 (button2는 없을 수도 있다)
    private JPanel makeTablePanel(JTable table, JButton button1, JButton button2) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add("Center", new JScrollPane(table));
        JPanel panS = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panS.add(button1);
        if (button2 != null) {
            panS.add(button2);
        }
        panel.add("South", panS);
        return panel;
    }

    private DefaultTableModel makeModel(String[] header) {
        return new DefaultTableModel(header, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
