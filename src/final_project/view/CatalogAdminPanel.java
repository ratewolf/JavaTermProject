package final_project.view;

import final_project.domain.AltName;
import final_project.domain.Choice;
import final_project.domain.Student;
import final_project.domain.StudentVersion;
import final_project.repository.CatalogRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// [학생 데이터 관리] 탭 (관리자 전용)
// 학교, 동아리, 학생, 학생 버전, 대체 명칭, 허용값을 등록/수정/삭제한다.
public class CatalogAdminPanel extends JPanel {
    // 관리 항목 번호
    static final int SCHOOL = 0, CLUB = 1, STUDENT = 2, VERSION = 3, ALT_NAME = 4, VALUE = 5;
    String[] sectionNames = {"학교", "동아리", "학생", "학생 버전", "대체 명칭", "허용값"};
    // 관리자가 값을 추가/수정할 수 있는 허용값 항목
    String[] valueFields = {"HAIR_COLOR", "EYE_COLOR", "ROLE", "POSITION", "ATTACK_TYPE", "DEFENSE_TYPE", "WEAPON_TYPE"};
    String[] valueLabels = {"머리색", "눈색", "역할", "포지션", "공격 타입", "방어 타입", "무기 종류"};

    CatalogPanel catalogPanel;
    CatalogRepository repository = new CatalogRepository();

    JComboBox<String> comboSection = new JComboBox<>(sectionNames);
    JLabel lblContext = new JLabel("학생");
    JComboBox<Choice> comboContext = new JComboBox<>();   // 학생 버전/대체 명칭: 학생 선택, 허용값: 항목 선택
    JButton btnRefresh = new JButton("새로고침");
    DefaultTableModel model;
    JTable table;
    ArrayList<Choice> rows = new ArrayList<>();
    JButton btnInsert = new JButton("등록");
    JButton btnUpdate = new JButton("수정");
    JButton btnDelete = new JButton("삭제");
    JLabel lblStatus = new JLabel(" ");
    boolean loading = false;   // 콤보박스를 채우는 동안에는 이벤트를 무시한다.

    public CatalogAdminPanel(CatalogPanel catalogPanel) {
        this.catalogPanel = catalogPanel;
        setLayout(new BorderLayout(5, 5));

        JPanel panN = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panN.add(new JLabel("관리 항목: "));
        panN.add(comboSection);
        panN.add(lblContext);
        panN.add(comboContext);
        panN.add(btnRefresh);
        add("North", panN);

        String[] header = {"번호", "이름"};
        model = new DefaultTableModel(header, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(500);
        add("Center", new JScrollPane(table));

        JPanel panS = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panS.add(btnInsert);
        panS.add(btnUpdate);
        panS.add(btnDelete);
        panS.add(lblStatus);
        add("South", panS);

        comboSection.addActionListener(btnListener);
        comboContext.addActionListener(btnListener);
        btnRefresh.addActionListener(btnListener);
        btnInsert.addActionListener(btnListener);
        btnUpdate.addActionListener(btnListener);
        btnDelete.addActionListener(btnListener);
    }

    ActionListener btnListener = new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            Object source = e.getSource();
            try {
                if (source == comboSection || source == btnRefresh) {
                    loadContext();
                } else if (source == comboContext) {
                    if (!loading) {
                        loadRows();
                    }
                } else if (source == btnInsert) {
                    edit(null);
                } else if (source == btnUpdate) {
                    edit(getSelectedRow());
                } else if (source == btnDelete) {
                    delete(getSelectedRow());
                }
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    };

    // 관리 항목에 맞게 두 번째 콤보박스(학생 또는 허용값 항목)를 채운다.
    public void loadContext() {
        int section = comboSection.getSelectedIndex();
        loading = true;
        comboContext.removeAllItems();
        if (section == VERSION || section == ALT_NAME) {
            lblContext.setText("학생");
            ArrayList<Choice> students = repository.getStudents();
            for (int i = 0; i < students.size(); i++) {
                comboContext.addItem(students.get(i));
            }
        } else if (section == VALUE) {
            lblContext.setText("항목");
            for (int i = 0; i < valueFields.length; i++) {
                comboContext.addItem(new Choice(valueFields[i], valueLabels[i]));
            }
        }
        loading = false;
        boolean needContext = section == VERSION || section == ALT_NAME || section == VALUE;
        lblContext.setVisible(needContext);
        comboContext.setVisible(needContext);
        loadRows();
    }

    // 표에 목록을 채운다.
    private void loadRows() {
        int section = comboSection.getSelectedIndex();
        rows = new ArrayList<>();
        Choice context = (Choice) comboContext.getSelectedItem();

        if (section == SCHOOL) {
            rows = repository.getSchools();
        } else if (section == CLUB) {
            rows = repository.getAllClubs();
        } else if (section == STUDENT) {
            rows = repository.getStudents();
        } else if (section == VERSION && context != null) {
            ArrayList<StudentVersion> versions = repository.getVersionsOfStudent(toInt(context.getValue()));
            for (int i = 0; i < versions.size(); i++) {
                StudentVersion v = versions.get(i);
                String label = v.getDisplayName();
                if (v.getIsDefault().equals("Y")) {
                    label += " (기본)";
                }
                rows.add(new Choice(String.valueOf(v.getVersionId()), label));
            }
        } else if (section == ALT_NAME && context != null) {
            ArrayList<AltName> altNames = repository.getAltNames(toInt(context.getValue()));
            for (int i = 0; i < altNames.size(); i++) {
                AltName a = altNames.get(i);
                rows.add(new Choice(String.valueOf(a.getNameId()), a.getName() + " · " + a.getNameType()));
            }
        } else if (section == VALUE && context != null) {
            ArrayList<String> values = repository.getValues(context.getValue());
            for (int i = 0; i < values.size(); i++) {
                rows.add(new Choice(values.get(i), values.get(i)));
            }
        }

        model.setRowCount(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            model.setValueAt(rows.get(i).getValue(), i, 0);
            model.setValueAt(rows.get(i).getLabel(), i, 1);
        }
        lblStatus.setText(rows.size() + "건");
    }

    private Choice getSelectedRow() {
        int row = table.getSelectedRow();
        if (row < 0) {
            throw new RuntimeException("표에서 항목을 먼저 선택하세요.");
        }
        return rows.get(row);
    }

    // 등록(selected == null) 또는 수정
    private void edit(Choice selected) {
        int section = comboSection.getSelectedIndex();
        if ((section == VERSION || section == ALT_NAME || section == VALUE) && comboContext.getSelectedItem() == null) {
            throw new RuntimeException("먼저 " + lblContext.getText() + "을(를) 선택하세요.");
        }
        switch (section) {
            case SCHOOL:
                editSchool(selected);
                break;
            case CLUB:
                editClub(selected);
                break;
            case STUDENT:
                editStudent(selected);
                break;
            case VERSION:
                editVersion(selected);
                break;
            case ALT_NAME:
                editAltName(selected);
                break;
            case VALUE:
                editValue(selected);
                break;
        }
    }

    private void editSchool(Choice selected) {
        JTextField tfName = new JTextField(20);
        if (selected != null) {
            tfName.setText(selected.getLabel());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("학교명"));
        form.add(tfName);

        // 저장에 실패하면 입력한 내용을 그대로 둔 채 다시 대화 상자를 연다.
        while (showForm(form, selected == null ? "학교 등록" : "학교 수정")) {
            try {
                String name = required(tfName, "학교명", 50);
                if (selected == null) {
                    repository.insertSchool(name);
                } else {
                    repository.updateSchool(toInt(selected.getValue()), name);
                }
                afterSave();
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void editClub(Choice selected) {
        JTextField tfName = new JTextField(20);
        JComboBox<Choice> comboSchool = new JComboBox<>();
        String schoolId = "";
        if (selected != null) {
            String[] club = repository.getClub(toInt(selected.getValue()));
            tfName.setText(club[0]);
            schoolId = club[1];
        }
        fillCombo(comboSchool, repository.getSchools(), false, schoolId);

        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("동아리명"));
        form.add(tfName);
        form.add(new JLabel("소속 학교"));
        form.add(comboSchool);

        while (showForm(form, selected == null ? "동아리 등록" : "동아리 수정")) {
            try {
                String name = required(tfName, "동아리명", 50);
                int school = toInt(getComboValue(comboSchool, "소속 학교"));
                if (selected == null) {
                    repository.insertClub(name, school);
                } else {
                    repository.updateClub(toInt(selected.getValue()), name, school);
                }
                afterSave();
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void editStudent(Choice selected) {
        Student before = null;
        if (selected != null) {
            before = repository.getStudent(toInt(selected.getValue()));
        }

        JTextField tfNameKo = new JTextField(20);
        JTextField tfNameOriginal = new JTextField(20);
        JComboBox<Choice> comboGrade = new JComboBox<>();
        JTextField tfAge = new JTextField(20);
        JTextField tfBirthday = new JTextField(20);
        JTextField tfHeight = new JTextField(20);
        JTextField tfVoiceActor = new JTextField(20);
        JComboBox<Choice> comboHair = new JComboBox<>();
        JComboBox<Choice> comboEye = new JComboBox<>();
        JComboBox<Choice> comboSchool = new JComboBox<>();
        JComboBox<Choice> comboClub = new JComboBox<>();

        String grade = "", hair = "", eye = "", school = "", club = "";
        if (before != null) {
            tfNameKo.setText(before.getNameKo());
            tfNameOriginal.setText(before.getNameOriginal());
            tfAge.setText(before.getAge() == 0 ? "" : String.valueOf(before.getAge()));
            tfBirthday.setText(before.getBirthday());
            tfHeight.setText(before.getHeight() == 0 ? "" : String.valueOf(before.getHeight()));
            tfVoiceActor.setText(before.getVoiceActor());
            grade = String.valueOf(before.getGrade());
            hair = before.getHairColor();
            eye = before.getEyeColor();
            school = String.valueOf(before.getSchoolId());
            club = String.valueOf(before.getClubId());
        }
        fillCombo(comboGrade, repository.getFilterOptions("GRADE"), true, grade);
        fillCombo(comboHair, repository.getFilterOptions("HAIR_COLOR"), true, hair);
        fillCombo(comboEye, repository.getFilterOptions("EYE_COLOR"), true, eye);
        fillCombo(comboSchool, repository.getSchools(), false, school);
        if (comboSchool.getItemCount() == 0) {
            throw new RuntimeException("먼저 학교를 등록하세요.");
        }
        fillCombo(comboClub, repository.getClubsOfSchool(toInt(getComboValue(comboSchool, "학교"))), true, club);

        // 학교를 바꾸면 그 학교의 동아리 목록으로 바꾼다.
        comboSchool.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int schoolId = toInt(getComboValue(comboSchool, "학교"));
                fillCombo(comboClub, repository.getClubsOfSchool(schoolId), true, "");
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("한국어 명칭 *"));
        form.add(tfNameKo);
        form.add(new JLabel("원어 명칭"));
        form.add(tfNameOriginal);
        form.add(new JLabel("학년"));
        form.add(comboGrade);
        form.add(new JLabel("나이"));
        form.add(tfAge);
        form.add(new JLabel("생일 (MM-DD)"));
        form.add(tfBirthday);
        form.add(new JLabel("키 (cm)"));
        form.add(tfHeight);
        form.add(new JLabel("성우"));
        form.add(tfVoiceActor);
        form.add(new JLabel("머리색"));
        form.add(comboHair);
        form.add(new JLabel("눈색"));
        form.add(comboEye);
        form.add(new JLabel("소속 학교 *"));
        form.add(comboSchool);
        form.add(new JLabel("소속 동아리"));
        form.add(comboClub);

        // 새 학생은 기본 버전도 함께 입력한다.
        VersionForm versionForm = null;
        if (selected == null) {
            versionForm = new VersionForm(null, true);
            form.add(new JLabel("--- 기본 버전 ---"));
            form.add(new JLabel(""));
            versionForm.addTo(form);
        }

        while (showForm(form, selected == null ? "학생 등록" : "학생 수정")) {
            try {
                Student student = new Student();
                student.setNameKo(required(tfNameKo, "한국어 명칭", 50));
                student.setNameOriginal(optional(tfNameOriginal, "원어 명칭", 50));
                student.setGrade(toInt(getComboValue(comboGrade, "")));
                student.setAge(parseNumber(tfAge, "나이", 999));
                student.setBirthday(checkBirthday(tfBirthday.getText().trim()));
                student.setHeight(parseNumber(tfHeight, "키", 999));
                student.setVoiceActor(optional(tfVoiceActor, "성우", 50));
                student.setHairColor(getComboValue(comboHair, ""));
                student.setEyeColor(getComboValue(comboEye, ""));
                student.setSchoolId(toInt(getComboValue(comboSchool, "소속 학교")));
                student.setClubId(toInt(getComboValue(comboClub, "")));

                if (selected == null) {
                    repository.insertStudent(student, versionForm.getVersion());
                } else {
                    student.setStudentId(toInt(selected.getValue()));
                    repository.updateStudent(student);
                }
                afterSave();
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void editVersion(Choice selected) {
        int studentId = toInt(((Choice) comboContext.getSelectedItem()).getValue());
        StudentVersion before = null;
        if (selected != null) {
            before = repository.getVersion(toInt(selected.getValue()));
        }
        VersionForm versionForm = new VersionForm(before, false);
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        versionForm.addTo(form);

        while (showForm(form, selected == null ? "학생 버전 등록" : "학생 버전 수정")) {
            try {
                StudentVersion version = versionForm.getVersion();
                version.setStudentId(studentId);
                if (selected == null) {
                    repository.insertVersion(version);
                } else {
                    version.setVersionId(toInt(selected.getValue()));
                    repository.updateVersion(version);
                }
                afterSave();
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void editAltName(Choice selected) {
        int studentId = toInt(((Choice) comboContext.getSelectedItem()).getValue());
        String[] types = {"번역명", "영문명", "애칭"};
        JTextField tfName = new JTextField(20);
        JComboBox<String> comboType = new JComboBox<>(types);
        if (selected != null) {
            ArrayList<AltName> altNames = repository.getAltNames(studentId);
            for (int i = 0; i < altNames.size(); i++) {
                if (altNames.get(i).getNameId() == toInt(selected.getValue())) {
                    tfName.setText(altNames.get(i).getName());
                    comboType.setSelectedItem(altNames.get(i).getNameType());
                }
            }
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("대체 명칭"));
        form.add(tfName);
        form.add(new JLabel("유형"));
        form.add(comboType);

        while (showForm(form, selected == null ? "대체 명칭 등록" : "대체 명칭 수정")) {
            try {
                AltName altName = new AltName();
                altName.setStudentId(studentId);
                altName.setName(required(tfName, "대체 명칭", 50));
                altName.setNameType((String) comboType.getSelectedItem());
                if (selected == null) {
                    repository.insertAltName(altName);
                } else {
                    altName.setNameId(toInt(selected.getValue()));
                    repository.updateAltName(altName);
                }
                afterSave();
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void editValue(Choice selected) {
        Choice field = (Choice) comboContext.getSelectedItem();
        JTextField tfValue = new JTextField(20);
        if (selected != null) {
            tfValue.setText(selected.getValue());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel(field.getLabel() + " 값"));
        form.add(tfValue);

        while (showForm(form, selected == null ? "허용값 등록" : "허용값 수정")) {
            try {
                // 머리색·눈색은 20자, 나머지는 10자까지 저장할 수 있다.
                int maxLength = 10;
                if (field.getValue().equals("HAIR_COLOR") || field.getValue().equals("EYE_COLOR")) {
                    maxLength = 20;
                }
                String value = required(tfValue, field.getLabel(), maxLength);
                if (selected == null) {
                    repository.insertValue(field.getValue(), value);
                } else if (!value.equals(selected.getValue())) {
                    repository.updateValue(field.getValue(), selected.getValue(), value);
                }
                afterSave();
                return;
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private void delete(Choice selected) {
        int section = comboSection.getSelectedIndex();
        String message = "'" + selected.getLabel() + "' 항목을 삭제할까요?";
        if (section == STUDENT) {
            message += "\n학생 버전과 대체 명칭도 함께 삭제됩니다.";
        }
        int answer = JOptionPane.showConfirmDialog(null, message, "삭제", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        int id = 0;
        if (section != VALUE) {
            id = toInt(selected.getValue());
        }
        switch (section) {
            case SCHOOL:
                repository.deleteSchool(id);
                break;
            case CLUB:
                repository.deleteClub(id);
                break;
            case STUDENT:
                repository.deleteStudent(id);
                break;
            case VERSION:
                repository.deleteVersion(id);
                break;
            case ALT_NAME:
                repository.deleteAltName(id);
                break;
            case VALUE:
                Choice field = (Choice) comboContext.getSelectedItem();
                repository.deleteValue(field.getValue(), selected.getValue());
                break;
        }
        afterSave();
    }

    // 저장/삭제 후: 관리 화면 목록과 학생 검색 화면을 새로 고친다.
    private void afterSave() {
        int section = comboSection.getSelectedIndex();
        if (section == STUDENT) {
            loadContext();   // 학생 목록이 바뀌었을 수 있다.
        } else {
            loadRows();
        }
        catalogPanel.catalogChanged();
    }

    // ===================== 입력 도우미 =====================

    private boolean showForm(JPanel form, String title) {
        Object message = form;
        if (form.getPreferredSize().height > 500) {
            // 입력 칸이 많으면 화면을 넘지 않도록 스크롤 안에 넣는다.
            JScrollPane scroll = new JScrollPane(form);
            scroll.setPreferredSize(new Dimension(form.getPreferredSize().width + 30, 500));
            message = scroll;
        }
        int answer = JOptionPane.showConfirmDialog(null, message, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return answer == JOptionPane.OK_OPTION;
    }

    private void showError(RuntimeException ex) {
        JOptionPane.showMessageDialog(null, ex.getMessage(), "학생 데이터 관리", JOptionPane.ERROR_MESSAGE);
    }

    // 콤보박스를 list로 채운다. withEmpty가 true면 맨 앞에 "미등록"(값 "")을 넣는다.
    private void fillCombo(JComboBox<Choice> combo, ArrayList<Choice> list, boolean withEmpty, String selected) {
        combo.removeAllItems();
        if (withEmpty) {
            combo.addItem(new Choice("", "미등록"));
        }
        for (int i = 0; i < list.size(); i++) {
            combo.addItem(list.get(i));
            if (list.get(i).getValue().equals(selected)) {
                combo.setSelectedIndex(combo.getItemCount() - 1);
            }
        }
    }

    // 콤보박스에서 고른 값. label이 ""가 아니면 반드시 골라야 하는 항목이다.
    private String getComboValue(JComboBox<Choice> combo, String label) {
        Choice choice = (Choice) combo.getSelectedItem();
        String value = "";
        if (choice != null) {
            value = choice.getValue();
        }
        if (value.equals("") && !label.equals("")) {
            throw new RuntimeException(label + "을(를) 선택하세요.");
        }
        return value;
    }

    // "" → 0, "12" → 12
    private int toInt(String text) {
        if (text == null || text.equals("")) {
            return 0;
        }
        return Integer.parseInt(text);
    }

    private String required(JTextField tf, String label, int maxLength) {
        String value = optional(tf, label, maxLength);
        if (value.equals("")) {
            throw new RuntimeException(label + "을(를) 입력하세요.");
        }
        return value;
    }

    private String optional(JTextField tf, String label, int maxLength) {
        String value = tf.getText().trim();
        if (value.length() > maxLength) {
            throw new RuntimeException(label + "은(는) " + maxLength + "자까지 입력할 수 있습니다.");
        }
        return value;
    }

    // 숫자 칸: 비어 있으면 0(미등록), 아니면 1 ~ max 사이의 정수만 허용한다.
    private int parseNumber(JTextField tf, String label, int max) {
        String text = tf.getText().trim();
        if (text.equals("")) {
            return 0;
        }
        int number;
        try {
            number = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new RuntimeException(label + "은(는) 숫자로 입력하세요.");
        }
        if (number < 1 || number > max) {
            throw new RuntimeException(label + "은(는) 1 ~ " + max + " 사이로 입력하세요.");
        }
        return number;
    }

    // 생일은 비워 두거나 MM-DD 형식(예: 05-16)으로 입력한다.
    private String checkBirthday(String text) {
        if (text.equals("")) {
            return text;
        }
        int[] lastDays = {31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        String error = "생일은 MM-DD 형식의 올바른 날짜로 입력하세요. (예: 05-16)";
        if (text.length() != 5 || text.charAt(2) != '-') {
            throw new RuntimeException(error);
        }
        int month, day;
        try {
            month = Integer.parseInt(text.substring(0, 2));
            day = Integer.parseInt(text.substring(3, 5));
        } catch (NumberFormatException e) {
            throw new RuntimeException(error);
        }
        if (month < 1 || month > 12 || day < 1 || day > lastDays[month - 1]) {
            throw new RuntimeException(error);
        }
        return text;
    }

    // 학생 버전 입력 칸 묶음. 학생 등록(기본 버전)과 학생 버전 등록/수정에서 함께 쓴다.
    class VersionForm {
        JTextField tfVersionName = new JTextField(20);
        JTextField tfDisplayName = new JTextField(20);
        JTextField tfImageUrl = new JTextField(20);
        JCheckBox chkDefault = new JCheckBox("기본 버전으로 지정");
        String[] fields = {"ROLE", "POSITION", "ATTACK_TYPE", "DEFENSE_TYPE", "WEAPON_TYPE"};
        String[] labels = {"역할 *", "포지션 *", "공격 타입 *", "방어 타입 *", "무기 종류 *"};
        ArrayList<JComboBox<Choice>> combos = new ArrayList<>();
        boolean first;   // 학생을 처음 등록할 때의 기본 버전인지

        VersionForm(StudentVersion version, boolean first) {
            this.first = first;
            String[] selected = {"", "", "", "", ""};
            if (version != null) {
                tfVersionName.setText(version.getVersionName());
                tfDisplayName.setText(version.getDisplayName());
                tfImageUrl.setText(version.getImageUrl());
                chkDefault.setSelected(version.getIsDefault().equals("Y"));
                // 기본 버전은 여기서 해제할 수 없다. (다른 버전을 기본으로 지정해야 한다)
                chkDefault.setEnabled(!version.getIsDefault().equals("Y"));
                selected = new String[]{version.getRole(), version.getPosition(), version.getAttackType(),
                        version.getDefenseType(), version.getWeaponType()};
            } else if (first) {
                tfVersionName.setText("기본");
            }
            for (int i = 0; i < fields.length; i++) {
                JComboBox<Choice> combo = new JComboBox<>();
                fillCombo(combo, repository.getFilterOptions(fields[i]), true, selected[i]);
                combos.add(combo);
            }
        }

        void addTo(JPanel form) {
            form.add(new JLabel("버전명 *"));
            form.add(tfVersionName);
            form.add(new JLabel("표시 명칭 *"));
            form.add(tfDisplayName);
            form.add(new JLabel("이미지 링크"));
            form.add(tfImageUrl);
            if (!first) {
                form.add(new JLabel("기본 버전"));
                form.add(chkDefault);
            }
            for (int i = 0; i < fields.length; i++) {
                form.add(new JLabel(labels[i]));
                form.add(combos.get(i));
            }
        }

        StudentVersion getVersion() {
            StudentVersion version = new StudentVersion();
            version.setVersionName(required(tfVersionName, "버전명", 30));
            version.setDisplayName(required(tfDisplayName, "표시 명칭", 60));
            String imageUrl = optional(tfImageUrl, "이미지 링크", 2000);
            if (!imageUrl.equals("") && !imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
                throw new RuntimeException("이미지 링크는 http:// 또는 https://로 시작해야 합니다.");
            }
            version.setImageUrl(imageUrl);
            if (first || chkDefault.isSelected()) {
                version.setIsDefault("Y");
            } else {
                version.setIsDefault("N");
            }
            version.setRole(getComboValue(combos.get(0), "역할"));
            version.setPosition(getComboValue(combos.get(1), "포지션"));
            version.setAttackType(getComboValue(combos.get(2), "공격 타입"));
            version.setDefenseType(getComboValue(combos.get(3), "방어 타입"));
            version.setWeaponType(getComboValue(combos.get(4), "무기 종류"));
            return version;
        }
    }
}
