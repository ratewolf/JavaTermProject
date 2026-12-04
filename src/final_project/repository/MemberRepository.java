package final_project.repository;

import final_project.domain.Member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MemberRepository {

    // 아이디로 회원 한 명을 찾는다. 없으면 null
    public Member findById(String memberId) {
        Member member = null;
        String sql = "SELECT member_id, email, password_hash, member_grade, account_status, " +
                "TO_CHAR(joined_at, 'YYYY-MM-DD HH24:MI') AS joined_at " +
                "FROM member WHERE member_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    member = new Member();
                    member.setMemberId(rs.getString("member_id"));
                    member.setEmail(rs.getString("email"));
                    member.setPassword(rs.getString("password_hash"));
                    member.setGrade(rs.getString("member_grade"));
                    member.setStatus(rs.getString("account_status"));
                    member.setJoinedAt(rs.getString("joined_at"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return member;
    }

    // 다른 회원이 이미 사용하는 이메일인지 확인한다.
    public boolean isEmailUsed(String email, String exceptMemberId) {
        boolean used = false;
        String sql = "SELECT COUNT(*) FROM member WHERE LOWER(email) = LOWER(?) AND member_id <> ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, email);
            pstmt.setString(2, exceptMemberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                used = rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return used;
    }

    // 회원 가입 (등급 MEMBER, 상태 ACTIVE는 테이블 기본값으로 들어간다)
    public void insert(String memberId, String email, String password) {
        String sql = "INSERT INTO member (member_id, email, password_hash) VALUES (?, ?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            pstmt.setString(2, email);
            pstmt.setString(3, password);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void updateEmail(String memberId, String email) {
        String sql = "UPDATE member SET email = ? WHERE member_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, email);
            pstmt.setString(2, memberId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void updatePassword(String memberId, String password) {
        String sql = "UPDATE member SET password_hash = ? WHERE member_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, password);
            pstmt.setString(2, memberId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 회원 탈퇴: 기록을 지우지 않고 상태만 WITHDRAWN으로 바꾼다.
    // 탈퇴한 회원이 공개한 월드컵은 비공개로 바꾼다.
    public void withdraw(String memberId) {
        String sql1 = "UPDATE member SET account_status = 'WITHDRAWN' WHERE member_id = ?";
        String sql2 = "UPDATE worldcup SET visibility = 'PRIVATE' WHERE member_id = ? AND visibility = 'PUBLIC'";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt1 = con.prepareStatement(sql1);
             PreparedStatement pstmt2 = con.prepareStatement(sql2)) {
            pstmt1.setString(1, memberId);
            pstmt1.executeUpdate();
            pstmt2.setString(1, memberId);
            pstmt2.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }
}
