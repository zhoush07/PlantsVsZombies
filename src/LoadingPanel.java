import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * 原版 PvZ 启动加载页：titlescreen 背景 + PvZ logo + 原版土条/青草进度条。
 * 由 Main 的窗口在创建 GameController 之前显示；完成后回调切到主菜单。
 */
public class LoadingPanel extends JPanel {
    private static final int W = 1120, H = 650;
    private static final long DEFAULT_DURATION_MS = 2600;
    private static final long LOGO_DROP_MS = 620;
    private static final long HOLD_AFTER_FULL_MS = 220;

    // 原版 TitleScreen 的坐标按 800×600 -> 1120×650 缩放。
    private static final int LOGO_X = 70, LOGO_W = 980, LOGO_H = 162;
    private static final int LOGO_FINAL_Y = 12, LOGO_START_Y = -220;
    private static final int BAR_X = 335;
    private static final int GRASS_Y = 555, GRASS_W = 440, GRASS_H = 36;
    private static final int DIRT_Y = 574, DIRT_W = 449, DIRT_H = 57;

    private static final BufferedImage BACKGROUND = Assets.load("graphics/Screen/LoadingTitle.jpg");
    private static final BufferedImage LOGO = Assets.load("graphics/Screen/LoadingLogo.png");
    private static final BufferedImage BAR_DIRT = Assets.load("graphics/Screen/LoadingBarDirt.png");
    private static final BufferedImage BAR_GRASS = Assets.load("graphics/Screen/LoadingBarGrass.png");

    private final Runnable onFinished;
    private final long durationMs;
    private Timer timer;
    private long startNanos;
    private long fullHoldEndNanos;
    private boolean holdStarted;
    private boolean finished;
    private float progress;
    private float logoY = LOGO_START_Y;

    public LoadingPanel(Runnable onFinished) {
        this(onFinished, DEFAULT_DURATION_MS);
    }

    /** 供测试使用较短时长；正式启动用默认 2.6 秒。 */
    LoadingPanel(Runnable onFinished, long durationMs) {
        this.onFinished = onFinished;
        this.durationMs = Math.max(1, durationMs);
        setPreferredSize(new Dimension(W, H));
        setBackground(new Color(20, 27, 24));
        setOpaque(true);
    }

    public void start() {
        if (timer != null || finished) return;
        startNanos = System.nanoTime();
        fullHoldEndNanos = 0;
        holdStarted = false;
        progress = 0f;
        logoY = LOGO_START_Y;
        timer = new Timer(15, e -> tick());
        timer.setCoalesce(true);
        timer.start();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        // 加载期间按 F11 会让窗口 dispose 再显示；恢复显示后继续跑动画。
        if (!finished) start();
    }

    private void tick() {
        long now = System.nanoTime();
        float elapsedMs = (now - startNanos) / 1_000_000f;

        float t = Math.min(1f, elapsedMs / durationMs);
        // 加肥的 ease-in-out，模仿原版加载条从慢到快再收住。
        progress = t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2) / 2f;

        float drop = Math.min(1f, elapsedMs / LOGO_DROP_MS);
        float ease = 1f - (float) Math.pow(1f - drop, 3);
        logoY = LOGO_START_Y + (LOGO_FINAL_Y - LOGO_START_Y) * ease;

        if (t >= 1f) {
            if (!holdStarted) {
                holdStarted = true;
                fullHoldEndNanos = now + HOLD_AFTER_FULL_MS * 1_000_000L;
            } else if (now >= fullHoldEndNanos) {
                Timer current = timer;
                timer = null;
                if (current != null) current.stop();
                if (!finished) {
                    finished = true;
                    onFinished.run();
                    return;
                }
            }
        }
        repaint();
    }

    @Override
    public void removeNotify() {
        // 窗口如果早于加载完成被关闭，定时器也随之中断。
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        if (getWidth() <= 0 || getHeight() <= 0) return;
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.scale(getWidth() / (double) W, getHeight() / (double) H);

            g.drawImage(BACKGROUND, 0, 0, W, H, null);
            g.drawImage(LOGO, LOGO_X, Math.round(logoY), LOGO_W, LOGO_H, null);
            drawLoadingBar(g);
        } finally {
            g.dispose();
        }
    }

    private void drawLoadingBar(Graphics2D g) {
        g.drawImage(BAR_DIRT, BAR_X, DIRT_Y, DIRT_W, DIRT_H, null);

        int grown = Math.round(GRASS_W * Math.max(0f, Math.min(1f, progress)));
        if (grown > 0) {
            Shape oldClip = g.getClip();
            g.clipRect(BAR_X, GRASS_Y, grown, GRASS_H);
            g.drawImage(BAR_GRASS, BAR_X, GRASS_Y, GRASS_W, GRASS_H, null);
            g.setClip(oldClip);
        }

        Font font = new Font(UiTheme.DISPLAY_FONT, Font.BOLD, 27);
        FontMetrics fm = g.getFontMetrics(font);
        int baseline = DIRT_Y + (DIRT_H - fm.getHeight()) / 2 + fm.getAscent() - 1;
        UiTheme.drawOutlinedString(g, "LOADING...", W / 2f, baseline, font,
                new Color(252, 229, 148), new Color(63, 37, 16), 2.6f);
    }
}
