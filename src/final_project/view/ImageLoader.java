package final_project.view;

import javax.swing.*;
import java.awt.*;
import java.net.URI;
import java.net.URL;

// 인터넷 이미지 주소로 ImageIcon을 만든다.
public class ImageLoader {
    // 이미지를 가로 width, 세로 height 안에 들어가도록 줄여서 돌려준다.
    // 주소가 없거나 이미지를 읽지 못하면 null을 돌려준다.
    public static ImageIcon getIcon(String imageUrl, int width, int height) {
        if (imageUrl == null || imageUrl.trim().equals("")) {
            return null;
        }
        try {
            URL url = new URI(imageUrl.trim()).toURL();
            ImageIcon icon = new ImageIcon(url);
            int iconWidth = icon.getIconWidth();
            int iconHeight = icon.getIconHeight();
            if (iconWidth <= 0 || iconHeight <= 0) {
                return null;
            }

            // 가로와 세로 중 더 많이 줄여야 하는 비율에 맞춘다. (그림 비율 유지)
            double ratio = Math.min((double) width / iconWidth, (double) height / iconHeight);
            int newWidth = (int) (iconWidth * ratio);
            int newHeight = (int) (iconHeight * ratio);
            Image image = icon.getImage().getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
            return new ImageIcon(image);
        } catch (Exception e) {
            return null;
        }
    }

    // 이미지가 있으면 이미지를, 없으면 글자(text)를 보여 주는 JLabel을 만든다.
    public static JLabel makeImageLabel(String imageUrl, String text, int width, int height) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setPreferredSize(new Dimension(width, height));
        ImageIcon icon = getIcon(imageUrl, width, height);
        if (icon != null) {
            label.setText("");
            label.setIcon(icon);
        }
        return label;
    }
}
