package final_project.domain;

import java.util.ArrayList;
import java.util.Collections;

// 진행 중인 월드컵 한 판. 대결 목록(matches)과 최종 우승 후보(winner)를 가진다.
public class Game {
    private int recordId;       // DB 참여 기록 번호 (비회원 게임은 0 → 저장하지 않음)
    private int worldcupId;
    private String title;
    private ArrayList<Match> matches = new ArrayList<>();
    private Candidate winner;   // 결승이 끝나면 우승 후보가 들어간다.

    // 후보 목록을 섞어서 첫 라운드 대결을 만든다.
    public static ArrayList<Match> makeFirstRound(ArrayList<Candidate> candidates) {
        ArrayList<Candidate> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled);
        return makeMatches(shuffled);
    }

    // 후보를 앞에서부터 두 명씩 짝지어 대결을 만든다.
    public static ArrayList<Match> makeMatches(ArrayList<Candidate> candidates) {
        ArrayList<Match> list = new ArrayList<>();
        int roundSize = candidates.size();
        for (int i = 0; i < roundSize; i += 2) {
            Match match = new Match();
            match.setRoundSize(roundSize);
            match.setMatchOrder(i / 2 + 1);
            match.setFirst(candidates.get(i));
            match.setSecond(candidates.get(i + 1));
            list.add(match);
        }
        return list;
    }

    // 아직 승자를 고르지 않은 첫 번째 대결을 돌려준다.
    public Match getCurrentMatch() {
        for (int i = 0; i < matches.size(); i++) {
            if (matches.get(i).getWinner() == null) {
                return matches.get(i);
            }
        }
        return null;
    }

    // 대결의 승자를 정한다.
    // 그 라운드가 모두 끝나면 다음 라운드 대결을 만들어 돌려준다. (없으면 빈 목록)
    public ArrayList<Match> choose(Match match, Candidate selected) {
        match.setWinner(selected);
        ArrayList<Match> nextRound = new ArrayList<>();

        // 같은 라운드의 승자들을 모은다. 아직 끝나지 않은 대결이 있으면 그대로 끝낸다.
        ArrayList<Candidate> roundWinners = new ArrayList<>();
        for (int i = 0; i < matches.size(); i++) {
            Match m = matches.get(i);
            if (m.getRoundSize() == match.getRoundSize()) {
                if (m.getWinner() == null) {
                    return nextRound;
                }
                roundWinners.add(m.getWinner());
            }
        }

        if (match.getRoundSize() == 2) {   // 결승이 끝났다.
            winner = selected;
        } else {
            nextRound = makeMatches(roundWinners);
            matches.addAll(nextRound);
        }
        return nextRound;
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

    public ArrayList<Match> getMatches() {
        return matches;
    }

    public void setMatches(ArrayList<Match> matches) {
        this.matches = matches;
    }

    public Candidate getWinner() {
        return winner;
    }

    public void setWinner(Candidate winner) {
        this.winner = winner;
    }
}
