package final_project.domain;

// 월드컵 후보 (어떤 학생 버전이 이 월드컵에 후보로 들어갔는지)
public class Candidate {
    private int candidateId;
    private int versionId;
    private String displayName;
    private String schoolName;
    private String imageUrl;
    private String addMethod;   // AUTO(조건으로 자동 추출) 또는 MANUAL(직접 추가)

    public int getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(int candidateId) {
        this.candidateId = candidateId;
    }

    public int getVersionId() {
        return versionId;
    }

    public void setVersionId(int versionId) {
        this.versionId = versionId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getSchoolName() {
        return schoolName;
    }

    public void setSchoolName(String schoolName) {
        this.schoolName = schoolName;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getAddMethod() {
        return addMethod;
    }

    public void setAddMethod(String addMethod) {
        this.addMethod = addMethod;
    }
}
