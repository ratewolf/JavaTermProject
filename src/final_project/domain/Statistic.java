package final_project.domain;

// 통계 표의 한 줄 (학생 버전, 학교 등 기준 하나에 대한 집계 결과)
public class Statistic {
    private String name;
    private int matchCount;      // 대결에 나온 횟수
    private int winCount;        // 대결에서 이긴 횟수
    private int championCount;   // 우승한 횟수
    private int recordCount;     // 이 후보가 들어 있는 월드컵의 완료 기록 수

    // 승률 = 승리 수 / 대결 수
    public String getWinRate() {
        return percent(winCount, matchCount);
    }

    // 우승률 = 우승 수 / 완료 기록 수
    public String getChampionRate() {
        return percent(championCount, recordCount);
    }

    private String percent(int part, int total) {
        if (total == 0) {
            return "기록 없음";
        }
        double rate = part * 100.0 / total;
        return String.format("%.1f%%", rate);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getMatchCount() {
        return matchCount;
    }

    public void setMatchCount(int matchCount) {
        this.matchCount = matchCount;
    }

    public int getWinCount() {
        return winCount;
    }

    public void setWinCount(int winCount) {
        this.winCount = winCount;
    }

    public int getChampionCount() {
        return championCount;
    }

    public void setChampionCount(int championCount) {
        this.championCount = championCount;
    }

    public int getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(int recordCount) {
        this.recordCount = recordCount;
    }
}
