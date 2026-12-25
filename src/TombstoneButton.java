import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** 墓碑/石板主题按钮：原版 Options 石按钮切片做底，绿色描边文字。 */
public class TombstoneButton extends JButton {
    private static final BufferedImage LEFT =
            Assets.load("graphics/Screen/UiOptionsButtonLeft.png");
    private static final BufferedImage MIDDLE =
            Assets.load("graphics/Screen/UiOptionsButtonMiddle.png");
    private static final BufferedImage RIGHT =
            Assets.load("graphics/Screen/UiOptionsButtonRight.png");
    private static final BufferedImage DOWN_LEFT =
            Assets.load("graphics/Screen/UiOptionsButtonDownLeft.png");
    private static final BufferedImage DOWN_MIDDLE =
            Assets.load("graphics/Screen/UiOptionsButtonDownMiddle.png");
    private static final BufferedImage DOWN_RIGHT =
            Assets.load("graphics/Screen/UiOptionsButtonDownRight.png");

    public TombstoneButton(String text) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(new Font(UiTheme.FANCY_FONT, Font.BOLD, 17));
    }

    @Override
    protected void paintComponent(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            boolean down = getModel().isArmed() && getModel().isPressed();
            BufferedImage left = down ? DOWN_LEFT : LEFT;
            BufferedImage middle = down ? DOWN_MIDDLE : MIDDLE;
            BufferedImage right = down ? DOWN_RIGHT : RIGHT;

            g.drawImage(left, 0, 0, left.getWidth(), h,
                    0, 0, left.getWidth(), left.getHeight(), null);
            int middleX = left.getWidth();
            int middleW = w - left.getWidth() - right.getWidth();
            g.drawImage(middle, middleX, 0, middleX + middleW, h,
                    0, 0, middle.getWidth(), middle.getHeight(), null);
            g.drawImage(right, w - right.getWidth(), 0, w, h,
                    0, 0, right.getWidth(), right.getHeight(), null);

            String text = getText();
            if (text != null && !text.isEmpty()) {
                FontMetrics fm = g.getFontMetrics(getFont());
                int baseline = (h - fm.getHeight()) / 2 + fm.getAscent() - 1;
                boolean active = down || getModel().isRollover();
                UiTheme.drawOutlinedString(g, text, w / 2f, baseline, getFont(),
                        active ? new Color(173, 255, 132) : new Color(111, 228, 93),
                        new Color(25, 47, 21), 2.8f);
            }
        } finally {
            g.dispose();
        }
    }
}
