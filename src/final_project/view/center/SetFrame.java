package final_project.view.center;

import javax.swing.*;
import java.awt.*;

public class SetFrame {
    // 메인 창: 닫으면 프로그램이 끝난다.
    public static void setFrame(JFrame frame, String title, int w, int h) {
        frame.setTitle(title);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        Point point = CenterFrame.getLocation(w, h);
        frame.setBounds(point.x, point.y, w, h);
        frame.setVisible(true);
    }

    // 보조 창(상세 정보, 통계): 닫아도 그 창만 사라진다.
    public static void setSubFrame(JFrame frame, String title, int w, int h) {
        frame.setTitle(title);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        Point point = CenterFrame.getLocation(w, h);
        frame.setBounds(point.x, point.y, w, h);
        frame.setVisible(true);
    }
}
