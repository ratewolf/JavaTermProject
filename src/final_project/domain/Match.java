package final_project.domain;

// 월드컵 대결 한 번 (예: 8강 2번째 대결)
public class Match {
    private int matchId;        // DB에 저장된 대결 번호 (비회원 게임은 0)
    private int roundSize;      // 8강이면 8, 결승이면 2
    private int matchOrder;     // 그 라운드의 몇 번째 대결인지
    private Candidate first;
    private Candidate second;
    private Candidate winner;   // 아직 고르지 않았으면 null

    public String getRoundName() {
        if (roundSize == 2) {
            return "결승";
        }
        return roundSize + "강";
    }

    public int getMatchId() {
        return matchId;
    }

    public void setMatchId(int matchId) {
        this.matchId = matchId;
    }

    public int getRoundSize() {
        return roundSize;
    }

    public void setRoundSize(int roundSize) {
        this.roundSize = roundSize;
    }

    public int getMatchOrder() {
        return matchOrder;
    }

    public void setMatchOrder(int matchOrder) {
        this.matchOrder = matchOrder;
    }

    public Candidate getFirst() {
        return first;
    }

    public void setFirst(Candidate first) {
        this.first = first;
    }

    public Candidate getSecond() {
        return second;
    }

    public void setSecond(Candidate second) {
        this.second = second;
    }

    public Candidate getWinner() {
        return winner;
    }

    public void setWinner(Candidate winner) {
        this.winner = winner;
    }
}
