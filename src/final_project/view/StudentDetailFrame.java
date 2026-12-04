package final_project.view;

import final_project.controller.Session;
import final_project.domain.AltName;
import final_project.domain.Choice;
import final_project.domain.Student;
import final_project.domain.StudentVersion;
import final_project.repository.CatalogRepository;
import final_project.view.center.SetFrame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// 학생 버전 한 개의 상세 정보를 보여 주는 창
public class StudentDetailFrame extends JFrame {
    CatalogRepository repository = new CatalogRepository();
    StudentVersion version;
    Student student;

    public StudentDetailFrame(int versionId) {
        version = repository.getVersion(versionId);
        student = repository.getStudent(version.getStudentId());
        setLayout(new BorderLayout(10, 10));

        // ----- 위쪽: 이미지 + 버전 정보 -----
        JPanel panN = new JPanel(new BorderLayout(10, 10));
        panN.add("West", ImageLoader.makeImageLabel(version.getImageUrl(), "이미지 없음", 180, 170));
        JPanel panVersion = new JPanel(new GridLayout(0, 1, 3, 3));
        JLabel lblName = new JLabel(version.getDisplayName());
        lblName.setFont(new Font("맑은 고딕", Font.BOLD, 20));
        panVersion.add(lblName);
        String versionText = "버전: " + version.getVersionName();
        if (version.getIsDefault().equals("Y")) {
            versionText += " (기본)";
        }
        panVersion.add(new JLabel(versionText));
        panVersion.add(new JLabel("역할: " + version.getRole()));
        panVersion.add(new JLabel("포지션: " + version.getPosition()));
        panVersion.add(new JLabel("공격 타입: " + version.getAttackType()));
        panVersion.add(new JLabel("방어 타입: " + version.getDefenseType()));
        panVersion.add(new JLabel("무기 종류: " + version.getWeaponType()));
        panN.add("Center", panVersion);
        add("North", panN);

        // ----- 가운데: 학생 프로필 -----
        JPanel panProfile = new JPanel(new GridLayout(0, 2, 5, 5));
        panProfile.setBorder(BorderFactory.createTitledBorder("학생 프로필"));
        panProfile.add(new JLabel("한국어 명칭: " + text(student.getNameKo())));
        panProfile.add(new JLabel("원어 명칭: " + text(student.getNameOriginal())));
        panProfile.add(new JLabel("학년: " + number(student.getGrade())));
        panProfile.add(new JLabel("나이: " + number(student.getAge())));
        panProfile.add(new JLabel("생일: " + text(student.getBirthday())));
        panProfile.add(new JLabel("키: " + number(student.getHeight())));
        panProfile.add(new JLabel("성우: " + text(student.getVoiceActor())));
        panProfile.add(new JLabel("머리색: " + text(student.getHairColor())));
        panProfile.add(new JLabel("눈색: " + text(student.getEyeColor())));
        panProfile.add(new JLabel(""));

        // 학교, 동아리 버튼을 누르면 소속 학생 목록을 보여 준다.
        JButton btnSchool = new JButton("학교: " + student.getSchoolName());
        btnSchool.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showGroup("SCHOOL", student.getSchoolId(), student.getSchoolName());
            }
        });
        panProfile.add(btnSchool);
        if (student.getClubId() != 0) {
            JButton btnClub = new JButton("동아리: " + student.getClubName());
            btnClub.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    showGroup("CLUB", student.getClubId(), student.getClubName());
                }
            });
            panProfile.add(btnClub);
        } else {
            panProfile.add(new JLabel("동아리: 미등록"));
        }
        add("Center", panProfile);

        // ----- 아래쪽: 대체 명칭, 다른 버전, 좋아요/즐겨찾기 -----
        JPanel panS = new JPanel(new GridLayout(0, 1, 5, 5));

        ArrayList<AltName> altNames = repository.getAltNames(student.getStudentId());
        String altText = "대체 명칭: ";
        if (altNames.size() == 0) {
            altText += "없음";
        }
        for (int i = 0; i < altNames.size(); i++) {
            if (i > 0) {
                altText += ", ";
            }
            altText += altNames.get(i).getName() + "(" + altNames.get(i).getNameType() + ")";
        }
        panS.add(new JLabel(altText));

        JPanel panOther = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panOther.add(new JLabel("다른 버전: "));
        ArrayList<StudentVersion> versions = repository.getVersionsOfStudent(student.getStudentId());
        for (int i = 0; i < versions.size(); i++) {
            StudentVersion other = versions.get(i);
            if (other.getVersionId() == version.getVersionId()) {
                continue;
            }
            JButton btnOther = new JButton(other.getDisplayName());
            btnOther.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    new StudentDetailFrame(other.getVersionId());
                    dispose();   // 지금 창은 닫는다.
                }
            });
            panOther.add(btnOther);
        }
        panS.add(panOther);

        if (Session.isLogin()) {
            JPanel panMark = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            for (int i = 0; i < CatalogRepository.MARK_NAMES.length; i++) {
                panMark.add(makeMarkButton(i));
            }
            panS.add(panMark);
        }
        add("South", panS);

        SetFrame.setSubFrame(this, version.getDisplayName(), 620, 620);
    }

    // [좋아요 등록]/[좋아요 취소] 처럼 누를 때마다 바뀌는 버튼
    private JButton makeMarkButton(int markIndex) {
        String markName = CatalogRepository.MARK_NAMES[markIndex];
        boolean marked = repository.hasMark(markIndex, Session.getMemberId(), version.getVersionId());
        JButton button = new JButton(markName + (marked ? " 취소" : " 등록"));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    String memberId = Session.getMemberId();
                    if (repository.hasMark(markIndex, memberId, version.getVersionId())) {
                        repository.removeMark(markIndex, memberId, version.getVersionId());
                        button.setText(markName + " 등록");
                    } else {
                        repository.addMark(markIndex, memberId, version.getVersionId());
                        button.setText(markName + " 취소");
                    }
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(null, ex.getMessage(), markName, JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        return button;
    }

    // 학교(또는 동아리)에 속한 동아리와 학생 이름을 대화 상자로 보여 준다.
    private void showGroup(String item, int id, String name) {
        String message = "";
        if (item.equals("SCHOOL")) {
            ArrayList<Choice> clubs = repository.getClubsOfSchool(id);
            message += "[소속 동아리]\n";
            for (int i = 0; i < clubs.size(); i++) {
                message += clubs.get(i).getLabel() + "\n";
            }
            if (clubs.size() == 0) {
                message += "등록된 동아리가 없습니다.\n";
            }
            message += "\n";
        }
        ArrayList<Choice> students = repository.getStudentsOf(item, id);
        message += "[소속 학생]\n";
        for (int i = 0; i < students.size(); i++) {
            message += students.get(i).getLabel() + "\n";
        }
        JOptionPane.showMessageDialog(this, message, name, JOptionPane.INFORMATION_MESSAGE);
    }

    private String text(String value) {
        if (value == null || value.equals("")) {
            return "미등록";
        }
        return value;
    }

    private String number(int value) {
        if (value == 0) {
            return "미등록";
        }
        return String.valueOf(value);
    }
}
