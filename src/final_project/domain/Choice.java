package final_project.domain;

// 콤보박스에 넣을 항목: 화면에 보여 줄 이름(label)과 실제로 사용할 값(value)을 함께 저장한다.
// 예) 학교 콤보박스 → value: "3"(school_id), label: "아비도스 고등학교"
public class Choice {
    private String value;
    private String label;

    public Choice(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    // JComboBox는 항목의 toString() 결과를 화면에 표시한다.
    @Override
    public String toString() {
        return label;
    }
}
