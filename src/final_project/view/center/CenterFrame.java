package final_project.view.center;

import java.awt.*;

// 창을 화면 가운데에 놓기 위한 좌표를 계산한다.
public class CenterFrame {
    public static Point getLocation(int width, int height) {
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screenSizeDim = toolkit.getScreenSize();

        int sw = screenSizeDim.width;
        int sh = screenSizeDim.height;

        int x = (sw - width) / 2;
        int y = (sh - height) / 2;
        if (x < 0) {
            x = 0;
        }
        if (y < 0) {
            y = 0;
        }

        return new Point(x, y);
    }
}
