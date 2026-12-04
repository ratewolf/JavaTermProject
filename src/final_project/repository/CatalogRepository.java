package final_project.repository;

import final_project.domain.AltName;
import final_project.domain.Choice;
import final_project.domain.Student;
import final_project.domain.StudentVersion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;

// 학생 도감(학교, 동아리, 학생, 학생 버전, 대체 명칭, 허용값, 좋아요/즐겨찾기)을 다루는 클래스
public class CatalogRepository {
    // 좋아요/즐겨찾기 테이블 이름 (0: 좋아요, 1: 즐겨찾기)
    public static final String[] MARK_TABLES = {"version_like", "version_favorite"};
    public static final String[] MARK_NAMES = {"좋아요", "즐겨찾기"};

    // 학생 버전 목록을 가져올 때 공통으로 쓰는 SELECT 문
    private static final String SELECT_VERSION =
            "SELECT v.version_id, v.student_id, v.version_name, v.display_name, v.is_default, v.image_url, " +
            "v.combat_role, v.combat_position, v.attack_type, v.defense_type, v.weapon_type, sc.school_name " +
            "FROM student_version v, student s, school sc " +
            "WHERE v.student_id = s.student_id AND s.school_id = sc.school_id ";

    // ===================== 검색 =====================

    // 검색어와 필터 조건으로 학생 버전을 찾는다.
    // items.get(i)는 필터 항목(예: "SCHOOL"), values.get(i)는 선택한 값(예: "3")이다.
    public ArrayList<StudentVersion> search(String keyword, ArrayList<String> items, ArrayList<String> values) {
        ArrayList<StudentVersion> versionList = new ArrayList<>();
        keyword = keyword.trim().toLowerCase();

        String sql = SELECT_VERSION;
        if (!keyword.equals("")) {
            // 한국어 명칭, 원어 명칭, 표시 명칭, 대체 명칭 중 하나라도 검색어를 포함하면 찾는다.
            sql += "AND (LOWER(s.name_ko) LIKE ? OR LOWER(s.name_original) LIKE ? " +
                    "OR LOWER(v.display_name) LIKE ? " +
                    "OR s.student_id IN (SELECT student_id FROM alt_name WHERE LOWER(name) LIKE ?)) ";
        }
        for (int i = 0; i < items.size(); i++) {
            sql += "AND " + getColumnName(items.get(i)) + " = ? ";
        }
        sql += "ORDER BY v.display_name";

        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            int index = 1;
            if (!keyword.equals("")) {
                for (int i = 0; i < 4; i++) {
                    pstmt.setString(index, "%" + keyword + "%");
                    index++;
                }
            }
            for (int i = 0; i < values.size(); i++) {
                pstmt.setString(index, values.get(i));
                index++;
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    versionList.add(readVersion(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return versionList;
    }

    // 필터 항목 이름을 SQL 컬럼 이름으로 바꾼다. (s: student, v: student_version)
    public static String getColumnName(String item) {
        switch (item) {
            case "SCHOOL":
                return "s.school_id";
            case "CLUB":
                return "s.club_id";
            case "GRADE":
                return "s.grade";
            case "HAIR_COLOR":
                return "s.hair_color";
            case "EYE_COLOR":
                return "s.eye_color";
            case "ROLE":
                return "v.combat_role";
            case "POSITION":
                return "v.combat_position";
            case "ATTACK_TYPE":
                return "v.attack_type";
            case "DEFENSE_TYPE":
                return "v.defense_type";
            case "WEAPON_TYPE":
                return "v.weapon_type";
            default:   // DEFAULT_ONLY (기본 버전만)
                return "v.is_default";
        }
    }

    // 필터 콤보박스에 넣을 선택지
    public ArrayList<Choice> getFilterOptions(String item) {
        if (item.equals("SCHOOL")) {
            return getSchools();
        } else if (item.equals("CLUB")) {
            return getAllClubs();
        } else if (item.equals("GRADE")) {
            ArrayList<Choice> grades = new ArrayList<>();
            for (int i = 1; i <= 3; i++) {
                grades.add(new Choice(String.valueOf(i), i + "학년"));
            }
            return grades;
        }
        ArrayList<Choice> choices = new ArrayList<>();
        ArrayList<String> values = getValues(item);
        for (int i = 0; i < values.size(); i++) {
            choices.add(new Choice(values.get(i), values.get(i)));
        }
        return choices;
    }

    // 학교 목록 (value: school_id, label: 학교명)
    public ArrayList<Choice> getSchools() {
        String sql = "SELECT school_id, school_name FROM school ORDER BY school_name";
        return selectChoices(sql, 0);
    }

    // 전체 동아리 목록 (label: "동아리명 · 학교명")
    public ArrayList<Choice> getAllClubs() {
        String sql = "SELECT c.club_id, c.club_name || ' · ' || sc.school_name " +
                "FROM club c, school sc WHERE c.school_id = sc.school_id ORDER BY sc.school_name, c.club_name";
        return selectChoices(sql, 0);
    }

    // 한 학교의 동아리 목록
    public ArrayList<Choice> getClubsOfSchool(int schoolId) {
        String sql = "SELECT club_id, club_name FROM club WHERE school_id = ? ORDER BY club_name";
        return selectChoices(sql, schoolId);
    }

    // 전체 학생 목록 (value: student_id, label: 한국어 명칭)
    public ArrayList<Choice> getStudents() {
        String sql = "SELECT student_id, name_ko FROM student ORDER BY name_ko";
        return selectChoices(sql, 0);
    }

    // 한 학교 또는 한 동아리에 속한 학생 목록
    public ArrayList<Choice> getStudentsOf(String item, int id) {
        String column = "school_id";
        if (item.equals("CLUB")) {
            column = "club_id";
        }
        String sql = "SELECT student_id, name_ko FROM student WHERE " + column + " = ? ORDER BY name_ko";
        return selectChoices(sql, id);
    }

    // 첫 번째 컬럼을 value, 두 번째 컬럼을 label로 읽어 Choice 목록을 만든다.
    // parameter가 0이 아니면 SQL의 ? 자리에 넣는다.
    private ArrayList<Choice> selectChoices(String sql, int parameter) {
        ArrayList<Choice> choices = new ArrayList<>();
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            if (parameter != 0) {
                pstmt.setInt(1, parameter);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    choices.add(new Choice(rs.getString(1), rs.getString(2)));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return choices;
    }

    // 허용값 목록 (예: field가 "ATTACK_TYPE"이면 폭발, 관통, 신비, 진동)
    public ArrayList<String> getValues(String field) {
        ArrayList<String> values = new ArrayList<>();
        String sql = "SELECT value FROM catalog_value WHERE field = ? ORDER BY value";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, field);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    values.add(rs.getString("value"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return values;
    }

    // ===================== 상세 정보 =====================

    public StudentVersion getVersion(int versionId) {
        StudentVersion version = null;
        String sql = SELECT_VERSION + "AND v.version_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, versionId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    version = readVersion(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        if (version == null) {
            throw new RuntimeException("학생 버전을 찾을 수 없습니다.");
        }
        return version;
    }

    // 한 학생의 모든 버전
    public ArrayList<StudentVersion> getVersionsOfStudent(int studentId) {
        ArrayList<StudentVersion> versionList = new ArrayList<>();
        String sql = SELECT_VERSION + "AND v.student_id = ? ORDER BY v.is_default DESC, v.display_name";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    versionList.add(readVersion(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return versionList;
    }

    // ResultSet의 현재 행을 StudentVersion 객체로 만든다. (SELECT_VERSION의 컬럼을 사용)
    private StudentVersion readVersion(ResultSet rs) throws SQLException {
        StudentVersion version = new StudentVersion();
        version.setVersionId(rs.getInt("version_id"));
        version.setStudentId(rs.getInt("student_id"));
        version.setVersionName(rs.getString("version_name"));
        version.setDisplayName(rs.getString("display_name"));
        version.setIsDefault(rs.getString("is_default"));
        version.setImageUrl(rs.getString("image_url"));
        version.setRole(rs.getString("combat_role"));
        version.setPosition(rs.getString("combat_position"));
        version.setAttackType(rs.getString("attack_type"));
        version.setDefenseType(rs.getString("defense_type"));
        version.setWeaponType(rs.getString("weapon_type"));
        version.setSchoolName(rs.getString("school_name"));
        return version;
    }

    public Student getStudent(int studentId) {
        Student student = null;
        String sql = "SELECT s.*, sc.school_name, c.club_name " +
                "FROM student s JOIN school sc ON s.school_id = sc.school_id " +
                "LEFT JOIN club c ON s.club_id = c.club_id " +
                "WHERE s.student_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    student = new Student();
                    student.setStudentId(rs.getInt("student_id"));
                    student.setNameKo(rs.getString("name_ko"));
                    student.setNameOriginal(rs.getString("name_original"));
                    student.setGrade(rs.getInt("grade"));       // NULL이면 0
                    student.setAge(rs.getInt("age"));
                    student.setBirthday(rs.getString("birthday"));
                    student.setHeight(rs.getInt("height"));
                    student.setVoiceActor(rs.getString("voice_actor"));
                    student.setHairColor(rs.getString("hair_color"));
                    student.setEyeColor(rs.getString("eye_color"));
                    student.setSchoolId(rs.getInt("school_id"));
                    student.setSchoolName(rs.getString("school_name"));
                    student.setClubId(rs.getInt("club_id"));
                    student.setClubName(rs.getString("club_name"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        if (student == null) {
            throw new RuntimeException("학생을 찾을 수 없습니다.");
        }
        return student;
    }

    public ArrayList<AltName> getAltNames(int studentId) {
        ArrayList<AltName> altNameList = new ArrayList<>();
        String sql = "SELECT name_id, student_id, name, name_type FROM alt_name WHERE student_id = ? ORDER BY name";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    AltName altName = new AltName();
                    altName.setNameId(rs.getInt("name_id"));
                    altName.setStudentId(rs.getInt("student_id"));
                    altName.setName(rs.getString("name"));
                    altName.setNameType(rs.getString("name_type"));
                    altNameList.add(altName);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return altNameList;
    }

    // ===================== 좋아요 / 즐겨찾기 =====================

    public boolean hasMark(int markIndex, String memberId, int versionId) {
        boolean marked = false;
        String sql = "SELECT COUNT(*) FROM " + MARK_TABLES[markIndex] + " WHERE member_id = ? AND version_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            pstmt.setInt(2, versionId);
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                marked = rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return marked;
    }

    public void addMark(int markIndex, String memberId, int versionId) {
        if (hasMark(markIndex, memberId, versionId)) {
            return;
        }
        String sql = "INSERT INTO " + MARK_TABLES[markIndex] + " (member_id, version_id) VALUES (?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            pstmt.setInt(2, versionId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void removeMark(int markIndex, String memberId, int versionId) {
        String sql = "DELETE FROM " + MARK_TABLES[markIndex] + " WHERE member_id = ? AND version_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            pstmt.setInt(2, versionId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 회원이 좋아요(또는 즐겨찾기)한 학생 버전 목록 (최근 등록 순)
    public ArrayList<StudentVersion> getMarkedVersions(int markIndex, String memberId) {
        ArrayList<StudentVersion> versionList = new ArrayList<>();
        String sql = "SELECT v.version_id, v.student_id, v.version_name, v.display_name, v.is_default, v.image_url, " +
                "v.combat_role, v.combat_position, v.attack_type, v.defense_type, v.weapon_type, sc.school_name " +
                "FROM student_version v, student s, school sc, " + MARK_TABLES[markIndex] + " m " +
                "WHERE v.student_id = s.student_id AND s.school_id = sc.school_id " +
                "AND m.version_id = v.version_id AND m.member_id = ? ORDER BY m.created_at DESC";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    versionList.add(readVersion(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return versionList;
    }

    // ===================== 관리자: 학교 =====================

    public void insertSchool(String name) {
        String sql = "INSERT INTO school (school_name) VALUES (?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void updateSchool(int schoolId, String name) {
        String sql = "UPDATE school SET school_name = ? WHERE school_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, schoolId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void deleteSchool(int schoolId) {
        checkNotUsedInFilter("SCHOOL", String.valueOf(schoolId));
        String sql = "DELETE FROM school WHERE school_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, schoolId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // ===================== 관리자: 동아리 =====================

    // 동아리 한 개의 {동아리명, 학교 번호}
    public String[] getClub(int clubId) {
        String[] club = null;
        String sql = "SELECT club_name, school_id FROM club WHERE club_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, clubId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    club = new String[]{rs.getString("club_name"), rs.getString("school_id")};
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        if (club == null) {
            throw new RuntimeException("동아리를 찾을 수 없습니다.");
        }
        return club;
    }

    public void insertClub(String name, int schoolId) {
        String sql = "INSERT INTO club (club_name, school_id) VALUES (?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, schoolId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void updateClub(int clubId, String name, int schoolId) {
        String sql = "UPDATE club SET club_name = ?, school_id = ? WHERE club_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, schoolId);
            pstmt.setInt(3, clubId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void deleteClub(int clubId) {
        checkNotUsedInFilter("CLUB", String.valueOf(clubId));
        String sql = "DELETE FROM club WHERE club_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, clubId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // ===================== 관리자: 학생 =====================

    // 학생과 기본 버전을 함께 등록한다.
    public void insertStudent(Student student, StudentVersion firstVersion) {
        String sql = "INSERT INTO student (name_ko, name_original, grade, age, birthday, height, voice_actor, " +
                "hair_color, eye_color, school_id, club_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            setStudentValues(pstmt, student);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }

        // 방금 등록한 학생의 번호를 찾아서 기본 버전을 등록한다.
        int studentId = 0;
        String findSql = "SELECT MAX(student_id) FROM student WHERE name_ko = ? AND school_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(findSql)) {
            pstmt.setString(1, student.getNameKo());
            pstmt.setInt(2, student.getSchoolId());
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                studentId = rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }

        firstVersion.setStudentId(studentId);
        firstVersion.setIsDefault("Y");
        try {
            insertVersion(firstVersion);
        } catch (RuntimeException e) {
            // 버전 등록에 실패하면 버전 없는 학생이 남지 않도록 학생도 지운다.
            deleteStudent(studentId);
            throw e;
        }
    }

    public void updateStudent(Student student) {
        String sql = "UPDATE student SET name_ko = ?, name_original = ?, grade = ?, age = ?, birthday = ?, " +
                "height = ?, voice_actor = ?, hair_color = ?, eye_color = ?, school_id = ?, club_id = ? " +
                "WHERE student_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            setStudentValues(pstmt, student);
            pstmt.setInt(12, student.getStudentId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // INSERT와 UPDATE에서 ? 1~11번에 학생 정보를 넣는다.
    private void setStudentValues(PreparedStatement pstmt, Student student) throws SQLException {
        pstmt.setString(1, student.getNameKo());
        pstmt.setString(2, student.getNameOriginal());
        setNumber(pstmt, 3, student.getGrade());
        setNumber(pstmt, 4, student.getAge());
        pstmt.setString(5, student.getBirthday());
        setNumber(pstmt, 6, student.getHeight());
        pstmt.setString(7, student.getVoiceActor());
        pstmt.setString(8, student.getHairColor());
        pstmt.setString(9, student.getEyeColor());
        pstmt.setInt(10, student.getSchoolId());
        setNumber(pstmt, 11, student.getClubId());
    }

    // 숫자가 0이면 "값 없음(NULL)"으로 저장한다.
    private void setNumber(PreparedStatement pstmt, int index, int value) throws SQLException {
        if (value == 0) {
            pstmt.setNull(index, Types.INTEGER);
        } else {
            pstmt.setInt(index, value);
        }
    }

    // 학생을 지운다. 학생 버전도 함께 지운다. (대체 명칭, 좋아요, 즐겨찾기는 DB에서 함께 지워진다)
    public void deleteStudent(int studentId) {
        String sql1 = "DELETE FROM student_version WHERE student_id = ?";
        String sql2 = "DELETE FROM student WHERE student_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt1 = con.prepareStatement(sql1);
             PreparedStatement pstmt2 = con.prepareStatement(sql2)) {
            pstmt1.setInt(1, studentId);
            pstmt1.executeUpdate();
            pstmt2.setInt(1, studentId);
            pstmt2.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // ===================== 관리자: 학생 버전 =====================

    public void insertVersion(StudentVersion version) {
        if (version.getIsDefault().equals("Y")) {
            clearDefaultVersion(version.getStudentId());
        }
        String sql = "INSERT INTO student_version (version_name, display_name, is_default, image_url, " +
                "combat_role, combat_position, attack_type, defense_type, weapon_type, student_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            setVersionValues(pstmt, version);
            pstmt.setInt(10, version.getStudentId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void updateVersion(StudentVersion version) {
        StudentVersion before = getVersion(version.getVersionId());
        if (before.getIsDefault().equals("Y") && version.getIsDefault().equals("N")) {
            throw new RuntimeException("기본 버전은 다른 버전을 기본으로 지정한 뒤 변경할 수 있습니다.");
        }
        if (version.getIsDefault().equals("Y")) {
            clearDefaultVersion(version.getStudentId());
        }
        String sql = "UPDATE student_version SET version_name = ?, display_name = ?, is_default = ?, " +
                "image_url = ?, combat_role = ?, combat_position = ?, attack_type = ?, defense_type = ?, " +
                "weapon_type = ? WHERE version_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            setVersionValues(pstmt, version);
            pstmt.setInt(10, version.getVersionId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    private void setVersionValues(PreparedStatement pstmt, StudentVersion version) throws SQLException {
        pstmt.setString(1, version.getVersionName());
        pstmt.setString(2, version.getDisplayName());
        pstmt.setString(3, version.getIsDefault());
        pstmt.setString(4, version.getImageUrl());
        pstmt.setString(5, version.getRole());
        pstmt.setString(6, version.getPosition());
        pstmt.setString(7, version.getAttackType());
        pstmt.setString(8, version.getDefenseType());
        pstmt.setString(9, version.getWeaponType());
    }

    // 학생당 기본 버전은 하나뿐이므로 새 기본 버전을 지정하기 전에 기존 기본 버전을 해제한다.
    private void clearDefaultVersion(int studentId) {
        String sql = "UPDATE student_version SET is_default = 'N' WHERE student_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void deleteVersion(int versionId) {
        StudentVersion version = getVersion(versionId);
        if (version.getIsDefault().equals("Y")) {
            throw new RuntimeException("기본 버전을 삭제하려면 먼저 다른 버전을 기본으로 지정해 주세요.");
        }
        String sql = "DELETE FROM student_version WHERE version_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, versionId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // ===================== 관리자: 대체 명칭 =====================

    public void insertAltName(AltName altName) {
        String sql = "INSERT INTO alt_name (name, name_type, student_id) VALUES (?, ?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, altName.getName());
            pstmt.setString(2, altName.getNameType());
            pstmt.setInt(3, altName.getStudentId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void updateAltName(AltName altName) {
        String sql = "UPDATE alt_name SET name = ?, name_type = ? WHERE name_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, altName.getName());
            pstmt.setString(2, altName.getNameType());
            pstmt.setInt(3, altName.getNameId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void deleteAltName(int nameId) {
        String sql = "DELETE FROM alt_name WHERE name_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, nameId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // ===================== 관리자: 허용값 =====================

    public void insertValue(String field, String value) {
        String sql = "INSERT INTO catalog_value (field, value) VALUES (?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, field);
            pstmt.setString(2, value);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 허용값 이름을 바꾸면 그 값을 쓰던 학생 데이터와 월드컵 선별 조건도 함께 바꾼다.
    public void updateValue(String field, String oldValue, String newValue) {
        String column = getColumnName(field).substring(2);   // "v.attack_type" → "attack_type"
        String sql1 = "UPDATE catalog_value SET value = ? WHERE field = ? AND value = ?";
        String sql2 = "UPDATE " + getValueTable(field) + " SET " + column + " = ? WHERE " + column + " = ?";
        String sql3 = "UPDATE candidate_filter SET condition_value = ? WHERE filter_item = ? AND condition_value = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt1 = con.prepareStatement(sql1);
             PreparedStatement pstmt2 = con.prepareStatement(sql2);
             PreparedStatement pstmt3 = con.prepareStatement(sql3)) {
            pstmt1.setString(1, newValue);
            pstmt1.setString(2, field);
            pstmt1.setString(3, oldValue);
            pstmt1.executeUpdate();

            pstmt2.setString(1, newValue);
            pstmt2.setString(2, oldValue);
            pstmt2.executeUpdate();

            pstmt3.setString(1, newValue);
            pstmt3.setString(2, field);
            pstmt3.setString(3, oldValue);
            pstmt3.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    public void deleteValue(String field, String value) {
        String column = getColumnName(field).substring(2);
        String countSql = "SELECT COUNT(*) FROM " + getValueTable(field) + " WHERE " + column + " = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(countSql)) {
            pstmt.setString(1, value);
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new RuntimeException("학생 데이터에서 사용 중인 값이라 삭제할 수 없습니다.");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        checkNotUsedInFilter(field, value);

        String sql = "DELETE FROM catalog_value WHERE field = ? AND value = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, field);
            pstmt.setString(2, value);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 머리색, 눈색은 student 테이블에, 나머지는 student_version 테이블에 있다.
    private String getValueTable(String field) {
        if (field.equals("HAIR_COLOR") || field.equals("EYE_COLOR")) {
            return "student";
        }
        return "student_version";
    }

    // 월드컵 후보 선별 조건에서 사용 중인 값은 지울 수 없다.
    private void checkNotUsedInFilter(String item, String value) {
        String sql = "SELECT COUNT(*) FROM candidate_filter WHERE filter_item = ? AND condition_value = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, item);
            pstmt.setString(2, value);
            try (ResultSet rs = pstmt.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new RuntimeException("월드컵 후보 선별 조건에서 사용 중이라 삭제할 수 없습니다.");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }
}
