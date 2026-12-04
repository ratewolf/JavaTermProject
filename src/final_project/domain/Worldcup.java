package final_project.domain;

// 이상형 월드컵 한 개의 정보
public class Worldcup {
    private int worldcupId;
    private String title;
    private String topic;
    private int bracketSize;            // 4, 8, 16 ... 256강
    private String visibility;          // PRIVATE, PUBLIC, DELETED
    private String compositionStatus;   // DRAFT(작성 중), CONFIRMED(구성 확정)
    private String manuallyAdjusted;    // 후보를 직접 추가/제외했으면 "Y"
    private String memberId;            // 만든 회원
    private String locked;              // 공개했거나 누가 참여한 적이 있으면 "Y" (후보 변경 불가)
    private int completedCount;         // 완료된 참여 기록 수

    public boolean isPublic() {
        return "PUBLIC".equals(visibility);
    }

    public boolean isConfirmed() {
        return "CONFIRMED".equals(compositionStatus);
    }

    public boolean isLocked() {
        return "Y".equals(locked);
    }

    public int getWorldcupId() {
        return worldcupId;
    }

    public void setWorldcupId(int worldcupId) {
        this.worldcupId = worldcupId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public int getBracketSize() {
        return bracketSize;
    }

    public void setBracketSize(int bracketSize) {
        this.bracketSize = bracketSize;
    }

    public String getVisibility() {
        return visibility;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    public String getCompositionStatus() {
        return compositionStatus;
    }

    public void setCompositionStatus(String compositionStatus) {
        this.compositionStatus = compositionStatus;
    }

    public String getManuallyAdjusted() {
        return manuallyAdjusted;
    }

    public void setManuallyAdjusted(String manuallyAdjusted) {
        this.manuallyAdjusted = manuallyAdjusted;
    }

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getLocked() {
        return locked;
    }

    public void setLocked(String locked) {
        this.locked = locked;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(int completedCount) {
        this.completedCount = completedCount;
    }
}
