package final_project.repository;

import java.sql.SQLException;

// Oracle 오류 번호를 사용자가 이해할 수 있는 한글 메시지로 바꾼다.
public class ErrorMessage {
    public static String of(SQLException e) {
        switch (e.getErrorCode()) {
            case 1:
                return "이미 등록된 값입니다.";
            case 1400:
                return "필수 입력값을 채워 주세요.";
            case 2290:
                return "허용되지 않는 입력값입니다.";
            case 2291:
                return "연결할 데이터가 없습니다. (선택한 학교와 동아리가 맞는지 확인하세요)";
            case 2292:
                return "다른 데이터에서 사용 중이라 삭제할 수 없습니다.";
            case 12899:
                return "입력값이 너무 깁니다.";
            case 904:
            case 942:
                return "테이블 구성이 올바르지 않습니다. README의 SQL 파일을 실행했는지 확인하세요.";
            case 1017:
                return "Oracle 계정 또는 비밀번호를 확인하세요.";
            default:
                return "데이터베이스 오류: " + e.getMessage();
        }
    }
}
