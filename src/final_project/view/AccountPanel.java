package final_project.view;

import final_project.controller.MainController;
import final_project.controller.Session;
import final_project.domain.Member;
import final_project.repository.MemberRepository;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

// [내 계정] 탭: 로그인, 회원 가입, 이메일/비밀번호 변경, 로그아웃, 회원 탈퇴
// 주의: 수업 범위에 맞추어 비밀번호를 암호화하지 않고 그대로 저장한다.
public class AccountPanel extends JPanel {
    MainController controller;
    MemberRepository repository = new MemberRepository();
    JPanel content = new JPanel();   // 로그인 상태에 따라 내용을 바꿔 끼운다.

    // 로그인 화면
    JTextField tfId = new JTextField(15);
    JPasswordField pfPassword = new JPasswordField(15);
    JButton btnLogin = new JButton("로그인");
    JButton btnRegister = new JButton("회원 가입");

    // 로그인 후 화면
    JLabel lblId = new JLabel();
    JLabel lblGrade = new JLabel();
    JLabel lblEmail = new JLabel();
    JLabel lblJoined = new JLabel();
    JButton btnEmail = new JButton("이메일 변경");
    JButton btnPassword = new JButton("비밀번호 변경");
    JButton btnLogout = new JButton("로그아웃");
    JButton btnWithdraw = new JButton("회원 탈퇴");

    public AccountPanel(MainController controller) {
        this.controller = controller;
        setLayout(new FlowLayout(FlowLayout.LEFT, 30, 30));
        add(content);

        btnLogin.addActionListener(btnListener);
        btnRegister.addActionListener(btnListener);
        pfPassword.addActionListener(btnListener);   // 비밀번호 칸에서 Enter를 누르면 로그인
        btnEmail.addActionListener(btnListener);
        btnPassword.addActionListener(btnListener);
        btnLogout.addActionListener(btnListener);
        btnWithdraw.addActionListener(btnListener);

        refresh();
    }

    // 로그인 상태에 맞는 화면으로 바꾼다.
    public void refresh() {
        content.removeAll();
        Member member = Session.getMember();
        if (member == null) {
            content.setLayout(new GridLayout(4, 2, 10, 10));
            content.add(new JLabel("아이디"));
            content.add(tfId);
            content.add(new JLabel("비밀번호"));
            content.add(pfPassword);
            content.add(btnLogin);
            content.add(btnRegister);
            content.add(new JLabel("로그인하면 좋아요·즐겨찾기와 월드컵 진행 저장을 쓸 수 있습니다."));
        } else {
            lblId.setText("아이디: " + member.getMemberId());
            lblGrade.setText("등급: " + (member.isAdmin() ? "관리자" : "일반 회원"));
            lblEmail.setText("이메일: " + member.getEmail());
            lblJoined.setText("가입일: " + member.getJoinedAt());
            content.setLayout(new GridLayout(0, 1, 10, 10));
            content.add(lblId);
            content.add(lblGrade);
            content.add(lblEmail);
            content.add(lblJoined);
            content.add(btnEmail);
            content.add(btnPassword);
            content.add(btnLogout);
            content.add(btnWithdraw);
        }
        content.revalidate();
        content.repaint();
    }

    ActionListener btnListener = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            try {
                Object source = e.getSource();
                if (source == btnLogin || source == pfPassword) {
                    login();
                } else if (source == btnRegister) {
                    register();
                } else if (source == btnEmail) {
                    changeEmail();
                } else if (source == btnPassword) {
                    changePassword();
                } else if (source == btnLogout) {
                    Session.logout();
                    controller.loginChanged();
                } else if (source == btnWithdraw) {
                    withdraw();
                }
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(), "계정", JOptionPane.ERROR_MESSAGE);
            }
        }
    };

    private void login() {
        String id = tfId.getText().trim();
        String password = new String(pfPassword.getPassword());
        Member member = repository.findById(id);
        if (member == null || !member.isActive() || !member.getPassword().equals(password)) {
            throw new RuntimeException("아이디 또는 비밀번호를 확인하세요.");
        }
        Session.login(member);
        tfId.setText("");
        pfPassword.setText("");
        controller.loginChanged();
    }

    private void register() {
        JTextField tfNewId = new JTextField(15);
        JTextField tfNewEmail = new JTextField(15);
        JPasswordField pfNewPassword = new JPasswordField(15);
        JPanel form = new JPanel(new GridLayout(3, 2, 5, 5));
        form.add(new JLabel("아이디 (1~20자)"));
        form.add(tfNewId);
        form.add(new JLabel("이메일"));
        form.add(tfNewEmail);
        form.add(new JLabel("비밀번호"));
        form.add(pfNewPassword);

        int answer = JOptionPane.showConfirmDialog(null, form, "회원 가입", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        String id = tfNewId.getText().trim();
        String email = tfNewEmail.getText().trim().toLowerCase();
        String password = new String(pfNewPassword.getPassword());
        if (id.equals("") || id.length() > 20) {
            throw new RuntimeException("아이디를 1~20자로 입력하세요.");
        }
        checkEmail(email);
        if (password.equals("")) {
            throw new RuntimeException("비밀번호를 입력하세요.");
        }
        if (repository.findById(id) != null) {
            throw new RuntimeException("이미 사용 중인 아이디입니다.");
        }
        if (repository.isEmailUsed(email, id)) {
            throw new RuntimeException("이미 사용 중인 이메일입니다.");
        }
        repository.insert(id, email, password);
        JOptionPane.showMessageDialog(null, "가입했습니다. 새 계정으로 로그인하세요.");
    }

    private void changeEmail() {
        Member member = Session.getMember();
        String email = JOptionPane.showInputDialog(null, "새 이메일을 입력하세요.", member.getEmail());
        if (email == null) {   // 취소
            return;
        }
        email = email.trim().toLowerCase();
        checkEmail(email);
        if (repository.isEmailUsed(email, member.getMemberId())) {
            throw new RuntimeException("이미 사용 중인 이메일입니다.");
        }
        repository.updateEmail(member.getMemberId(), email);
        Session.login(repository.findById(member.getMemberId()));   // 바뀐 정보로 다시 읽는다.
        controller.loginChanged();
    }

    private void changePassword() {
        JPasswordField pfOld = new JPasswordField(15);
        JPasswordField pfNew = new JPasswordField(15);
        JPanel form = new JPanel(new GridLayout(2, 2, 5, 5));
        form.add(new JLabel("현재 비밀번호"));
        form.add(pfOld);
        form.add(new JLabel("새 비밀번호"));
        form.add(pfNew);

        int answer = JOptionPane.showConfirmDialog(null, form, "비밀번호 변경", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        String memberId = Session.getMemberId();
        Member member = repository.findById(memberId);
        if (!member.getPassword().equals(new String(pfOld.getPassword()))) {
            throw new RuntimeException("현재 비밀번호를 확인하세요.");
        }
        String newPassword = new String(pfNew.getPassword());
        if (newPassword.equals("")) {
            throw new RuntimeException("새 비밀번호를 입력하세요.");
        }
        repository.updatePassword(memberId, newPassword);
        JOptionPane.showMessageDialog(null, "비밀번호를 변경했습니다.");
    }

    private void withdraw() {
        JPasswordField pfCheck = new JPasswordField(15);
        JPanel form = new JPanel(new GridLayout(2, 1, 5, 5));
        form.add(new JLabel("탈퇴하면 계정을 쓸 수 없고 공개한 월드컵은 비공개로 바뀝니다. 현재 비밀번호:"));
        form.add(pfCheck);

        int answer = JOptionPane.showConfirmDialog(null, form, "회원 탈퇴", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        String memberId = Session.getMemberId();
        Member member = repository.findById(memberId);
        if (!member.getPassword().equals(new String(pfCheck.getPassword()))) {
            throw new RuntimeException("현재 비밀번호를 확인하세요.");
        }
        repository.withdraw(memberId);
        Session.logout();
        controller.loginChanged();
        JOptionPane.showMessageDialog(null, "탈퇴했습니다.");
    }

    // 이메일 형식을 간단히 확인한다. (@가 있고, @ 뒤에 .이 있어야 한다)
    private void checkEmail(String email) {
        int at = email.indexOf("@");
        if (at <= 0 || email.indexOf(".", at) < at + 2 || email.endsWith(".") || email.contains(" ")) {
            throw new RuntimeException("이메일 형식을 확인하세요.");
        }
    }
}
