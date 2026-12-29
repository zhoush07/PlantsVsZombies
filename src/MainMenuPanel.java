import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.GlyphVector;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** 原版墓碑主菜单：所有元素与 MainMenu.png 共用 cover 变换，直接贴在墓碑上。 */
public class MainMenuPanel extends JPanel {
    private static final int DESIGN_W = 900, DESIGN_H = 600;
    // 墓碑不是正矩形：上段中心≈642，中段≈630，下段≈623。三组控件分别按各自区域对齐。
    private static final Rectangle ADVENTURE_RECT = new Rectangle(455, 48, 372, 162);
    /** 与冒险同风格的墓碑石刻入口，位于冒险模式正下方。 */
    private static final Rectangle CHALLENGE_RECT = new Rectangle(461, 267, 331, 153);
    // 图鉴书放在墓碑左下角的石阶空白处，不再挂在右上角。
    private static final Rectangle ALMANAC_RECT = new Rectangle(434, 423, 76, 77);
    /** 原版水平石条整块旋转：中心按要求放在 (630,245)，角度取官方冒险碑底边斜率 atan(0.154508)=8.783°。 */
    private static final Rectangle LEVEL_RECT = new Rectangle(502, 216, 256, 58);
    private static final Rectangle PREV_RECT = new Rectangle(LEVEL_RECT.x + 2, LEVEL_RECT.y + 5, 46, 50);
    private static final Rectangle NEXT_RECT = new Rectangle(LEVEL_RECT.x + LEVEL_RECT.width - 50,
            LEVEL_RECT.y + 5, 46, 50);
    private static final int LEVEL_CENTER_X = LEVEL_RECT.x + LEVEL_RECT.width / 2;
    private static final double LEVEL_CENTER_Y = LEVEL_RECT.y + LEVEL_RECT.height / 2.0;
    /** Adventure_0.png 底边轮廓拟合到显示尺寸：斜率 0.154508 ≈ 8.783°，与冒险模式石碑底边基本平行。 */
    private static final double LEVEL_ANGLE = Math.atan(0.154508);
    // 主菜单底图自带的三只花瓶本体（排除花朵）；只有左右两只是按钮。
    private static final Ellipse2D LEFT_VASE_HIT = new Ellipse2D.Double(634, 456, 104, 88);
    private static final Ellipse2D RIGHT_VASE_HIT = new Ellipse2D.Double(796, 476, 84, 82);
    private static final double LEFT_VASE_TEXT_X = 681.5, LEFT_VASE_TEXT_Y = 500.5;
    private static final double RIGHT_VASE_TEXT_X = 835.5, RIGHT_VASE_TEXT_Y = 524.5;
    // 原左下角声音木牌已删；现在这块留给“戴夫的商店”入口（解锁后才绘制和响应）。
    private static final Rectangle SHOP_RECT = new Rectangle(42, 484, 238, 68);
    private static final int CLEAR_SAVE_W = 293, CLEAR_SAVE_H = 150;
    private static final long CLEAR_SAVE_CONFIRM_MS = 3000L;
    private static final int NONE = -1, ADVENTURE = 0, ALMANAC = 1, PREV = 2, NEXT = 3, SOUND = 4, EXIT = 5, SHOP = 6,
            CHALLENGE = 7, CLEAR_SAVE = 8;

    private final Runnable startGame;
    private final Runnable showEncyclopedia;
    private final Consumer<Level> onLevelChange;
    private final RunState runState;
    private final Runnable showShop;
    private final Runnable showChallenge;
    private final Runnable clearSave;
    private final BufferedImage background = Assets.load("graphics/Screen/MainMenu.png");
    private final BufferedImage adventure = Assets.load("graphics/Screen/Adventure_0.png");
    private final BufferedImage adventureHover = Assets.load("graphics/Screen/Adventure_1.png");
    private final BufferedImage challengeStone = Assets.load("graphics/Screen/Survival_0.png");
    private final BufferedImage challengeStoneHover = Assets.load("graphics/Screen/Survival_1.png");
    private final BufferedImage almanac = Assets.load("graphics/Plants/_PAlbTN/SelectorScreen_Almanac.png");
    private final BufferedImage levelPlate = Assets.load("graphics/Screen/UiStoneLevelPlate.png");
    private final BufferedImage menuArrow = Assets.load("graphics/Screen/UiMenuArrow.png");
    private final BufferedImage shopEntryUp = Assets.load("graphics/Screen/ShopEntryUp.png");
    private final BufferedImage shopEntryDown = Assets.load("graphics/Screen/ShopEntryDown.png");
    private final BufferedImage clearSaveNormal = Assets.load("graphics/Screen/ClearSave_0.png");
    private final BufferedImage clearSaveHover = Assets.load("graphics/Screen/ClearSave_1.png");

    private Level level;
    private int hover = NONE;
    private int pressed = NONE;
    private boolean clearArmed;
    private long clearArmedAt;
    private Timer clearArmTimer;

    public MainMenuPanel(Runnable startGame, Runnable showEncyclopedia,
                         Level initialLevel, Consumer<Level> onLevelChange) {
        this(startGame, showEncyclopedia, initialLevel, onLevelChange, new RunState(), null);
    }

    public MainMenuPanel(Runnable startGame, Runnable showEncyclopedia,
                         Level initialLevel, Consumer<Level> onLevelChange,
                         RunState runState, Runnable showShop) {
        this(startGame, showEncyclopedia, initialLevel, onLevelChange, runState, showShop, null);
    }

    public MainMenuPanel(Runnable startGame, Runnable showEncyclopedia,
                         Level initialLevel, Consumer<Level> onLevelChange,
                         RunState runState, Runnable showShop, Runnable showChallenge) {
        this(startGame, showEncyclopedia, initialLevel, onLevelChange, runState, showShop,
                showChallenge, null);
    }

    public MainMenuPanel(Runnable startGame, Runnable showEncyclopedia,
                         Level initialLevel, Consumer<Level> onLevelChange,
                         RunState runState, Runnable showShop, Runnable showChallenge,
                         Runnable clearSave) {
        this.startGame = startGame;
        this.showEncyclopedia = showEncyclopedia;
        this.level = initialLevel;
        this.onLevelChange = onLevelChange;
        this.runState = runState == null ? new RunState() : runState;
        this.showShop = showShop;
        this.showChallenge = showChallenge;
        this.clearSave = clearSave;
        setOpaque(false);
        setPreferredSize(new Dimension(DESIGN_W, DESIGN_H));

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                updateHover(e);
            }
            @Override public void mouseExited(MouseEvent e) {
                hover = NONE;
                pressed = NONE;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    int hit = actionAt(e.getX(), e.getY());
                    if (hit != NONE) {
                        pressed = hit;
                        repaint();
                    }
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                int hit = actionAt(e.getX(), e.getY());
                if (pressed != NONE && pressed == hit) {
                    int action = pressed;
                    pressed = NONE;
                    doAction(action);
                } else {
                    pressed = NONE;
                }
                updateHover(e);
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private void updateHover(MouseEvent e) {
        int next = actionAt(e.getX(), e.getY());
        if (next != hover) {
            hover = next;
            setCursor(hover == NONE ? Cursor.getDefaultCursor()
                    : new Cursor(Cursor.HAND_CURSOR));
            repaint();
        }
    }

    private double viewScale() {
        if (getWidth() <= 0 || getHeight() <= 0) return 0;
        // 背景铺满页面：用同一张图 cover 缩放，元素坐标也一起放大，才能始终贴住墓碑。
        return Math.max(getWidth() / (double) DESIGN_W, getHeight() / (double) DESIGN_H);
    }

    private double offX() { return (getWidth() - DESIGN_W * viewScale()) / 2.0; }
    private double offY() { return (getHeight() - DESIGN_H * viewScale()) / 2.0; }

    private int actionAt(int sx, int sy) {
        double s = viewScale();
        if (s <= 0) return NONE;
        Rectangle clearBounds = clearSaveScreenBounds();
        if (!clearBounds.isEmpty() && clearBounds.contains(sx, sy)) {
            return actionEnabled(CLEAR_SAVE) ? CLEAR_SAVE : NONE;
        }
        double x = (sx - offX()) / s;
        double y = (sy - offY()) / s;
        if (x < 0 || y < 0 || x > DESIGN_W || y > DESIGN_H) return NONE;
        if (ADVENTURE_RECT.contains(x, y)) return ADVENTURE;
        if (ALMANAC_RECT.contains(x, y)) return ALMANAC;
        double dx = x - LEVEL_CENTER_X, dy = y - LEVEL_CENTER_Y;
        double cos = Math.cos(LEVEL_ANGLE), sin = Math.sin(LEVEL_ANGLE);
        double lx = LEVEL_CENTER_X + dx * cos + dy * sin;
        double ly = LEVEL_CENTER_Y - dx * sin + dy * cos;
        if (PREV_RECT.contains(lx, ly)) return actionEnabled(PREV) ? PREV : NONE;
        if (NEXT_RECT.contains(lx, ly)) return actionEnabled(NEXT) ? NEXT : NONE;
        if (SHOP_RECT.contains(x, y)) return actionEnabled(SHOP) ? SHOP : NONE;
        if (CHALLENGE_RECT.contains(x, y)) return actionEnabled(CHALLENGE) ? CHALLENGE : NONE;
        if (LEFT_VASE_HIT.contains(x, y)) return SOUND;
        if (RIGHT_VASE_HIT.contains(x, y)) return EXIT;
        return NONE;
    }

    private void doAction(int action) {
        if (action != CLEAR_SAVE && clearArmed) cancelClearArm();
        if (action == PREV) {
            if (level.ordinal() > 0) {
                level = Level.values()[level.ordinal() - 1];
                onLevelChange.accept(level);
                SoundManager.play(SoundEffect.CLICK);
                repaint();
            }
            return;
        }
        if (action == NEXT) {
            if (level.ordinal() < Level.values().length - 1) {
                level = Level.values()[level.ordinal() + 1];
                onLevelChange.accept(level);
                SoundManager.play(SoundEffect.CLICK);
                repaint();
            }
            return;
        }
        if (action == SOUND) {
            boolean nextMuted = !SoundManager.isMuted();
            SoundManager.setMuted(nextMuted);
            if (!nextMuted) SoundManager.play(SoundEffect.CLICK);
            repaint();
            return;
        }
        if (action == EXIT) {
            SoundManager.play(SoundEffect.CLICK);
            exitApplication();
            return;
        }
        if (action == ADVENTURE) {
            SoundManager.play(SoundEffect.CLICK);
            startGame.run();
            return;
        }
        if (action == ALMANAC) {
            SoundManager.play(SoundEffect.CLICK);
            showEncyclopedia.run();
            return;
        }
        if (action == SHOP) {
            if (actionEnabled(SHOP)) {
                SoundManager.play(SoundEffect.CLICK);
                showShop.run();
            }
            return;
        }
        if (action == CHALLENGE) {
            if (actionEnabled(CHALLENGE)) {
                SoundManager.play(SoundEffect.CLICK);
                showChallenge.run();
            }
            return;
        }
        if (action == CLEAR_SAVE) {
            if (!actionEnabled(CLEAR_SAVE)) return;
            long now = System.currentTimeMillis();
            if (clearArmed && now - clearArmedAt <= CLEAR_SAVE_CONFIRM_MS) {
                clearArmed = false;
                if (clearArmTimer != null) {
                    clearArmTimer.stop();
                    clearArmTimer = null;
                }
                SoundManager.play(SoundEffect.CLICK);
                clearSave.run();
            } else {
                clearArmed = true;
                clearArmedAt = now;
                if (clearArmTimer != null) clearArmTimer.stop();
                clearArmTimer = new Timer((int) CLEAR_SAVE_CONFIRM_MS, e -> {
                    clearArmed = false;
                    clearArmTimer = null;
                    repaint();
                });
                clearArmTimer.setRepeats(false);
                clearArmTimer.start();
                SoundManager.play(SoundEffect.CLICK);
                repaint();
            }
        }
    }

    private void cancelClearArm() {
        clearArmed = false;
        if (clearArmTimer != null) {
            clearArmTimer.stop();
            clearArmTimer = null;
        }
    }

    /** B1 绳子从原图 y=0 开始；贴屏幕顶部定位，不随 cover 的上下裁切离开页面边缘。 */
    private Rectangle clearSaveScreenBounds() {
        double s = viewScale();
        if (s <= 0) return new Rectangle();
        return new Rectangle(0, 0, (int) Math.round(CLEAR_SAVE_W * s),
                (int) Math.round(CLEAR_SAVE_H * s));
    }

    @Override
    protected void paintComponent(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            double s = viewScale();
            if (s <= 0) return;
            Graphics2D m = (Graphics2D) g.create();
            try {
                m.translate(offX(), offY());
                m.scale(s, s);
                m.drawImage(background, 0, 0, DESIGN_W, DESIGN_H, null);
                drawAlmanac(m);
                drawAdventure(m);
                drawLevelSelector(m);
                drawVaseLabels(m);
                drawShop(m);
                drawChallenge(m);
            } finally {
                m.dispose();
            }
            drawClearSave(g);
        } finally {
            g.dispose();
        }
    }

    private void drawAdventure(Graphics2D g) {
        Rectangle r = ADVENTURE_RECT;
        boolean hovered = hover == ADVENTURE && actionEnabled(ADVENTURE);
        BufferedImage image = hovered ? adventureHover : adventure;
        int dx = pressed == ADVENTURE ? 2 : 0;
        int grow = hovered ? 4 : 0;
        g.drawImage(image, r.x - grow / 2 + dx, r.y - grow / 2 + dx,
                r.width + grow, r.height + grow, null);
    }

    private void drawAlmanac(Graphics2D g) {
        Rectangle r = ALMANAC_RECT;
        double zoom = hover == ALMANAC ? 1.08 : 1.0;
        int w = (int) Math.round(r.width * zoom);
        int h = (int) Math.round(r.height * zoom);
        int x = r.x + (r.width - w) / 2;
        int y = r.y + (r.height - h) / 2;
        g.drawImage(almanac, x, y, w, h, null);
        if (hover == ALMANAC) {
            g.setColor(new Color(255, 232, 137, 45));
            g.fillOval(r.x + 3, r.y + 6, r.width - 6, r.height - 12);
        }
    }

    private boolean actionEnabled(int action) {
        if (action == PREV) return level.ordinal() > 0;
        if (action == NEXT) return level.ordinal() < Level.values().length - 1;
        if (action == SHOP) return showShop != null && ShopService.isShopUnlocked();
        if (action == CHALLENGE) return showChallenge != null && ShopService.isShopUnlocked();
        if (action == CLEAR_SAVE) return clearSave != null;
        return true;
    }

    private void drawClearSave(Graphics2D original) {
        if (clearSave == null) return;
        double s = viewScale();
        if (s <= 0) return;
        boolean hot = hover == CLEAR_SAVE && actionEnabled(CLEAR_SAVE);
        BufferedImage image = hot ? clearSaveHover : clearSaveNormal;
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.scale(s, s);
            g.drawImage(image, 0, 0, CLEAR_SAVE_W, CLEAR_SAVE_H, null);
            String text = clearArmed ? "再点一次确认" : "清空存档";
            signText(g, text, CLEAR_SAVE_W / 2.0, 105, clearArmed ? 19 : 22,
                    hot ? UiTheme.GOLD : new Color(246, 222, 157), UiTheme.WOOD_DARK, 1.6f);
        } finally {
            g.dispose();
        }
    }

    @Override public void removeNotify() {
        cancelClearArm();
        super.removeNotify();
    }

    private void drawLevelSelector(Graphics2D g) {
        Graphics2D levelG = (Graphics2D) g.create();
        try {
            levelG.rotate(LEVEL_ANGLE, LEVEL_CENTER_X, LEVEL_CENTER_Y);
            drawLevelSelectorInner(levelG);
        } finally {
            levelG.dispose();
        }
    }

    private void drawLevelSelectorInner(Graphics2D g) {
        // 原版 Options 菜单的空白灰石长按钮，石面直接承载关卡文字和左右箭头。
        g.drawImage(levelPlate, LEVEL_RECT.x, LEVEL_RECT.y, LEVEL_RECT.width, LEVEL_RECT.height, null);

        signText(g, "关卡选择", LEVEL_CENTER_X, LEVEL_RECT.y + 14, 13,
                new Color(239, 235, 216), new Color(43, 41, 58), 1.3f);
        UiTheme.drawOutlinedString(g, level.code + " " + level.title, LEVEL_CENTER_X,
                LEVEL_RECT.y + 43, UiTheme.font(Font.BOLD, 19), new Color(29, 25, 38),
                new Color(220, 219, 235, 155), 1.1f);
        drawLevelArrow(g, true, LEVEL_RECT.x + 26, LEVEL_RECT.y + 32,
                actionEnabled(PREV), hover == PREV, pressed == PREV);
        drawLevelArrow(g, false, LEVEL_RECT.x + LEVEL_RECT.width - 26, LEVEL_RECT.y + 32,
                actionEnabled(NEXT), hover == NEXT, pressed == NEXT);
    }

    private void drawLevelArrow(Graphics2D g, boolean left, int centerX, int centerY,
                                boolean enabled, boolean hovered, boolean down) {
        Graphics2D a = (Graphics2D) g.create();
        try {
            a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int aw = hovered && enabled ? 32 : 29;
            int ah = hovered && enabled ? 33 : 30;
            a.translate(centerX, centerY + (down ? 1 : 0));
            a.rotate(left ? -Math.PI / 2 : Math.PI / 2);
            if (!enabled) {
                a.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.32f));
            }
            a.drawImage(menuArrow, -aw / 2, -ah / 2, aw, ah, null);
        } finally {
            a.dispose();
        }
    }

    /** 在底图自带的两只花瓶上贴黑字：左=声音开关，右=退出；中间的花瓶保持原样，不贴帮助。 */
    // 只处理首页短标签，固定角度让每次重绘的字形保持一致。
    private static void signText(Graphics2D original, String text, double x, double y,
                                 int size, Color ink, Color edge, float stroke) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            Font font = new Font("黑体", Font.BOLD, size);
            if (font.getFamily().equals(Font.DIALOG) || font.canDisplayUpTo(text) >= 0)
                font = UiTheme.font(Font.BOLD, size);
            double[] angles = {-5, 3, -2, 5, -3, 2};
            double step = size * 1.10;
            g.translate(x - (text.length() - 1) * step / 2, y);
            g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < text.length(); i++) {
                GlyphVector glyph = font.createGlyphVector(g.getFontRenderContext(), text.substring(i, i+1));
                Rectangle2D b = glyph.getVisualBounds();
                Shape s = glyph.getOutline((float)-b.getCenterX(), (float)-b.getCenterY());
                java.awt.geom.AffineTransform t = g.getTransform();
                g.translate(i * step, (i % 2 == 0 ? 0.025 : -0.025) * size);
                g.rotate(Math.toRadians(angles[i % angles.length]));
                g.setColor(edge);
                g.draw(s);
                g.setColor(ink);
                g.fill(s);
                g.setTransform(t);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawVaseLabels(Graphics2D original) {
        String soundLabel = SoundManager.isMuted() ? "静音" : "声音";
        drawVaseText(original, soundLabel, LEFT_VASE_TEXT_X, LEFT_VASE_TEXT_Y,
                hover == SOUND, pressed == SOUND);
        drawVaseText(original, "退出", RIGHT_VASE_TEXT_X, RIGHT_VASE_TEXT_Y,
                hover == EXIT, pressed == EXIT);
    }

    private void drawVaseText(Graphics2D original, String text, double centerX, double centerY,
                              boolean hovered, boolean down) {
        signText(original, text, centerX, centerY + (down ? 1 : 0), hovered && !down ? 24 : 23,
                down ? UiTheme.GOLD : hovered ? UiTheme.CREAM : new Color(54, 39, 22),
                hovered || down ? UiTheme.WOOD_DARK : new Color(255, 240, 196, 120), 1.4f);
    }

    private void exitApplication() {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) window.dispose();
        System.exit(0);
    }

    /** 解锁后才出现；C29/C30 向日葵购物车图标居中放回原 SHOP_RECT，不放文字标题。 */
    private void drawShop(Graphics2D original) {
        if (!actionEnabled(SHOP)) return;
        Rectangle r = SHOP_RECT;
        boolean down = pressed == SHOP;
        BufferedImage image = down ? shopEntryDown : shopEntryUp;
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int h = r.height;
            int w = (int) Math.round(h * image.getWidth() / (double) image.getHeight());
            g.drawImage(image, r.x + (r.width - w) / 2, r.y + (r.height - h) / 2,
                    w, h, null);
        } finally {
            g.dispose();
        }
    }

    /** 与商店同期解锁的生存模式入口：贴在墓碑上的石刻牌，与冒险模式同一套悬停/按下反馈。 */
    private void drawChallenge(Graphics2D original) {
        if (!actionEnabled(CHALLENGE)) return;
        Rectangle r = CHALLENGE_RECT;
        boolean hot = hover == CHALLENGE && actionEnabled(CHALLENGE);
        BufferedImage image = hot ? challengeStoneHover : challengeStone;
        int dx = pressed == CHALLENGE ? 2 : 0;
        int grow = hot ? 4 : 0;
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(image, r.x - grow / 2 + dx, r.y - grow / 2 + dx,
                    r.width + grow, r.height + grow, null);
        } finally {
            g.dispose();
        }
    }

}
