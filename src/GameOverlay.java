import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.util.function.DoubleConsumer;

/** 覆盖在草坪上，居中显示暂停和胜负结果，并拦截草坪点击。 */
public class GameOverlay extends JPanel {
    // 结算图：白底抠成透明；木框里的空白区由 findInnerRect 自动定位（单位：图片像素）
    private static final BufferedImage VICTORY_IMAGE =
            Assets.removeWhite("graphics/Screen/GameVictory.png");
    private static final BufferedImage LOOSE_IMAGE =
            Assets.removeWhite("graphics/Screen/GameLoose.png");
    private static final int[] VICTORY_RECT = findInnerRect(VICTORY_IMAGE);
    private static final int[] LOOSE_RECT = findInnerRect(LOOSE_IMAGE);

    /** 这个像素是不是接近纯白。 */
    private static boolean isWhite(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return Math.min(r, Math.min(g, b)) >= 244;
    }

    private static boolean sameColor(int a, int b) {
        return Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF)) <= 4
                && Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF)) <= 4
                && Math.abs((a & 0xFF) - (b & 0xFF)) <= 4;
    }

    /** 自动找出"木框里的空白区"：沿中线找最长的一段同色区域。 */
    private static int[] findInnerRect(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int cx = w / 2;

        int bestTop = (int) (h * 0.3), bestLen = 0;
        int y = (int) (h * 0.25);
        while (y < h) {
            int color = img.getRGB(cx, y);
            if (isWhite(color)) {
                y++;
                continue;
            }
            int start = y;
            while (y < h && sameColor(img.getRGB(cx, y), color)) {
                y++;
            }
            if (y - start > bestLen) {
                bestLen = y - start;
                bestTop = start;
            }
        }

        int top = bestTop;
        int bottom = bestTop + bestLen;
        int cy = (top + bottom) / 2;
        int color = img.getRGB(cx, cy);

        int left = cx;
        while (left > 0 && sameColor(img.getRGB(left - 1, cy), color)) {
            left--;
        }
        int right = cx;
        while (right < w - 1 && sameColor(img.getRGB(right + 1, cy), color)) {
            right++;
        }

        int pad = 10;   // 往里缩一点，别贴到木框边
        return new int[]{left + pad, top + pad,
                right - left + 1 - pad * 2, bottom - top + 1 - pad * 2};
    }

    private static final Color VICTORY_TEXT = new Color(92, 58, 20);
    private static final Color LOOSE_TEXT   = new Color(248, 236, 206);

    // —— 菜单弹窗（原版 Options 石板面板 + 三条滑杆 + 四个石按钮）——
    private final GameOptionsPanel optionsPanel;

    // —— 结算用 ——
    private final JLabel resultLevel = new JLabel();
    private final JLabel resultScore = new JLabel();
    private final JLabel resultCoins = new JLabel();
    private final JLabel resultNotice = new JLabel();
    private final JButton next = new PvzButton("下一关", UiTheme.Kind.SEED, 15);
    private final JButton retry = new PvzButton("重新开始", UiTheme.Kind.SEED, 15);
    private final JButton back = new PvzButton("返回主菜单", UiTheme.Kind.SEED, 15);
    private final JPanel resultCard = new JPanel();

    private Runnable continueAction = () -> {};
    private Runnable nextAction = () -> {};
    private Runnable restartAction = () -> {};
    private Runnable menuAction = () -> {};
    private Runnable almanacAction = () -> {};
    private DoubleConsumer speedAction = value -> {};

    private BufferedImage resultImage;
    private int[] frame;
    private boolean resultMode;
    private boolean won;
    private int imageX, imageY, imageW, imageH;

    public void setContinueAction(Runnable action) { continueAction = action; }
    public void setNextAction(Runnable action) { nextAction = action; }
    public void setAlmanacAction(Runnable action) { almanacAction = action; }
    public void setSpeedAction(DoubleConsumer action) { speedAction = action; }

    public GameOverlay(Runnable restart, Runnable menu) {
        restartAction = restart;
        menuAction = menu;

        setLayout(null);
        setOpaque(false);

        optionsPanel = new GameOptionsPanel(
                () -> continueAction.run(),
                () -> restartAction.run(),
                () -> menuAction.run(),
                () -> almanacAction.run(),
                value -> speedAction.accept(value));
        optionsPanel.setVisible(false);
        add(optionsPanel);

        // ===== 结算卡片：透明，直接摆进贴图的木框里 =====
        resultCard.setLayout(new BoxLayout(resultCard, BoxLayout.Y_AXIS));
        resultCard.setOpaque(false);
        resultLevel.setFont(new Font("Microsoft YaHei", Font.BOLD, 21));
        resultScore.setFont(new Font("Microsoft YaHei", Font.PLAIN, 17));
        resultCoins.setFont(new Font("Microsoft YaHei", Font.BOLD, 17));
        resultNotice.setFont(new Font("Microsoft YaHei", Font.BOLD, 15));
        resultLevel.setAlignmentX(CENTER_ALIGNMENT);
        resultScore.setAlignmentX(CENTER_ALIGNMENT);
        resultCoins.setAlignmentX(CENTER_ALIGNMENT);
        resultNotice.setAlignmentX(CENTER_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.setOpaque(false);
        for (JButton button : new JButton[]{next, retry, back}) {
            actions.add(button);
        }
        next.addActionListener(e -> nextAction.run());
        retry.addActionListener(e -> restartAction.run());
        back.addActionListener(e -> menuAction.run());

        resultCard.add(Box.createVerticalGlue());
        resultCard.add(resultLevel);
        resultCard.add(Box.createVerticalStrut(8));
        resultCard.add(resultScore);
        resultCard.add(Box.createVerticalStrut(8));
        resultCard.add(resultCoins);
        resultCard.add(resultNotice);
        resultCard.add(Box.createVerticalStrut(18));
        resultCard.add(actions);
        resultCard.add(Box.createVerticalGlue());
        resultCard.setVisible(false);
        add(resultCard);

        // 吞掉草坪上的鼠标点击
        addMouseListener(new MouseAdapter() {});
        setVisible(false);
    }

    public void showOptions(double speed) {
        resultMode = false;
        resultImage = null;
        optionsPanel.openWithSpeed(speed);
        optionsPanel.setVisible(true);
        resultCard.setVisible(false);
        setVisible(true);
        revalidate();
        repaint();
    }

    public void hideMenu() {
        optionsPanel.setVisible(false);
        setVisible(false);
    }

    public void showResult(boolean won, boolean hasNext, String levelLine, String scoreLine) {
        showResult(won, hasNext, levelLine, scoreLine, null, null);
    }

    public void showResult(boolean won, boolean hasNext, String levelLine, String scoreLine,
                           String coinLine, String noticeLine) {
        this.won = won;
        this.resultMode = true;
        this.resultImage = won ? VICTORY_IMAGE : LOOSE_IMAGE;
        this.frame = won ? VICTORY_RECT : LOOSE_RECT;

        Color textColor = won ? VICTORY_TEXT : LOOSE_TEXT;
        resultLevel.setForeground(textColor);
        resultScore.setForeground(textColor);
        resultLevel.setText(levelLine);
        resultScore.setText(scoreLine);
        resultCoins.setVisible(coinLine != null && !coinLine.isEmpty());
        resultCoins.setText(coinLine == null ? "" : coinLine);
        resultCoins.setForeground(textColor);
        resultNotice.setVisible(noticeLine != null && !noticeLine.isEmpty());
        resultNotice.setText(noticeLine == null ? "" : noticeLine);
        if (won) resultNotice.setForeground(new Color(37, 96, 35));
        next.setVisible(won && hasNext);

        optionsPanel.setVisible(false);
        resultCard.setVisible(true);
        setVisible(true);
        revalidate();
        repaint();
    }

    @Override
    public void doLayout() {
        if (resultMode && resultImage != null) {
            // 结算图：等比缩到面板的 80% 宽、88% 高，居中
            int maxW = (int) (getWidth() * 0.80);
            int maxH = (int) (getHeight() * 0.88);
            double scale = Math.min(maxW / (double) resultImage.getWidth(),
                    maxH / (double) resultImage.getHeight());
            imageW = (int) Math.round(resultImage.getWidth() * scale);
            imageH = (int) Math.round(resultImage.getHeight() * scale);
            imageX = (getWidth() - imageW) / 2;
            imageY = (getHeight() - imageH) / 2;

            // 把"图片像素坐标"换算成"屏幕上画出来的坐标"
            double sx = imageW / (double) resultImage.getWidth();
            double sy = imageH / (double) resultImage.getHeight();
            resultCard.setBounds(
                    imageX + (int) (frame[0] * sx),
                    imageY + (int) (frame[1] * sy),
                    (int) (frame[2] * sx),
                    (int) (frame[3] * sy));
            resultCard.doLayout();
        } else if (getWidth() > 0 && getHeight() > 0) {
            double scale = Math.min(getWidth() * 0.68 / 423.0,
                    getHeight() * 0.90 / 498.0);
            int w = (int) Math.round(423 * scale);
            int h = (int) Math.round(498 * scale);
            optionsPanel.setBounds((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, 145));
        g.fillRect(0, 0, getWidth(), getHeight());

        if (resultMode && resultImage != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(resultImage, imageX, imageY, imageW, imageH, null);
            } finally {
                g2.dispose();
            }
        }
    }
}
