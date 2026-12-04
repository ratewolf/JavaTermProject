package final_project.controller;

import final_project.domain.Member;
import final_project.domain.Worldcup;
import final_project.view.AccountPanel;
import final_project.view.CatalogPanel;
import final_project.view.ParticipationPanel;
import final_project.view.WorldcupPanel;
import final_project.view.center.SetFrame;

import javax.swing.*;
import java.awt.*;

// 프로그램의 메인 창. 탭 4개(학생 도감, 이상형 월드컵, 참여 및 결과, 내 계정)를 가진다.
public class MainController extends JFrame {
    JTabbedPane tabbedPane = new JTabbedPane(JTabbedPane.TOP);
    JLabel lblLogin = new JLabel("비회원  ");
    CatalogPanel catalogPanel;
    WorldcupPanel worldcupPanel;
    ParticipationPanel participationPanel;
    AccountPanel accountPanel;

    public MainController() {
        // 위쪽 제목 줄
        JPanel panN = new JPanel(new BorderLayout());
        panN.setBackground(new Color(20, 45, 77));
        JLabel lblTitle = new JLabel("  Pick Your Character · Blue Archive");
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(new Font("맑은 고딕", Font.BOLD, 22));
        lblTitle.setPreferredSize(new Dimension(500, 55));
        lblLogin.setForeground(Color.WHITE);
        panN.add("West", lblTitle);
        panN.add("East", lblLogin);
        add("North", panN);

        // 각 탭 화면. 화면끼리 연결이 필요할 때를 위해 this(메인 창)를 넘겨준다.
        catalogPanel = new CatalogPanel();
        worldcupPanel = new WorldcupPanel(this);
        participationPanel = new ParticipationPanel(this);
        accountPanel = new AccountPanel(this);

        tabbedPane.add("학생 도감", catalogPanel);
        tabbedPane.add("이상형 월드컵", worldcupPanel);
        tabbedPane.add("참여 및 결과", participationPanel);
        tabbedPane.add("내 계정", accountPanel);
        add("Center", tabbedPane);

        SetFrame.setFrame(this, "Pick Your Character · Blue Archive", 1200, 800);
    }

    // 로그인, 로그아웃, 탈퇴 후에 호출해서 모든 화면을 새 로그인 상태에 맞춘다.
    public void loginChanged() {
        Member member = Session.getMember();
        if (member == null) {
            lblLogin.setText("비회원  ");
        } else if (member.isAdmin()) {
            lblLogin.setText(member.getMemberId() + " · 관리자  ");
        } else {
            lblLogin.setText(member.getMemberId() + " · 회원  ");
        }
        accountPanel.refresh();
        catalogPanel.refreshLogin();
        worldcupPanel.refreshLogin();
        participationPanel.refreshLogin();
    }

    // 월드컵 화면에서 [참여하기]를 누르면 참여 탭으로 옮겨서 게임을 시작한다.
    public void playWorldcup(Worldcup worldcup) {
        tabbedPane.setSelectedComponent(participationPanel);
        participationPanel.play(worldcup);
    }

    // 프로그램 실행 인수로 공유 링크를 받았을 때 결과를 바로 연다.
    public void openSharedLink(String link) {
        tabbedPane.setSelectedComponent(participationPanel);
        participationPanel.openSharedLink(link);
    }

    // 게임이 끝나면 월드컵 목록의 참여 수를 새로 고친다.
    public void worldcupChanged() {
        worldcupPanel.refreshLists();
    }
}
