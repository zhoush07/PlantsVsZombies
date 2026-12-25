import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.function.DoubleConsumer;

/**
 * 游戏内“菜单”弹窗。
 * 面板、滑块槽/滑块、底部石按钮全部用原版 Options 菜单素材；
 * 文字和交互由这里绘制，不自己画石板或滑杆造型。
 */
public class GameOptionsPanel extends JPanel {
    private static final int DW = 423, DH = 498;
    private static final BufferedImage MENU = Assets.load("graphics/Screen/UiOptionsMenu.png");
    private static final BufferedImage SLOT = Assets.load("graphics/Screen/UiOptionsSliderSlot.png");
    private static final BufferedImage KNOB = Assets.load("graphics/Screen/UiOptionsSliderKnob.png");
    private static final BufferedImage BTN_L = Assets.load("graphics/Screen/UiOptionsButtonLeft.png");
    private static final BufferedImage BTN_M = Assets.load("graphics/Screen/UiOptionsButtonMiddle.png");
    private static final BufferedImage BTN_R = Assets.load("graphics/Screen/UiOptionsButtonRight.png");
    private static final BufferedImage BTN_DL = Assets.load("graphics/Screen/UiOptionsButtonDownLeft.png");
    private static final BufferedImage BTN_DM = Assets.load("graphics/Screen/UiOptionsButtonDownMiddle.png");
    private static final BufferedImage BTN_DR = Assets.load("graphics/Screen/UiOptionsButtonDownRight.png");
    private static final BufferedImage CHECKBOX_ON = Assets.load("graphics/Screen/UiOptionsCheckboxOn.png");
    private static final BufferedImage CHECKBOX_OFF = Assets.load("graphics/Screen/UiOptionsCheckboxOff.png");

    private static final int MUSIC = 0, SOUND = 1, SPEED = 2;
    private static final int TRACK_X = 200, TRACK_W = 135, TRACK_H = 10;
    private static final int KNOB_W = 22, KNOB_H = 29;
    private static final int[] ROW_CENTER = {185, 226, 267};
    private static final int LABEL_RIGHT = 187;
    /** 滑杆提示下方、四个石按钮上方的一整行“声音：开/关”可点击区。 */
    private static final Rectangle MUTE_HIT = new Rectangle(136, 306, 151, 56);
    private static final double SPEED_MIN = 1.0, SPEED_MAX = 4.0, SPEED_STEP = 0.05;

    private static final int[][] BUTTON_RECTS = {
            {26, 381, 177, 44}, {220, 381, 177, 44},
            {26, 431, 177, 44}, {220, 431, 177, 44}
    };
    private static final String[] BUTTON_LABELS = {
            "回到游戏", "重新开始本关", "回到主界面", "植物僵尸图鉴"
    };

    private final Runnable onResume;
    private final Runnable onRestart;
    private final Runnable onMainMenu;
    private final Runnable onAlmanac;
    private final DoubleConsumer onSpeedChange;

    private double speed = SPEED_MIN;
    private int activeSlider = -1;
    private int hoverSlider = -1;
    private int pressedButton = -1;
    private int hoverButton = -1;
    private boolean hoverMute;
    private boolean pressedMute;

    public GameOptionsPanel(Runnable onResume, Runnable onRestart,
                            Runnable onMainMenu, Runnable onAlmanac,
                            DoubleConsumer onSpeedChange) {
        this.onResume = onResume;
        this.onRestart = onRestart;
        this.onMainMenu = onMainMenu;
        this.onAlmanac = onAlmanac;
        this.onSpeedChange = onSpeedChange;
        setOpaque(false);
        setLayout(null);

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                double dx = designX(e), dy = designY(e);
                int slider = sliderAt(dx, dy);
                if (slider >= 0) {
                    activeSlider = slider;
                    updateSlider(slider, dx);
                    return;
                }
                if (muteAt(dx, dy)) {
                    pressedMute = true;
                    repaint();
                    return;
                }
                int button = buttonAt(dx, dy);
                if (button >= 0) {
                    pressedButton = button;
                    repaint();
                }
            }

            @Override public void mouseDragged(MouseEvent e) {
                if (activeSlider >= 0) updateSlider(activeSlider, designX(e));
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (activeSlider >= 0) {
                    activeSlider = -1;
                    SoundManager.play(SoundEffect.CLICK);
                    repaint();
                    return;
                }
                if (pressedMute) {
                    pressedMute = false;
                    if (muteAt(designX(e), designY(e))) toggleMute();
                    repaint();
                    return;
                }
                if (pressedButton >= 0) {
                    int button = pressedButton;
                    pressedButton = -1;
                    if (buttonAt(designX(e), designY(e)) == button) activate(button);
                    repaint();
                }
            }

            @Override public void mouseMoved(MouseEvent e) {
                refreshHover(designX(e), designY(e));
            }

            @Override public void mouseExited(MouseEvent e) {
                hoverSlider = hoverButton = -1;
                hoverMute = false;
                if (activeSlider < 0 && pressedButton < 0 && !pressedMute) setCursor(Cursor.getDefaultCursor());
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void openWithSpeed(double speed) {
        setSpeed(speed);
        activeSlider = -1;
        hoverSlider = -1;
        pressedButton = -1;
        hoverButton = -1;
        hoverMute = false;
        pressedMute = false;
        setCursor(Cursor.getDefaultCursor());
        repaint();
    }

    private void setSpeed(double value) {
        this.speed = Math.max(SPEED_MIN, Math.min(SPEED_MAX, value));
    }

    private double designX(MouseEvent e) {
        return e.getX() * DW / (double) Math.max(1, getWidth());
    }

    private double designY(MouseEvent e) {
        return e.getY() * DH / (double) Math.max(1, getHeight());
    }

    private int sliderAt(double x, double y) {
        if (x < TRACK_X - 5 || x > TRACK_X + TRACK_W + 5) return -1;
        for (int i = 0; i < ROW_CENTER.length; i++) {
            if (Math.abs(y - ROW_CENTER[i]) <= 15) return i;
        }
        return -1;
    }

    private int buttonAt(double x, double y) {
        for (int i = 0; i < BUTTON_RECTS.length; i++) {
            int[] r = BUTTON_RECTS[i];
            if (x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]) return i;
        }
        return -1;
    }

    private boolean muteAt(double x, double y) {
        return MUTE_HIT.contains(x, y);
    }

    /** 直接切换唯一的全局静音状态；之后再回到主菜单也保持一致。 */
    private void toggleMute() {
        boolean nowMuted = !SoundManager.isMuted();
        SoundManager.setMuted(nowMuted);
        if (!nowMuted) SoundManager.play(SoundEffect.CLICK);
        repaint();
    }

    private void refreshHover(double x, double y) {
        int slider = activeSlider < 0 ? sliderAt(x, y) : activeSlider;
        int button = activeSlider < 0 ? buttonAt(x, y) : -1;
        boolean mute = activeSlider < 0 && button < 0 && muteAt(x, y);
        if (slider != hoverSlider || button != hoverButton || mute != hoverMute) {
            hoverSlider = slider;
            hoverButton = button;
            hoverMute = mute;
            setCursor(slider >= 0 || button >= 0 || mute
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            repaint();
        }
    }

    private void updateSlider(int slider, double mouseX) {
        double usable = TRACK_W - KNOB_W;
        double ratio = (mouseX - TRACK_X - KNOB_W / 2.0) / usable;
        ratio = Math.max(0, Math.min(1, ratio));
        if (slider == MUSIC) {
            SoundManager.setMusicVolume((float) (Math.round(ratio * 100) / 100.0));
        } else if (slider == SOUND) {
            SoundManager.setSfxVolume((float) (Math.round(ratio * 100) / 100.0));
        } else {
            double v = SPEED_MIN + ratio * (SPEED_MAX - SPEED_MIN);
            v = Math.round(v / SPEED_STEP) * SPEED_STEP;
            v = Math.max(SPEED_MIN, Math.min(SPEED_MAX, v));
            if (Math.abs(v - speed) > 0.0001) {
                speed = v;
                onSpeedChange.accept(v);
            }
        }
        repaint();
    }

    private void activate(int button) {
        SoundManager.play(SoundEffect.CLICK);
        if (button == 0) onResume.run();
        else if (button == 1) onRestart.run();
        else if (button == 2) onMainMenu.run();
        else onAlmanac.run();
    }

    private double sliderValue(int slider) {
        if (slider == MUSIC) return SoundManager.getMusicVolume();
        if (slider == SOUND) return SoundManager.getSfxVolume();
        return (speed - SPEED_MIN) / (SPEED_MAX - SPEED_MIN);
    }

    @Override
    protected void paintComponent(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.scale(getWidth() / (double) DW, getHeight() / (double) DH);

            g.drawImage(MENU, 0, 0, null);

            // 原版面板上本来刻着 MENU；面板内再补一个中文小标题。
            UiTheme.drawOutlinedString(g, "选项", DW / 2f, 151,
                    UiTheme.font(Font.BOLD, 17), new Color(250, 224, 135),
                    new Color(32, 26, 45), 2.4f);

            for (int i = 0; i < ROW_CENTER.length; i++) drawSlider(g, i);

            String hint = "拖动滑块即可调节";
            Font hintFont = UiTheme.font(Font.PLAIN, 12.5f);
            FontMetrics hfm = g.getFontMetrics(hintFont);
            g.setFont(hintFont);
            g.setColor(new Color(34, 30, 47, 160));
            g.drawString(hint, (DW - hfm.stringWidth(hint)) / 2 + 1, 303);
            g.setColor(new Color(166, 169, 198));
            g.drawString(hint, (DW - hfm.stringWidth(hint)) / 2, 302);

            drawMuteToggle(g);
            for (int i = 0; i < BUTTON_RECTS.length; i++) drawButton(g, i);
        } finally {
            g.dispose();
        }
    }

    private void drawSlider(Graphics2D g, int slider) {
        int row = ROW_CENTER[slider];
        String label;
        if (slider == MUSIC) {
            label = "背景音乐 " + Math.round(SoundManager.getMusicVolume() * 100) + "%";
        } else if (slider == SOUND) {
            label = "音效 " + Math.round(SoundManager.getSfxVolume() * 100) + "%";
        } else {
            label = "倍速 " + String.format(Locale.ROOT, "%.2fx", speed);
        }

        Font labelFont = UiTheme.font(Font.BOLD, 14.5f);
        FontMetrics fm = g.getFontMetrics(labelFont);
        g.setFont(labelFont);
        int tx = LABEL_RIGHT - fm.stringWidth(label);
        int ty = row + fm.getAscent() / 2 - 2;
        g.setColor(new Color(31, 26, 44, 180));
        g.drawString(label, tx + 1, ty + 1);
        g.setColor(slider == hoverSlider || slider == activeSlider
                ? new Color(211, 252, 183) : new Color(236, 236, 246));
        g.drawString(label, tx, ty);

        int tySlot = row - TRACK_H / 2;
        g.drawImage(SLOT, TRACK_X, tySlot, null);
        double ratio = Math.max(0, Math.min(1, sliderValue(slider)));
        double kx = TRACK_X + KNOB_W / 2.0 + ratio * (TRACK_W - KNOB_W);
        int kxInt = (int) Math.round(kx - KNOB_W / 2.0);
        g.drawImage(KNOB, kxInt, row - KNOB_H / 2, null);
    }

    private void drawButton(Graphics2D g, int index) {
        int[] r = BUTTON_RECTS[index];
        int x = r[0], y = r[1], w = r[2], h = r[3];
        boolean down = pressedButton == index;
        BufferedImage left = down ? BTN_DL : BTN_L;
        BufferedImage middle = down ? BTN_DM : BTN_M;
        BufferedImage right = down ? BTN_DR : BTN_R;
        g.drawImage(left, x, y, x + left.getWidth(), y + h,
                0, 0, left.getWidth(), left.getHeight(), null);
        int midX = x + left.getWidth(), midW = w - left.getWidth() - right.getWidth();
        g.drawImage(middle, midX, y, midX + midW, y + h,
                0, 0, middle.getWidth(), middle.getHeight(), null);
        g.drawImage(right, x + w - right.getWidth(), y, x + w, y + h,
                0, 0, right.getWidth(), right.getHeight(), null);

        Font f = new Font(UiTheme.FANCY_FONT, Font.BOLD, 18);
        FontMetrics fm = g.getFontMetrics(f);
        int baseline = y + (h - fm.getHeight()) / 2 + fm.getAscent() - 1;
        Color fill = hoverButton == index || down
                ? new Color(172, 255, 127) : new Color(108, 227, 91);
        UiTheme.drawOutlinedString(g, BUTTON_LABELS[index], x + w / 2f, baseline, f,
                fill, new Color(26, 49, 22), 2.8f);
    }

    private void drawMuteToggle(Graphics2D g) {
        boolean muted = SoundManager.isMuted();
        String label = muted ? "声音：关" : "声音：开";
        Font font = UiTheme.font(Font.BOLD, 16);
        FontMetrics fm = g.getFontMetrics(font);
        int boxW = 42, boxH = 39;
        int gap = 8;
        int groupW = boxW + gap + fm.stringWidth(label);
        int bx = (DW - groupW) / 2;
        int by = 316;

        g.drawImage(muted ? CHECKBOX_OFF : CHECKBOX_ON, bx, by, boxW, boxH, null);
        g.setFont(font);
        int baseline = by + (boxH - fm.getHeight()) / 2 + fm.getAscent();
        int tx = bx + boxW + gap;
        g.setColor(new Color(31, 26, 44, 180));
        g.drawString(label, tx + 1, baseline + 1);
        Color fill = hoverMute || pressedMute
                ? new Color(211, 252, 183)
                : muted ? new Color(255, 184, 132) : new Color(236, 236, 246);
        g.setColor(fill);
        g.drawString(label, tx, baseline);
    }
}
