package final_project.repository;

import final_project.domain.Candidate;
import final_project.domain.Statistic;
import final_project.domain.StudentVersion;
import final_project.domain.Worldcup;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

// 이상형 월드컵(만들기, 수정, 후보 구성, 공개, 통계)을 다루는 클래스
public class WorldcupRepository {
    // 월드컵 정보를 가져올 때 공통으로 쓰는 SELECT 문
    // locked: 공개한 적이 있거나 참여 기록이 있으면 'Y'
    // completed_count: 활성 회원의 완료된 참여 기록 수
    private static final String SELECT_WORLDCUP =
            "SELECT w.worldcup_id, w.title, w.topic, w.bracket_size, w.visibility, w.composition_status, " +
            "w.is_manually_adjusted, w.member_id, " +
            "CASE WHEN w.first_published_at IS NOT NULL OR w.first_started_at IS NOT NULL " +
            "     OR EXISTS (SELECT 1 FROM participation p WHERE p.worldcup_id = w.worldcup_id) " +
            "     THEN 'Y' ELSE 'N' END AS locked, " +
            "(SELECT COUNT(*) FROM participation p, member m WHERE p.member_id = m.member_id " +
            "   AND p.worldcup_id = w.worldcup_id AND p.status = 'COMPLETED' " +
            "   AND m.account_status = 'ACTIVE') AS completed_count " +
            "FROM worldcup w ";

    // 통계 집계 기준 (콤보박스 순서와 같다)
    public static final String[] GROUP_NAMES = {"학생 버전", "학생", "학교", "동아리", "학년", "머리색", "눈색",
            "역할", "포지션", "공격 타입", "방어 타입", "무기 종류", "기본/이격 버전"};
    private static final String[] GROUP_COLUMNS = {"v.display_name", "s.name_ko", "sc.school_name", "c.club_name",
            "CASE WHEN s.grade IS NULL THEN NULL ELSE s.grade || '학년' END", "s.hair_color", "s.eye_color",
            "v.combat_role", "v.combat_position", "v.attack_type", "v.defense_type", "v.weapon_type",
            "CASE WHEN v.is_default = 'Y' THEN '기본 버전' ELSE '이격 버전' END"};

    // ===================== 목록 / 조회 =====================

    // 공개 월드컵 목록. 제목이나 주제에 검색어가 들어간 것만 찾는다.
    public ArrayList<Worldcup> getPublicList(String keyword, boolean orderByParticipation) {
        ArrayList<Worldcup> worldcupList = new ArrayList<>();
        String sql = SELECT_WORLDCUP +
                "WHERE w.visibility = 'PUBLIC' AND (LOWER(w.title) LIKE ? OR LOWER(NVL(w.topic, ' ')) LIKE ?) ";
        if (orderByParticipation) {
            sql += "ORDER BY completed_count DESC, w.first_published_at DESC";
        } else {
            sql += "ORDER BY w.first_published_at DESC";
        }
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            String word = "%" + keyword.trim().toLowerCase() + "%";
            pstmt.setString(1, word);
            pstmt.setString(2, word);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    worldcupList.add(readWorldcup(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return worldcupList;
    }

    // 내가 만든 월드컵 목록 (삭제한 것은 제외)
    public ArrayList<Worldcup> getMyList(String memberId) {
        ArrayList<Worldcup> worldcupList = new ArrayList<>();
        String sql = SELECT_WORLDCUP +
                "WHERE w.member_id = ? AND w.visibility <> 'DELETED' ORDER BY w.created_at DESC";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    worldcupList.add(readWorldcup(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return worldcupList;
    }

    public Worldcup findById(int worldcupId) {
        Worldcup worldcup = null;
        String sql = SELECT_WORLDCUP + "WHERE w.worldcup_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, worldcupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    worldcup = readWorldcup(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        if (worldcup == null || worldcup.getVisibility().equals("DELETED")) {
            throw new RuntimeException("월드컵을 찾을 수 없습니다.");
        }
        return worldcup;
    }

    private Worldcup readWorldcup(ResultSet rs) throws SQLException {
        Worldcup worldcup = new Worldcup();
        worldcup.setWorldcupId(rs.getInt("worldcup_id"));
        worldcup.setTitle(rs.getString("title"));
        worldcup.setTopic(rs.getString("topic"));
        worldcup.setBracketSize(rs.getInt("bracket_size"));
        worldcup.setVisibility(rs.getString("visibility"));
        worldcup.setCompositionStatus(rs.getString("composition_status"));
        worldcup.setManuallyAdjusted(rs.getString("is_manually_adjusted"));
        worldcup.setMemberId(rs.getString("member_id"));
        worldcup.setLocked(rs.getString("locked"));
        worldcup.setCompletedCount(rs.getInt("completed_count"));
        return worldcup;
    }

    // 월드컵 후보 목록
    public ArrayList<Candidate> getCandidates(int worldcupId) {
        ArrayList<Candidate> candidateList = new ArrayList<>();
        String sql = "SELECT wc.candidate_id, wc.version_id, wc.add_method, v.display_name, v.image_url, sc.school_name " +
                "FROM worldcup_candidate wc, student_version v, student s, school sc " +
                "WHERE wc.version_id = v.version_id AND v.student_id = s.student_id AND s.school_id = sc.school_id " +
                "AND wc.worldcup_id = ? ORDER BY v.display_name";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, worldcupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Candidate candidate = new Candidate();
                    candidate.setCandidateId(rs.getInt("candidate_id"));
                    candidate.setVersionId(rs.getInt("version_id"));
                    candidate.setAddMethod(rs.getString("add_method"));
                    candidate.setDisplayName(rs.getString("display_name"));
                    candidate.setImageUrl(rs.getString("image_url"));
                    candidate.setSchoolName(rs.getString("school_name"));
                    candidateList.add(candidate);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return candidateList;
    }

    // 후보 선별 조건 목록. 각 항목은 {필터 항목, 값} 배열이다. 예) {"SCHOOL", "3"}
    public ArrayList<String[]> getFilters(int worldcupId) {
        ArrayList<String[]> filterList = new ArrayList<>();
        String sql = "SELECT filter_item, condition_value FROM candidate_filter WHERE worldcup_id = ? ORDER BY condition_id";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, worldcupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    filterList.add(new String[]{rs.getString("filter_item"), rs.getString("condition_value")});
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return filterList;
    }

    // ===================== 만들기 / 수정 / 삭제 =====================

    public void insert(String title, String topic, int bracketSize, String memberId) {
        String sql = "INSERT INTO worldcup (title, topic, bracket_size, member_id) VALUES (?, ?, ?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, title);
            pstmt.setString(2, topic);
            pstmt.setInt(3, bracketSize);
            pstmt.setString(4, memberId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void update(int worldcupId, String title, String topic, int bracketSize) {
        Worldcup worldcup = findById(worldcupId);
        if (worldcup.getBracketSize() != bracketSize) {
            checkDraft(worldcup);
        }
        String sql = "UPDATE worldcup SET title = ?, topic = ?, bracket_size = ? WHERE worldcup_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, title);
            pstmt.setString(2, topic);
            pstmt.setInt(3, bracketSize);
            pstmt.setInt(4, worldcupId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 삭제: 참여 기록을 지키기 위해 실제로 지우지 않고 상태만 DELETED로 바꾼다.
    public void delete(int worldcupId) {
        updateColumn(worldcupId, "visibility", "DELETED");
    }

    // 공개: 후보 구성이 확정된 월드컵만 공개할 수 있다. 처음 공개한 시각을 기록한다.
    public void setPublic(int worldcupId) {
        Worldcup worldcup = findById(worldcupId);
        if (!worldcup.isConfirmed()) {
            throw new RuntimeException("후보 구성을 확정한 뒤 공개할 수 있습니다.");
        }
        String sql = "UPDATE worldcup SET visibility = 'PUBLIC', " +
                "first_published_at = NVL(first_published_at, SYSTIMESTAMP) WHERE worldcup_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, worldcupId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void setPrivate(int worldcupId) {
        updateColumn(worldcupId, "visibility", "PRIVATE");
    }

    // 구성 확정: 후보 수가 대진 규모와 같아야 한다.
    public void confirm(int worldcupId) {
        Worldcup worldcup = findById(worldcupId);
        checkDraft(worldcup);
        int count = getCandidates(worldcupId).size();
        if (count != worldcup.getBracketSize()) {
            throw new RuntimeException("후보가 " + count + "명 있습니다. 확정하려면 "
                    + worldcup.getBracketSize() + "명이 필요합니다.");
        }
        updateColumn(worldcupId, "composition_status", "CONFIRMED");
    }

    // 확정 취소: 아직 잠기지 않은(공개·참여 전) 월드컵만 가능하다.
    public void cancelConfirm(int worldcupId) {
        Worldcup worldcup = findById(worldcupId);
        if (worldcup.isLocked()) {
            throw new RuntimeException("공개했거나 참여 기록이 있는 월드컵은 후보 구성을 바꿀 수 없습니다.");
        }
        updateColumn(worldcupId, "composition_status", "DRAFT");
    }

    // worldcup 테이블의 컬럼 하나를 바꾼다. (column에는 코드에서 정한 이름만 넣는다)
    private void updateColumn(int worldcupId, String column, String value) {
        String sql = "UPDATE worldcup SET " + column + " = ? WHERE worldcup_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, value);
            pstmt.setInt(2, worldcupId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 후보를 바꿀 수 있는 상태(작성 중이고 잠기지 않음)인지 확인한다.
    private void checkDraft(Worldcup worldcup) {
        if (worldcup.isLocked()) {
            throw new RuntimeException("공개했거나 참여 기록이 있는 월드컵은 후보와 대진 규모를 바꿀 수 없습니다.");
        }
        if (worldcup.isConfirmed()) {
            throw new RuntimeException("구성 확정을 취소한 뒤 수정해 주세요.");
        }
    }

    // ===================== 후보 구성 =====================

    // 조건으로 자동 추출: 기존 후보와 조건을 지우고, 조건에 맞는 학생 버전을 모두 후보로 등록한다.
    public void extract(int worldcupId, ArrayList<String> items, ArrayList<String> values) {
        checkDraft(findById(worldcupId));
        CatalogRepository catalogRepository = new CatalogRepository();
        ArrayList<StudentVersion> versionList = catalogRepository.search("", items, values);

        String deleteFilterSql = "DELETE FROM candidate_filter WHERE worldcup_id = ?";
        String deleteCandidateSql = "DELETE FROM worldcup_candidate WHERE worldcup_id = ?";
        String insertFilterSql = "INSERT INTO candidate_filter (worldcup_id, filter_item, condition_value) VALUES (?, ?, ?)";
        String insertCandidateSql = "INSERT INTO worldcup_candidate (worldcup_id, version_id, add_method) VALUES (?, ?, 'AUTO')";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt1 = con.prepareStatement(deleteFilterSql);
             PreparedStatement pstmt2 = con.prepareStatement(deleteCandidateSql);
             PreparedStatement pstmt3 = con.prepareStatement(insertFilterSql);
             PreparedStatement pstmt4 = con.prepareStatement(insertCandidateSql)) {
            pstmt1.setInt(1, worldcupId);
            pstmt1.executeUpdate();
            pstmt2.setInt(1, worldcupId);
            pstmt2.executeUpdate();

            for (int i = 0; i < items.size(); i++) {
                pstmt3.setInt(1, worldcupId);
                pstmt3.setString(2, items.get(i));
                pstmt3.setString(3, values.get(i));
                pstmt3.executeUpdate();
            }
            for (int i = 0; i < versionList.size(); i++) {
                pstmt4.setInt(1, worldcupId);
                pstmt4.setInt(2, versionList.get(i).getVersionId());
                pstmt4.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        updateColumn(worldcupId, "is_manually_adjusted", "N");
    }

    // 학생 버전을 후보로 직접 추가한다. (이미 후보이면 건너뛴다)
    public void addCandidate(int worldcupId, int versionId) {
        checkDraft(findById(worldcupId));
        ArrayList<Candidate> candidateList = getCandidates(worldcupId);
        for (int i = 0; i < candidateList.size(); i++) {
            if (candidateList.get(i).getVersionId() == versionId) {
                return;
            }
        }
        String sql = "INSERT INTO worldcup_candidate (worldcup_id, version_id, add_method) VALUES (?, ?, 'MANUAL')";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, worldcupId);
            pstmt.setInt(2, versionId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        updateColumn(worldcupId, "is_manually_adjusted", "Y");
    }

    public void removeCandidate(int worldcupId, int candidateId) {
        checkDraft(findById(worldcupId));
        String sql = "DELETE FROM worldcup_candidate WHERE worldcup_id = ? AND candidate_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, worldcupId);
            pstmt.setInt(2, candidateId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        updateColumn(worldcupId, "is_manually_adjusted", "Y");
    }

    // ===================== 통계 =====================

    // 공개 월드컵의 완료 기록을 집계한다.
    // worldcupId가 0이면 모든 공개 월드컵을 합쳐서 집계한다.
    // groupIndex는 GROUP_NAMES의 번호(무엇을 기준으로 묶을지)이다.
    public ArrayList<Statistic> getStatistics(int worldcupId, int groupIndex) {
        ArrayList<Statistic> statisticList = new ArrayList<>();
        // 완료된 기록 + 활성 회원 조건
        String completed = "p.status = 'COMPLETED' AND p.member_id = mb.member_id AND mb.account_status = 'ACTIVE'";

        String sql = "SELECT group_name, SUM(match_count), SUM(win_count), SUM(champion_count), SUM(record_count) " +
                "FROM (" +
                "  SELECT NVL(" + GROUP_COLUMNS[groupIndex] + ", '미등록') AS group_name, " +
                "  (SELECT COUNT(*) FROM worldcup_match m, participation p, member mb " +
                "     WHERE m.record_id = p.record_id AND " + completed +
                "     AND (m.first_candidate_id = wc.candidate_id OR m.second_candidate_id = wc.candidate_id)) AS match_count, " +
                "  (SELECT COUNT(*) FROM worldcup_match m, participation p, member mb " +
                "     WHERE m.record_id = p.record_id AND " + completed +
                "     AND m.winner_candidate_id = wc.candidate_id) AS win_count, " +
                "  (SELECT COUNT(*) FROM participation p, member mb " +
                "     WHERE " + completed + " AND p.winner_candidate_id = wc.candidate_id) AS champion_count, " +
                "  (SELECT COUNT(*) FROM participation p, member mb " +
                "     WHERE " + completed + " AND p.worldcup_id = wc.worldcup_id) AS record_count " +
                "  FROM worldcup_candidate wc " +
                "  JOIN worldcup w ON w.worldcup_id = wc.worldcup_id " +
                "  JOIN student_version v ON v.version_id = wc.version_id " +
                "  JOIN student s ON s.student_id = v.student_id " +
                "  JOIN school sc ON sc.school_id = s.school_id " +
                "  LEFT JOIN club c ON c.club_id = s.club_id " +
                "  WHERE w.visibility = 'PUBLIC'";
        if (worldcupId != 0) {
            sql += " AND w.worldcup_id = ?";
        }
        sql += ") GROUP BY group_name ORDER BY 4 DESC, 3 DESC, 1";

        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            if (worldcupId != 0) {
                pstmt.setInt(1, worldcupId);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Statistic statistic = new Statistic();
                    statistic.setName(rs.getString(1));
                    statistic.setMatchCount(rs.getInt(2));
                    statistic.setWinCount(rs.getInt(3));
                    statistic.setChampionCount(rs.getInt(4));
                    statistic.setRecordCount(rs.getInt(5));
                    statisticList.add(statistic);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return statisticList;
    }
}
