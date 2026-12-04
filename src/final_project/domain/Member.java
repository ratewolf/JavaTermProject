package final_project.domain;

public class Member {
    private String memberId;
    private String email;
    private String password;
    private String grade;      // MEMBER 또는 ADMIN
    private String status;     // ACTIVE 또는 WITHDRAWN
    private String joinedAt;

    public boolean isAdmin() {
        return "ADMIN".equals(grade);
    }

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(String joinedAt) {
        this.joinedAt = joinedAt;
    }
}
