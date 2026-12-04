package final_project.domain;

// 회원의 월드컵 참여 기록 (참여 기록 목록에 표시)
public class ParticipationRecord {
    private int recordId;
    private int worldcupId;
    private String title;
    private String startedAt;
    private String lastSavedAt;
    private String completedAt;
    private String status;          // IN_PROGRESS 또는 COMPLETED
    private String championName;
    private String shared;          // 결과를 공유했으면 "Y"

    public boolean isCompleted() {
        return "COMPLETED".equals(status);
    }

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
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

    public String getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(String startedAt) {
        this.startedAt = startedAt;
    }

    public String getLastSavedAt() {
        return lastSavedAt;
    }

    public void setLastSavedAt(String lastSavedAt) {
        this.lastSavedAt = lastSavedAt;
    }

    public String getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(String completedAt) {
        this.completedAt = completedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getChampionName() {
        return championName;
    }

    public void setChampionName(String championName) {
        this.championName = championName;
    }

    public String getShared() {
        return shared;
    }

    public void setShared(String shared) {
        this.shared = shared;
    }
}
