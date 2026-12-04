package final_project.view;

import final_project.domain.Choice;
import final_project.repository.CatalogRepository;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

// 학생 검색과 월드컵 후보 추출에서 함께 쓰는 필터 화면
// 항목마다 콤보박스가 하나씩 있고, "전체"를 고르면 그 항목은 조건에 넣지 않는다.
public class FilterPanel extends JPanel {
    String[] items = {"SCHOOL", "CLUB", "GRADE", "HAIR_COLOR", "EYE_COLOR",
            "ROLE", "POSITION", "ATTACK_TYPE", "DEFENSE_TYPE", "WEAPON_TYPE"};
    String[] labels = {"학교", "동아리", "학년", "머리색", "눈색",
            "역할", "포지션", "공격 타입", "방어 타입", "무기 종류"};
    ArrayList<JComboBox<Choice>> combos = new ArrayList<>();
    JCheckBox chkDefault = new JCheckBox("기본 버전만");
    CatalogRepository repository = new CatalogRepository();

    public FilterPanel() {
        setLayout(new GridLayout(0, 6, 5, 3));
        for (int i = 0; i < items.length; i++) {
            JComboBox<Choice> combo = new JComboBox<>();
            combos.add(combo);
            add(new JLabel(labels[i], JLabel.RIGHT));
            add(combo);
        }
        add(new JLabel(""));
        add(chkDefault);
        loadOptions();
    }

    // DB에서 선택지를 다시 읽는다. 이미 고른 값은 그대로 유지한다.
    public void loadOptions() {
        for (int i = 0; i < items.length; i++) {
            JComboBox<Choice> combo = combos.get(i);
            String selected = getSelectedValue(combo);
            combo.removeAllItems();
            combo.addItem(new Choice("", "전체"));
            try {
                ArrayList<Choice> options = repository.getFilterOptions(items[i]);
                for (int j = 0; j < options.size(); j++) {
                    combo.addItem(options.get(j));
                }
            } catch (RuntimeException e) {
                // DB에 연결하지 못하면 "전체"만 남겨 둔다.
            }
            selectValue(combo, selected);
        }
    }

    // 선택한 필터 항목 목록 (예: ["SCHOOL", "DEFAULT_ONLY"])
    public ArrayList<String> getItems() {
        ArrayList<String> list = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            if (!getSelectedValue(combos.get(i)).equals("")) {
                list.add(items[i]);
            }
        }
        if (chkDefault.isSelected()) {
            list.add("DEFAULT_ONLY");
        }
        return list;
    }

    // 선택한 필터 값 목록 (getItems()와 순서가 같다. 예: ["3", "Y"])
    public ArrayList<String> getValues() {
        ArrayList<String> list = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            String value = getSelectedValue(combos.get(i));
            if (!value.equals("")) {
                list.add(value);
            }
        }
        if (chkDefault.isSelected()) {
            list.add("Y");
        }
        return list;
    }

    // 저장된 조건({항목, 값} 목록)을 화면에 표시한다.
    public void setFilters(ArrayList<String[]> filters) {
        reset();
        for (int i = 0; i < filters.size(); i++) {
            String item = filters.get(i)[0];
            String value = filters.get(i)[1];
            if (item.equals("DEFAULT_ONLY")) {
                chkDefault.setSelected(true);
            }
            for (int j = 0; j < items.length; j++) {
                if (items[j].equals(item)) {
                    selectValue(combos.get(j), value);
                }
            }
        }
    }

    public void reset() {
        for (int i = 0; i < combos.size(); i++) {
            combos.get(i).setSelectedIndex(0);
        }
        chkDefault.setSelected(false);
    }

    // 선택한 조건을 글로 설명한다. 예) "학교: 아비도스 고등학교 / 기본 버전만"
    public String getDescription() {
        String text = "";
        for (int i = 0; i < items.length; i++) {
            JComboBox<Choice> combo = combos.get(i);
            if (!getSelectedValue(combo).equals("")) {
                if (!text.equals("")) {
                    text += " / ";
                }
                text += labels[i] + ": " + combo.getSelectedItem();
            }
        }
        if (chkDefault.isSelected()) {
            if (!text.equals("")) {
                text += " / ";
            }
            text += "기본 버전만";
        }
        if (text.equals("")) {
            text = "조건 없음 (모든 학생 버전)";
        }
        return text;
    }

    private String getSelectedValue(JComboBox<Choice> combo) {
        Choice choice = (Choice) combo.getSelectedItem();
        if (choice == null) {
            return "";
        }
        return choice.getValue();
    }

    private void selectValue(JComboBox<Choice> combo, String value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getValue().equals(value)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
