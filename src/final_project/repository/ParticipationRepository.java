package final_project.repository;

import final_project.domain.Candidate;
import final_project.domain.Game;
import final_project.domain.Match;
import final_project.domain.ParticipationRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Random;

// 회원의 월드컵 참여 기록과 대결 결과를 저장하고 불러오는 클래스
// (비회원 게임은 저장하지 않으므로 이 클래스를 쓰지 않는다)
public class ParticipationRepository {
    public static final String LINK_PREFIX = "pyc://result/";

    // 이 회원이 이 월드컵에서 진행 중인 기록 번호. 없으면 0
    public int findInProgressRecord(String memberId, int worldcupId) {
        int recordId = 0;
        String sql = "SELECT record_id FROM participation " +
                "WHERE member_id = ? AND worldcup_id = ? AND status = 'IN_PROGRESS'";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            pstmt.setInt(2, worldcupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    recordId = rs.getInt("record_id");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return recordId;
    }

    // 새 참여 기록을 만들고 첫 라운드 대결을 저장한다. 만든 기록 번호를 돌려준다.
    public int start(String memberId, int worldcupId, ArrayList<Candidate> candidates) {
        String sql = "INSERT INTO participation (member_id, worldcup_id) VALUES (?, ?)";
        String startSql = "UPDATE worldcup SET first_started_at = NVL(first_started_at, SYSTIMESTAMP) WHERE worldcup_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql);
             PreparedStatement pstmt2 = con.prepareStatement(startSql)) {
            pstmt.setString(1, memberId);
            pstmt.setInt(2, worldcupId);
            pstmt.executeUpdate();
            // 처음 참여가 시작된 시각을 기록한다. (이후 후보 구성 변경 불가)
            pstmt2.setInt(1, worldcupId);
            pstmt2.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }

        // 진행 중 기록은 회원·월드컵당 하나뿐이므로 이렇게 방금 만든 기록 번호를 찾을 수 있다.
        int recordId = findInProgressRecord(memberId, worldcupId);
        insertMatches(recordId, Game.makeFirstRound(candidates));
        return recordId;
    }

    // 대결 목록을 저장한다. (아직 승자는 없다)
    private void insertMatches(int recordId, ArrayList<Match> matches) {
        String sql = "INSERT INTO worldcup_match (record_id, round_size, match_order, " +
                "first_candidate_id, second_candidate_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            for (int i = 0; i < matches.size(); i++) {
                Match match = matches.get(i);
                pstmt.setInt(1, recordId);
                pstmt.setInt(2, match.getRoundSize());
                pstmt.setInt(3, match.getMatchOrder());
                pstmt.setInt(4, match.getFirst().getCandidateId());
                pstmt.setInt(5, match.getSecond().getCandidateId());
                pstmt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 저장된 참여 기록을 읽어 Game 객체로 만든다.
    public Game loadGame(int recordId) {
        Game game = new Game();
        game.setRecordId(recordId);
        int winnerId = 0;

        String sql = "SELECT p.worldcup_id, p.winner_candidate_id, w.title " +
                "FROM participation p, worldcup w WHERE p.worldcup_id = w.worldcup_id AND p.record_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, recordId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    throw new RuntimeException("참여 기록을 찾을 수 없습니다.");
                }
                game.setWorldcupId(rs.getInt("worldcup_id"));
                game.setTitle(rs.getString("title"));
                winnerId = rs.getInt("winner_candidate_id");   // 완료 전이면 0
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }

        WorldcupRepository worldcupRepository = new WorldcupRepository();
        ArrayList<Candidate> candidates = worldcupRepository.getCandidates(game.getWorldcupId());

        String matchSql = "SELECT match_id, round_size, match_order, first_candidate_id, second_candidate_id, " +
                "winner_candidate_id FROM worldcup_match WHERE record_id = ? ORDER BY round_size DESC, match_order";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(matchSql)) {
            pstmt.setInt(1, recordId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Match match = new Match();
                    match.setMatchId(rs.getInt("match_id"));
                    match.setRoundSize(rs.getInt("round_size"));
                    match.setMatchOrder(rs.getInt("match_order"));
                    match.setFirst(findCandidate(candidates, rs.getInt("first_candidate_id")));
                    match.setSecond(findCandidate(candidates, rs.getInt("second_candidate_id")));
                    match.setWinner(findCandidate(candidates, rs.getInt("winner_candidate_id")));
                    game.getMatches().add(match);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }

        game.setWinner(findCandidate(candidates, winnerId));
        return game;
    }

    // 후보 목록에서 번호가 같은 후보를 찾는다. 없으면(0 포함) null
    private Candidate findCandidate(ArrayList<Candidate> candidates, int candidateId) {
        for (int i = 0; i < candidates.size(); i++) {
            if (candidates.get(i).getCandidateId() == candidateId) {
                return candidates.get(i);
            }
        }
        return null;
    }

    // 사용자가 한 번 선택한 결과를 저장한다.
    // game.choose()를 부른 뒤에 호출한다. nextRound는 choose()가 새로 만든 대결 목록이다.
    public void saveChoice(Game game, Match match, ArrayList<Match> nextRound) {
        String sql = "UPDATE worldcup_match SET winner_candidate_id = ? WHERE match_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, match.getWinner().getCandidateId());
            pstmt.setInt(2, match.getMatchId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }

        insertMatches(game.getRecordId(), nextRound);

        if (game.getWinner() != null) {
            // 결승까지 끝났으면 완료 처리
            String doneSql = "UPDATE participation SET status = 'COMPLETED', winner_candidate_id = ?, " +
                    "completed_at = SYSTIMESTAMP, last_saved_at = SYSTIMESTAMP WHERE record_id = ?";
            try (Connection con = JDBCConnector.getConnection();
                 PreparedStatement pstmt = con.prepareStatement(doneSql)) {
                pstmt.setInt(1, game.getWinner().getCandidateId());
                pstmt.setInt(2, game.getRecordId());
                pstmt.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(ErrorMessage.of(e));
            }
        } else {
            String saveSql = "UPDATE participation SET last_saved_at = SYSTIMESTAMP WHERE record_id = ?";
            try (Connection con = JDBCConnector.getConnection();
                 PreparedStatement pstmt = con.prepareStatement(saveSql)) {
                pstmt.setInt(1, game.getRecordId());
                pstmt.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(ErrorMessage.of(e));
            }
        }
    }

    // 진행 중인 기록을 지운다. (대결 기록은 DB에서 함께 지워진다)
    public void deleteRecord(int recordId) {
        String sql = "DELETE FROM participation WHERE record_id = ? AND status = 'IN_PROGRESS'";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, recordId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 회원의 참여 기록 목록 (최근 저장 순)
    public ArrayList<ParticipationRecord> getHistory(String memberId) {
        ArrayList<ParticipationRecord> recordList = new ArrayList<>();
        String sql = "SELECT p.record_id, p.worldcup_id, w.title, p.status, p.is_result_shared, v.display_name, " +
                "TO_CHAR(p.started_at, 'YYYY-MM-DD HH24:MI') AS started_at, " +
                "TO_CHAR(p.last_saved_at, 'YYYY-MM-DD HH24:MI') AS last_saved_at, " +
                "TO_CHAR(p.completed_at, 'YYYY-MM-DD HH24:MI') AS completed_at " +
                "FROM participation p " +
                "JOIN worldcup w ON w.worldcup_id = p.worldcup_id " +
                "LEFT JOIN worldcup_candidate c ON c.candidate_id = p.winner_candidate_id " +
                "LEFT JOIN student_version v ON v.version_id = c.version_id " +
                "WHERE p.member_id = ? ORDER BY p.last_saved_at DESC";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ParticipationRecord record = new ParticipationRecord();
                    record.setRecordId(rs.getInt("record_id"));
                    record.setWorldcupId(rs.getInt("worldcup_id"));
                    record.setTitle(rs.getString("title"));
                    record.setStatus(rs.getString("status"));
                    record.setShared(rs.getString("is_result_shared"));
                    record.setChampionName(rs.getString("display_name"));
                    record.setStartedAt(rs.getString("started_at"));
                    record.setLastSavedAt(rs.getString("last_saved_at"));
                    record.setCompletedAt(rs.getString("completed_at"));
                    recordList.add(record);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return recordList;
    }

    // ===================== 결과 공유 =====================

    // 공유 중이면 공유 코드를, 아니면 null을 돌려준다.
    public String getShareToken(int recordId) {
        String token = null;
        String sql = "SELECT result_share_token FROM participation WHERE record_id = ? AND is_result_shared = 'Y'";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, recordId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    token = rs.getString("result_share_token");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return token;
    }

    // 결과 공유를 켜고 공유 링크를 돌려준다. 공개 월드컵의 완료 기록만 공유할 수 있다.
    public String share(Game game) {
        WorldcupRepository worldcupRepository = new WorldcupRepository();
        if (!worldcupRepository.findById(game.getWorldcupId()).isPublic()) {
            throw new RuntimeException("공개 월드컵의 결과만 공유할 수 있습니다.");
        }
        String token = getShareToken(game.getRecordId());
        if (token == null) {
            token = makeToken();
        }
        String sql = "UPDATE participation SET is_result_shared = 'Y', result_share_token = ? " +
                "WHERE record_id = ? AND status = 'COMPLETED'";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, token);
            pstmt.setInt(2, game.getRecordId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return LINK_PREFIX + token;
    }

    public void unshare(int recordId) {
        String sql = "UPDATE participation SET is_result_shared = 'N', result_share_token = NULL WHERE record_id = ?";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, recordId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
    }

    // 영문 소문자와 숫자 20자로 된 공유 코드를 만든다.
    private String makeToken() {
        String letters = "abcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        String token = "";
        for (int i = 0; i < 20; i++) {
            token += letters.charAt(random.nextInt(letters.length()));
        }
        return token;
    }

    // 공유 링크로 참여 기록 번호를 찾는다. 공유 중이 아니거나 공개 월드컵이 아니면 0
    public int findSharedRecord(String link) {
        String token = link.trim();
        if (token.startsWith(LINK_PREFIX)) {
            token = token.substring(LINK_PREFIX.length());
        }
        int recordId = 0;
        String sql = "SELECT p.record_id FROM participation p, worldcup w " +
                "WHERE p.worldcup_id = w.worldcup_id AND p.result_share_token = ? " +
                "AND p.is_result_shared = 'Y' AND p.status = 'COMPLETED' AND w.visibility = 'PUBLIC'";
        try (Connection con = JDBCConnector.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, token);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    recordId = rs.getInt("record_id");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(ErrorMessage.of(e));
        }
        return recordId;
    }
}
