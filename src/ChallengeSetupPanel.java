import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** 生存模式配置界面：昼夜、总数、波数、起始阳光、出怪速度、僵尸池。 */
public class ChallengeSetupPanel extends JPanel {
    private static final int W = 1120, H = 650;
    private static final int NONE = -1;
    private static final int DAY = 0, NIGHT = 1;
    private static final int TOTAL_MINUS = 2, TOTAL_PLUS = 3;
    private static final int WAVE_MINUS = 4, WAVE_PLUS = 5;
    private static final int SUN_MINUS = 6, SUN_PLUS = 7;
    private static final int SPEED_BASE = 10;   // + 0..3
    private static final int ZOMBIE_BASE = 20;  // + 0..6
    private static final int START = 30, BACK = 31;

    private static final int LABEL_X = 150;
    private static final int ROW_DAY = 152, ROW_TOTAL = 204, ROW_WAVE = 256, ROW_SUN = 308,
            ROW_SPEED = 360;

    private static final int BUTTON_H = 42;
    private static final Font CHOICE_FONT = UiTheme.font(Font.BOLD, 16);
    private static final Font SPEED_FONT = UiTheme.font(Font.BOLD, 15);
    private static final Font STEP_FONT = UiTheme.font(Font.BOLD, 22);
    private static final Font BOTTOM_FONT = UiTheme.font(Font.BOLD, 19);
    private static final Font START_FONT = UiTheme.font(Font.BOLD, 21);

    /** 按实际文案宽度算按钮宽，避免所有按钮一刀切。 */
    private static int fitWidth(String text, Font font, int totalPadding, int minWidth) {
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        int textW;
        try {
            textW = sg.getFontMetrics(font).stringWidth(text);
        } finally {
            sg.dispose();
        }
        return Math.max(minWidth, textW + totalPadding);
    }

    private static final int DAY_W = fitWidth("● 白天", CHOICE_FONT, 34, 76);
    private static final Rectangle DAY_RECT = new Rectangle(366, 131, DAY_W, BUTTON_H);
    private static final Rectangle NIGHT_RECT = new Rectangle(DAY_RECT.x + DAY_W + 10, 131,
            fitWidth("● 夜晚", CHOICE_FONT, 34, 76), BUTTON_H);
    private static final int HINT_X = Math.max(620, NIGHT_RECT.x + NIGHT_RECT.width + 20);
    private static final int STEP_W = fitWidth("−", STEP_FONT, 24, 48);
    private static final Rectangle TOTAL_MINUS_RECT = new Rectangle(366, 183, STEP_W, BUTTON_H);
    private static final Rectangle TOTAL_PLUS_RECT = new Rectangle(516, 183, STEP_W, BUTTON_H);
    private static final Rectangle WAVE_MINUS_RECT = new Rectangle(366, 235, STEP_W, BUTTON_H);
    private static final Rectangle WAVE_PLUS_RECT = new Rectangle(516, 235, STEP_W, BUTTON_H);
    private static final Rectangle SUN_MINUS_RECT = new Rectangle(366, 287, STEP_W, BUTTON_H);
    private static final Rectangle SUN_PLUS_RECT = new Rectangle(516, 287, STEP_W, BUTTON_H);
    private static final int VALUE_CENTER =
            (TOTAL_MINUS_RECT.x + TOTAL_MINUS_RECT.width + TOTAL_PLUS_RECT.x) / 2;
    private static final Rectangle[] SPEED_RECTS = buildSpeedRects();
    private static final Rectangle[] ZOMBIE_RECTS = new Rectangle[ZombieType.values().length];
    static {
        for (int i = 0; i < ZOMBIE_RECTS.length; i++) {
            ZOMBIE_RECTS[i] = new Rectangle(147 + i * 118, 432, 112, 30);
        }
    }
    private static final int BACK_W = fitWidth("返回主菜单", BOTTOM_FONT, 58, 108);
    private static final int START_W = fitWidth("开始生存", START_FONT, 58, 108);
    private static final int BOTTOM_GAP = 28;
    private static final int BOTTOM_Y = 548, BOTTOM_H = 46;
    private static final int BOTTOM_LEFT = (W - BACK_W - BOTTOM_GAP - START_W) / 2;
    private static final Rectangle BACK_RECT = new Rectangle(BOTTOM_LEFT, BOTTOM_Y, BACK_W, BOTTOM_H);
    private static final Rectangle START_RECT = new Rectangle(BOTTOM_LEFT + BACK_W + BOTTOM_GAP,
            BOTTOM_Y, START_W, BOTTOM_H);

    private static Rectangle[] buildSpeedRects() {
        Rectangle[] result = new Rectangle[ChallengeConfig.SPEED_LABELS.length];
        int x = 366;
        for (int i = 0; i < result.length; i++) {
            int w = fitWidth("● " + ChallengeConfig.SPEED_LABELS[i], SPEED_FONT, 30, 78);
            result[i] = new Rectangle(x, 339, w, BUTTON_H);
            x += w + 8;
        }
        return result;
    }

    private static final BufferedImage DAY_BG = Assets.load("graphics/Map/map0.jpg");
    private static final BufferedImage NIGHT_BG = Assets.load("graphics/Map/Background_1.jpg");
    private static final BufferedImage CHECK_ON =
            Assets.load("graphics/Screen/UiOptionsCheckboxOn.png");
    private static final BufferedImage CHECK_OFF =
            Assets.load("graphics/Screen/UiOptionsCheckboxOff.png");

    private ChallengeConfig config;
    private final Consumer<ChallengeConfig> onStart;
    private final Runnable onBack;
    private int hover = NONE, pressed = NONE;

    public ChallengeSetupPanel(ChallengeConfig initial, Consumer<ChallengeConfig> onStart,
                               Runnable onBack) {
        this.config = initial == null ? ChallengeConfig.initial() : initial;
        this.onStart = onStart;
        this.onBack = onBack;
        setPreferredSize(new Dimension(W, H));
        setOpaque(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                updateHover(e);
            }
            @Override public void mouseExited(MouseEvent e) {
                hover = pressed = NONE;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }
            @Override public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                int hit = hitAt(designX(e), designY(e));
                if (hit != NONE) {
                    pressed = hit;
                    repaint();
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                int hit = hitAt(designX(e), designY(e));
                int was = pressed;
                pressed = NONE;
                if (was != NONE && was == hit) apply(was, e.isShiftDown());
                updateHover(e);
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(this::wheel);
    }

    private double designX(MouseEvent e) { return e.getX() * W / (double) Math.max(1, getWidth()); }
    private double designY(MouseEvent e) { return e.getY() * H / (double) Math.max(1, getHeight()); }

    private void updateHover(MouseEvent e) {
        int next = hitAt(designX(e), designY(e));
        if (next != hover) {
            hover = next;
            setCursor(hover == NONE ? Cursor.getDefaultCursor()
                    : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            repaint();
        }
    }

    private int hitAt(double x, double y) {
        if (DAY_RECT.contains(x, y)) return DAY;
        if (NIGHT_RECT.contains(x, y)) return NIGHT;
        if (TOTAL_MINUS_RECT.contains(x, y)) return TOTAL_MINUS;
        if (TOTAL_PLUS_RECT.contains(x, y)) return TOTAL_PLUS;
        if (WAVE_MINUS_RECT.contains(x, y)) return WAVE_MINUS;
        if (WAVE_PLUS_RECT.contains(x, y)) return WAVE_PLUS;
        if (SUN_MINUS_RECT.contains(x, y)) return SUN_MINUS;
        if (SUN_PLUS_RECT.contains(x, y)) return SUN_PLUS;
        for (int i = 0; i < SPEED_RECTS.length; i++) {
            if (SPEED_RECTS[i].contains(x, y)) return SPEED_BASE + i;
        }
        for (int i = 0; i < ZOMBIE_RECTS.length; i++) {
            if (ZOMBIE_RECTS[i].contains(x, y)) return ZOMBIE_BASE + i;
        }
        if (START_RECT.contains(x, y)) return START;
        if (BACK_RECT.contains(x, y)) return BACK;
        return NONE;
    }

    private void apply(int action, boolean boost) {
        if (action == START) {
            SoundManager.play(SoundEffect.CLICK);
            onStart.accept(config);
            return;
        }
        if (action == BACK) {
            SoundManager.play(SoundEffect.CLICK);
            onBack.run();
            return;
        }

        ChallengeConfig before = config;
        boolean boosted = boost && (action >= TOTAL_MINUS && action <= SUN_PLUS);
        int step = boosted ? 10 : 1;
        if (action == DAY) config = config.withNight(false);
        else if (action == NIGHT) config = config.withNight(true);
        else if (action == TOTAL_MINUS) config = config.withTotal(config.totalZombies - step);
        else if (action == TOTAL_PLUS) config = config.withTotal(config.totalZombies + step);
        else if (action == WAVE_MINUS) config = config.withWaves(config.waves - step);
        else if (action == WAVE_PLUS) config = config.withWaves(config.waves + step);
        else if (action == SUN_MINUS) config = config.withInitialSun(config.initialSun - 50 * step);
        else if (action == SUN_PLUS) config = config.withInitialSun(config.initialSun + 50 * step);
        else if (action >= SPEED_BASE && action < SPEED_BASE + SPEED_RECTS.length) {
            config = config.withSpeed(action - SPEED_BASE);
        } else if (action >= ZOMBIE_BASE && action < ZOMBIE_BASE + ZOMBIE_RECTS.length) {
            config = config.toggleZombie(action - ZOMBIE_BASE);
        }
        if (config != before) SoundManager.play(SoundEffect.CLICK);
        repaint();
    }

    private void wheel(MouseWheelEvent e) {
        int rotation = e.getWheelRotation();
        if (rotation == 0) return;
        double x = e.getX() * W / (double) Math.max(1, getWidth());
        double y = e.getY() * H / (double) Math.max(1, getHeight());
        int dir = -Integer.signum(rotation);
        if (y >= 176 && y < 230 && x >= 366 && x < 562) {
            config = config.withTotal(config.totalZombies + dir);
        } else if (y >= 228 && y < 282 && x >= 366 && x < 562) {
            config = config.withWaves(config.waves + dir);
        } else if (y >= 280 && y < 334 && x >= 366 && x < 562) {
            config = config.withInitialSun(config.initialSun + dir * ChallengeConfig.SUN_STEP);
        } else {
            return;
        }
        SoundManager.play(SoundEffect.CLICK);
        repaint();
        e.consume();
    }

    private static int baseline(Graphics2D g, Font font, int centerY) {
        FontMetrics fm = g.getFontMetrics(font);
        return centerY - fm.getHeight() / 2 + fm.getAscent();
    }

    private static void centered(Graphics2D g, String text, float centerX, int baseline,
                                 Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, centerX - g.getFontMetrics(font).stringWidth(text) / 2f, baseline);
    }

    private static void leftAligned(Graphics2D g, String text, int x, int baseline,
                                    Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, x, baseline);
    }

    private void seedButton(Graphics2D g, Rectangle r, String text, Font font, boolean selected,
                            int action) {
        boolean hot = hover == action;
        boolean down = pressed == action;
        Graphics2D b = (Graphics2D) g.create();
        try {
            b.translate(r.x, r.y);
            UiTheme.paintButton(b, r.width, r.height, UiTheme.Kind.SEED, hot, down, selected, true);
            UiTheme.drawButtonText(b, selected ? "● " + text : text, font, UiTheme.Kind.SEED,
                    r.width, r.height, true);
        } finally {
            b.dispose();
        }
    }

    private void stepButton(Graphics2D g, Rectangle r, String text, int action) {
        Graphics2D b = (Graphics2D) g.create();
        try {
            b.translate(r.x, r.y);
            UiTheme.paintButton(b, r.width, r.height, UiTheme.Kind.SEED, hover == action,
                    pressed == action, false, true);
            UiTheme.drawButtonText(b, text, STEP_FONT, UiTheme.Kind.SEED,
                    r.width, r.height, true);
        } finally {
            b.dispose();
        }
    }

    @Override
    protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D) original.create();
        try {
            if (getWidth() <= 0 || getHeight() <= 0) return;
            g.scale(getWidth() / (double) W, getHeight() / (double) H);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            Assets.drawCover(g, config.night ? NIGHT_BG : DAY_BG, 0, 0, W, H);
            g.setColor(new Color(0, 0, 0, 142));
            g.fillRect(0, 0, W, H);
            UiTheme.paintParchment(g, 52, 20, 1016, 610, 20);

            final Color ink = new Color(63, 37, 18);
            final Color hint = new Color(105, 69, 37);
            drawTitle(g);
            drawRows(g, ink, hint);
            drawZombieRow(g, ink, hint);
            drawSummary(g, ink, hint);
            seedButton(g, BACK_RECT, "返回主菜单", BOTTOM_FONT, false, BACK);
            seedButton(g, START_RECT, "开始生存", START_FONT, false, START);
        } finally {
            g.dispose();
        }
    }

    private void drawTitle(Graphics2D g) {
        Font titleFont = new Font(UiTheme.FANCY_FONT, Font.BOLD, 36);
        UiTheme.drawOutlinedString(g, "生存模式", 560, 75, titleFont,
                new Color(83, 43, 19), new Color(255, 227, 155, 170), 2.0f);
        centered(g, "自定义昼夜、僵尸池、波数与难度", 560, 100,
                UiTheme.font(Font.BOLD, 14), new Color(104, 66, 36));
    }

    private void drawRows(Graphics2D g, Color ink, Color hint) {
        Font labelFont = UiTheme.font(Font.BOLD, 20);
        int labelBase = baseline(g, labelFont, ROW_DAY);
        g.setFont(labelFont); g.setColor(ink);
        g.drawString("昼夜", LABEL_X, labelBase);
        seedButton(g, DAY_RECT, "白天", CHOICE_FONT, !config.night, DAY);
        seedButton(g, NIGHT_RECT, "夜晚", CHOICE_FONT, config.night, NIGHT);
        leftAligned(g, config.night ? "夜晚：没有天降阳光" : "白天：天上会掉阳光", HINT_X,
                baseline(g, UiTheme.font(Font.PLAIN, 15), ROW_DAY), UiTheme.font(Font.PLAIN, 15), hint);

        drawStepper(g, "僵尸总数", ROW_TOTAL, String.valueOf(config.totalZombies),
                TOTAL_MINUS_RECT, TOTAL_PLUS_RECT, TOTAL_MINUS, TOTAL_PLUS, "范围 1–99 只");
        drawStepper(g, "波数", ROW_WAVE, String.valueOf(config.waves),
                WAVE_MINUS_RECT, WAVE_PLUS_RECT, WAVE_MINUS, WAVE_PLUS, config.waveSummary());
        drawStepper(g, "起始阳光", ROW_SUN, String.valueOf(config.initialSun),
                SUN_MINUS_RECT, SUN_PLUS_RECT, SUN_MINUS, SUN_PLUS, "0–2000，按钮每次 ±50");

        g.setFont(labelFont); g.setColor(ink);
        g.drawString("出怪速度", LABEL_X, baseline(g, labelFont, ROW_SPEED));
        for (int i = 0; i < SPEED_RECTS.length; i++) {
            seedButton(g, SPEED_RECTS[i], ChallengeConfig.SPEED_LABELS[i],
                    SPEED_FONT, config.speedIndex == i, SPEED_BASE + i);
        }
    }

    private void drawStepper(Graphics2D g, String label, int centerY, String value,
                             Rectangle minus, Rectangle plus, int minusAction, int plusAction,
                             String explanation) {
        Font labelFont = UiTheme.font(Font.BOLD, 20);
        g.setFont(labelFont); g.setColor(new Color(63, 37, 18));
        g.drawString(label, LABEL_X, baseline(g, labelFont, centerY));
        stepButton(g, minus, "−", minusAction);
        stepButton(g, plus, "+", plusAction);
        Font valueFont = UiTheme.font(Font.BOLD, 25);
        centered(g, value, VALUE_CENTER, baseline(g, valueFont, centerY), valueFont,
                new Color(72, 35, 14));
        leftAligned(g, explanation, HINT_X, baseline(g, UiTheme.font(Font.PLAIN, 14), centerY),
                UiTheme.font(Font.PLAIN, 14), new Color(105, 69, 37));
    }

    private void drawZombieRow(Graphics2D g, Color ink, Color hint) {
        Font labelFont = UiTheme.font(Font.BOLD, 20);
        g.setFont(labelFont); g.setColor(ink);
        g.drawString("僵尸种类", LABEL_X, 422);
        leftAligned(g, "至少选一种 · 按列表顺序轮换", HINT_X, 420,
                UiTheme.font(Font.PLAIN, 14), hint);

        for (int i = 0; i < ZOMBIE_RECTS.length; i++) {
            Rectangle r = ZOMBIE_RECTS[i];
            boolean selected = config.selected(i);
            g.drawImage(selected ? CHECK_ON : CHECK_OFF, r.x, r.y + 3, 24, 22, null);
            g.setFont(UiTheme.font(Font.BOLD, 14));
            g.setColor(selected ? ink : new Color(106, 84, 60));
            g.drawString(ZombieType.values()[i].displayName, r.x + 29, r.y + 21);
        }
        centered(g, "点选切换　·　滚轮可微调数字　·　按住 Shift 点 ± 每次调 10 步",
                560, 486, UiTheme.font(Font.PLAIN, 14), hint);
    }

    private void drawSummary(Graphics2D g, Color ink, Color hint) {
        Font f = UiTheme.font(Font.BOLD, 17);
        centered(g, "预计胜利基础金币： " + config.baseReward()
                        + "　（剩余阳光每 5 点再 +1 金币）",
                560, 516, f, new Color(104, 52, 18));
        centered(g, "生存模式胜利会奖励金币，但不会推进冒险模式解锁进度；已购商店植物和道具照常可用。",
                560, 540, UiTheme.font(Font.PLAIN, 13), hint);
    }
}
