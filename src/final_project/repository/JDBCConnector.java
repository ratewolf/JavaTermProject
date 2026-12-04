package final_project.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class JDBCConnector {
    private static final String DRIVER_PATH = "oracle.jdbc.driver.OracleDriver";
    private static final String URL = "jdbc:oracle:thin:@localhost:1521/xe";
    private static final String USER = "C##dbsoft";
    private static final String PASSWORD = "1234";

    private JDBCConnector() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(DRIVER_PATH);
        } catch (ClassNotFoundException exception) {
            throw new SQLException("실행 클래스패스에 Oracle JDBC 드라이버(ojdbc11.jar)를 추가하세요.", exception);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
