import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 进入关卡 / 选卡之前，戴夫在院子前的一段碎碎念。
 * 三段内容分别交代关卡名、僵尸数/初始阳光/卡槽上限，以及本关昼夜规则。
 * 点击（左键）、空格或回车：先补全正在打字的一句，再翻到下一句；最后一句后进入选卡。
 */
public class DaveIntroPanel extends JPanel {
    private static final int W = 1120, H = 650;
    private static final Rectangle BUBBLE = new Rectangle(330, 70, 710, 465);
    private static final float BUBBLE_CENTER_X = BUBBLE.x + BUBBLE.width / 2f;
    private static final int TEXT_MAX_W = 566;
    private static final int TEXT_TOP = 163, TEXT_BOTTOM = 405;
    private static final float CHARS_PER_SECOND = 31f;

    private static final BufferedImage DAVE = Assets.load("graphics/Screen/ShopDaveFull.png");
    private static final BufferedImage SPEECH = Assets.load("graphics/Screen/DaveSpeechBubble.png");

    private static final SoundEffect[] VOICES = {
            SoundEffect.DAVE1, SoundEffect.DAVE2, SoundEffect.DAVE3
    };

    private final String[] pages;
    private final BufferedImage background;
    private final Runnable onContinue;
    private final Timer timer;
    private final long introStartNanos = System.nanoTime();
    private int pageIndex;
    private int charsShown;
    private long pageStartNanos = introStartNanos;
    private boolean finished;

    public DaveIntroPanel(Level level, int effectiveSeedSlots, Runnable onContinue) {
        this.pages = dialogueFor(level, effectiveSeedSlots);
        this.background = Assets.load(level.map);
        this.onContinue = onContinue;

        setPreferredSize(new Dimension(W, H));
        setOpaque(true);
        setBackground(new Color(15, 11, 27));
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) advance();
            }
        };
        addMouseListener(mouse);
        bindKey("SPACE");
        bindKey("ENTER");

        playVoice(0);
        timer = new Timer(24, e -> tick());
        timer.start();
    }

    /** 每关三段不同内容；卡槽用本次运行的有效上限（含商店额外卡槽）。 */
    static String[] dialogueFor(Level level, int effectiveSeedSlots) {
        String flavor = switch (level.code) {
            case "1-1" -> "第一关嘛，先热热身，别紧张！";
            case "1-2" -> "听说这关有路障僵尸，记得带够豌豆！";
            case "1-3" -> "晚上黑乎乎的，可别把我的玉米卷看丢了！";
            case "1-4" -> "僵尸潮来了，这回可比平时热闹多了！";
            case "1-5" -> "今晚是决战！揍扁他们，我请你吃玉米卷！";
            default -> "想玩生存模式？那就来点刺激的！";
        };
        String sunRule = level.night
                ? "夜晚天上不会掉阳光，可得省着点花！"
                : "白天天上会掉阳光，记得及时去捡！";
        return new String[]{
                "嘿！我是疯狂戴夫！" + flavor + "接下来要闯的是 " + level.code + "「" + level.title + "」！",
                "这关有 " + level.totalZombies + " 只僵尸，开局给你 " + level.initialSun
                        + " 阳光。最多只能带 " + effectiveSeedSlots + " 张植物卡。",
                sunRule + "选好植物，别让僵尸偷了我的玉米卷！"
        };
    }

    private void bindKey(String keyStroke) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyStroke), "daveNext");
        getActionMap().put("daveNext", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                advance();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(() -> {
            if (!finished && isShowing()) requestFocusInWindow();
        });
    }

    private void playVoice(int index) {
        SoundManager.play(VOICES[index % VOICES.length]);
    }

    private void tick() {
        if (finished) return;
        int next = Math.min(pages[pageIndex].length(),
                (int) ((System.nanoTime() - pageStartNanos) / 1_000_000_000.0 * CHARS_PER_SECOND));
        if (next != charsShown) {
            charsShown = next;
            repaint();
        }
    }

    /** 包内可见：渲染/流程测试可以直接调用，等价于一次左键点击。 */
    void advance() {
        if (finished) return;
        if (charsShown < pages[pageIndex].length()) {
            // 第一次点击先把这句补全，不翻页。
            charsShown = pages[pageIndex].length();
            repaint();
            return;
        }
        if (pageIndex < pages.length - 1) {
            pageIndex++;
            charsShown = 0;
            pageStartNanos = System.nanoTime();
            playVoice(pageIndex);
            repaint();
            return;
        }
        SoundManager.play(SoundEffect.CLICK);
        finished = true;
        timer.stop();
        onContinue.run();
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

            drawBackground(g);
            drawDave(g);
            drawSpeechBubble(g);
        } finally {
            g.dispose();
        }
    }

    private void drawBackground(Graphics2D g) {
        double scale = Math.max(W / (double) background.getWidth(), H / (double) background.getHeight());
        int dw = (int) Math.round(background.getWidth() * scale);
        int dh = (int) Math.round(background.getHeight() * scale);
        g.drawImage(background, (W - dw) / 2, (H - dh) / 2, dw, dh, null);
        // 让画面稍微压暗，白气泡和戴夫更突出（夜关本来就暗，也仍然看得见草坪）。
        g.setColor(new Color(9, 7, 22, 62));
        g.fillRect(0, 0, W, H);
    }

    private void drawDave(Graphics2D g) {
        double t = (System.nanoTime() - introStartNanos) / 1_000_000_000.0;
        int bob = (int) Math.round(Math.sin(t * 2.05) * 4.0);
        g.drawImage(DAVE, -14, 28 + bob, 340, 667, null);
    }

    private void drawSpeechBubble(Graphics2D g) {
        double pageAge = (System.nanoTime() - pageStartNanos) / 1_000_000_000.0;
        float pop = Math.min(1f, (float) pageAge / 0.16f);
        float scale = 1f - 0.035f * (1f - pop) * (1f - pop);
        Graphics2D bg = (Graphics2D) g.create();
        try {
            bg.translate(BUBBLE.x + BUBBLE.width / 2.0, BUBBLE.y + BUBBLE.height / 2.0);
            bg.scale(scale, scale);
            bg.translate(-BUBBLE.x - BUBBLE.width / 2.0, -BUBBLE.y - BUBBLE.height / 2.0);
            bg.drawImage(SPEECH, BUBBLE.x, BUBBLE.y, BUBBLE.width, BUBBLE.height, null);
        } finally {
            bg.dispose();
        }

        Font textFont = new Font(UiTheme.FANCY_FONT, Font.BOLD, 31);
        FontMetrics fm = g.getFontMetrics(textFont);
        List<String> lines = wrap(g, pages[pageIndex], textFont, TEXT_MAX_W);
        int lineH = Math.round(fm.getHeight() * 1.30f);
        int blockH = lines.size() * lineH;
        int startY = TEXT_TOP + Math.max(0, (TEXT_BOTTOM - TEXT_TOP - blockH) / 2) + fm.getAscent();

        g.setFont(textFont);
        g.setColor(new Color(39, 30, 27));
        int remaining = charsShown;
        int y = startY;
        for (String line : lines) {
            if (remaining <= 0) break;
            int take = Math.min(line.length(), remaining);
            int lineStartX = Math.round(BUBBLE_CENTER_X) - fm.stringWidth(line) / 2;
            g.drawString(line.substring(0, take), lineStartX, y);
            remaining -= line.length();
            y += lineH;
        }

        boolean complete = charsShown >= pages[pageIndex].length();
        String hint;
        if (!complete) {
            hint = "点击显示全文";
        } else if (pageIndex == pages.length - 1) {
            hint = "点击继续，去选植物  →";
        } else {
            hint = "点击继续   " + (pageIndex + 1) + " / " + pages.length;
        }
        Font hintFont = UiTheme.font(Font.PLAIN, 18);
        g.setFont(hintFont);
        g.setColor(new Color(92, 63, 40, complete ? 235 : 155));
        int hintW = g.getFontMetrics(hintFont).stringWidth(hint);
        g.drawString(hint, Math.round(BUBBLE_CENTER_X) - hintW / 2, BUBBLE.y + 383);

        // 右下角三个小点表示还有几句碎碎念，当前句高亮。
        int dotsY = BUBBLE.y + 354;
        for (int i = 0; i < pages.length; i++) {
            int dotX = Math.round(BUBBLE_CENTER_X + (i - (pages.length - 1) / 2f) * 19);
            g.setColor(i == pageIndex ? new Color(110, 76, 42, 220) : new Color(110, 76, 42, 72));
            g.fillOval(dotX - 4, dotsY - 4, 8, 8);
        }
    }

    private static List<String> wrap(Graphics2D g, String text, Font font, int maxW) {
        FontMetrics fm = g.getFontMetrics(font);
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\n') {
                lines.add(line.toString().trim());
                line.setLength(0);
                continue;
            }
            if (line.length() > 0 && fm.stringWidth(line.toString() + ch) > maxW
                    && "，。、；：！？）》】”’…,.!?;:".indexOf(ch) < 0
                    && !(isAsciiWordChar(ch) && isAsciiWordChar(line.charAt(line.length() - 1)))) {
                lines.add(line.toString().trim());
                line.setLength(0);
                if (ch == ' ') continue;
            }
            line.append(ch);
        }
        if (line.length() > 0) lines.add(line.toString().trim());
        return lines;
    }

    private static boolean isAsciiWordChar(char ch) {
        return ch >= '0' && ch <= '9' || ch >= 'A' && ch <= 'Z'
                || ch >= 'a' && ch <= 'z' || ch == '-' || ch == '.' || ch == '+';
    }
}
