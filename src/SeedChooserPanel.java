import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** 选卡界面：原版那块"选择你的植物吧！"木板。 */
public class SeedChooserPanel extends JPanel {
    /** 本次运行的有效选卡上限（基础6，买额外卡槽后为7；第8槽固定是铲子）。 */
    private final int maxSeeds;
    private static final int CARD_W = 65, CARD_H = 90;

    // 木板图（465×513）里那块内凹区域的边界。没对齐就调这 4 个数。
    private static final int INNER_X = 14, INNER_Y = 38, INNER_W = 437, INNER_H = 404;

    // 卡片格子：默认 5 列，格子尺寸会按卡片数量自动缩小
    private static final int COLS = 5;
    private static final int CELL_W_MAX = 87, CELL_H_MAX = 104;

    // 图里已经画好了"开始战斗！"，把隐形按钮盖在它上面
    private static final int START_X = 152, START_Y = 458, START_W = 160, START_H = 45;
    /** 标题底现在是浅色 A3 羊皮纸，文字用深墨色/深红色。 */
    private static final Color HINT_COLOR = new Color(64, 39, 20);
    private static final Color WARN_COLOR = new Color(148, 34, 21);

    private final Level level;
    private final Consumer<PlantType[]> onStart;
    private final BufferedImage background;
    private final BufferedImage board = Assets.load("graphics/Screen/PanelBackground.png");
    private final BufferedImage startImage = Assets.load("graphics/Screen/StartButton.png");
    private final PlantType[] types;
    private final List<PlantType> chosen = new ArrayList<>();
    private final JToggleButton[] cardButtons;
    private final JButton startButton = new JButton();
    private final JButton backButton = new PvzButton("返回主菜单", UiTheme.Kind.WOOD, 14);
    private final JLabel hint = new JLabel("", SwingConstants.CENTER);

    private int boardX, boardY;
    private int cellW, cellH, gridX, gridY;
    private boolean hoveringStart;
    private Timer hintTimer;

    public SeedChooserPanel(Level level, Consumer<PlantType[]> onStart, Runnable onBack) {
        // 兼容旧的直接构造调用：基础上限统一 6；正式调用由 GameController 传入有效上限。
        this(level, onStart, onBack, ShopService.BASE_SEED_SLOTS);
    }

    public SeedChooserPanel(Level level, Consumer<PlantType[]> onStart, Runnable onBack, int maxSeeds) {
        this(level, onStart, onBack, maxSeeds, PlantType.standardValues());
    }

    /** availablePlants 可以包含已金币买断的商店专属植物；UI 格子仍按 5 列自适应。 */
    public SeedChooserPanel(Level level, Consumer<PlantType[]> onStart, Runnable onBack, int maxSeeds,
                            PlantType[] availablePlants) {
        this.level = level;
        this.maxSeeds = Math.min(7, Math.max(1, maxSeeds));
        this.onStart = onStart;
        this.background = Assets.load(level.map);
        this.types = availablePlants == null ? PlantType.standardValues() : availablePlants.clone();
        this.cardButtons = new JToggleButton[types.length];
        setLayout(null);

        for (int i = 0; i < types.length; i++) {
            PlantType type = types[i];
            JToggleButton button = new JToggleButton();
            cardButtons[i] = button;
            button.setIcon(new ImageIcon(Assets.iconFit(
                    "graphics/Cards/card_" + type.cardImage + ".png", CARD_W, CARD_H)));
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setMargin(new Insets(0, 0, 0, 0));
            button.setCursor(new Cursor(Cursor.HAND_CURSOR));
            button.addActionListener(e -> toggle(type));
            add(button);
        }

        startButton.setContentAreaFilled(false);
        startButton.setBorderPainted(false);
        startButton.setFocusPainted(false);
        startButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        startButton.addActionListener(e -> confirm());
        startButton.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoveringStart = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hoveringStart = false; repaint(); }
        });
        add(startButton);

        backButton.addActionListener(e -> onBack.run());
        add(backButton);

        hint.setFont(UiTheme.font(Font.BOLD, 17));
        hint.setForeground(HINT_COLOR);
        add(hint);

        refreshHint();
    }

    private void toggle(PlantType type) {
        if (chosen.remove(type)) {
            // 取消选择
        } else if (chosen.size() < maxSeeds) {
            chosen.add(type);
        }
        SoundManager.play(SoundEffect.CLICK);
        updateCardStates();
        repaint();
    }

    private void updateCardStates() {
        for (int i = 0; i < types.length; i++) {
            cardButtons[i].setSelected(chosen.contains(types[i]));
        }
        refreshHint();
    }

    private void refreshHint() {
        hint.setForeground(HINT_COLOR);
        hint.setText(level.code + "  " + level.title + "　｜　已选 " + chosen.size() + " / " + maxSeeds
                + (chosen.isEmpty() ? "　先选植物再开始" : "　选好后点『开始战斗！』"));
    }

    /** 顶部红字警告，1.6 秒后自动恢复成正常提示。 */
    private void warn(String message) {
        hint.setForeground(WARN_COLOR);
        hint.setText(message);
        if (hintTimer != null) {
            hintTimer.stop();
        }
        hintTimer = new Timer(1600, e -> refreshHint());
        hintTimer.setRepeats(false);
        hintTimer.start();
    }

    private void confirm() {
        if (chosen.isEmpty()) {
            SoundManager.play(SoundEffect.CLICK);
            warn("还没选植物！至少选 1 张才能开始");
            return;
        }
        SoundManager.play(SoundEffect.CLICK);
        onStart.accept(chosen.toArray(new PlantType[0]));
    }

    @Override
    public void doLayout() {
        boardX = (getWidth() - board.getWidth()) / 2;
        boardY = (getHeight() - board.getHeight()) / 2;

        int rows = (types.length + COLS - 1) / COLS;
        cellW = Math.min(CELL_W_MAX, INNER_W / COLS);
        cellH = Math.min(CELL_H_MAX, Math.max(CARD_H, INNER_H / rows));

        gridX = boardX + INNER_X + (INNER_W - COLS * cellW) / 2;
        gridY = boardY + INNER_Y + (INNER_H - rows * cellH) / 2;

        for (int i = 0; i < cardButtons.length; i++) {
            cardButtons[i].setBounds(cardX(i), cardY(i), CARD_W, CARD_H);
        }
        startButton.setBounds(boardX + START_X, boardY + START_Y, START_W, START_H);
        backButton.setBounds(getWidth() - 170, 8, 152, 44);
        // 不要铺满整行：标签虽然透明，但仍会抢走鼠标点击，
        // 铺满就会把右上角的"返回主菜单"按住点不动。
        hint.setBounds(170, Math.max(4, boardY - 58), Math.max(200, getWidth() - 340), 56);
    }

    private int cardX(int index) {
        return gridX + (index % COLS) * cellW + (cellW - CARD_W) / 2;
    }

    private int cardY(int index) {
        return gridY + (index / COLS) * cellH + (cellH - CARD_H) / 2;
    }

    @Override
    protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D) original.create();
        try {
            Assets.drawCover(g, background, 0, 0, getWidth(), getHeight());
            g.setColor(new Color(0, 0, 0, 55));
            g.fillRect(0, 0, getWidth(), getHeight());

            g.setColor(new Color(0, 0, 0, 90));
            g.fillRoundRect(boardX + 7, boardY + 8, board.getWidth(), board.getHeight(), 18, 18);
            g.drawImage(board, boardX, boardY, null);
            drawHintRibbon(g);

            for (int i = 0; i < cardButtons.length; i++) {
                if (!cardButtons[i].isSelected()) {
                    continue;
                }
                g.setColor(new Color(255, 224, 100, 60));
                g.fillRoundRect(cardX(i) - 5, cardY(i) - 5, CARD_W + 11, CARD_H + 11, 12, 12);
                g.setColor(new Color(255, 226, 120));
                g.setStroke(new BasicStroke(3));
                g.drawRect(cardX(i) - 2, cardY(i) - 2, CARD_W + 3, CARD_H + 3);
            }

            int sx = boardX + START_X;
            int sy = boardY + START_Y;
            g.drawImage(startImage, sx + 3, sy + 6,
                    startImage.getWidth(), startImage.getHeight(), null);

            if (chosen.isEmpty()) {
                // 一张没选：把按钮压暗，暗示"现在按不了"
                g.setColor(new Color(0, 0, 0, 100));
                g.fillRoundRect(sx + 3, sy + 6, startImage.getWidth(), startImage.getHeight(), 5, 5);
            } else if (hoveringStart) {
                // StartButton 没有配套悬停素材：保留原来的淡白光 + 金边悬停。
                g.setColor(new Color(255, 255, 255, 25));
                g.fillRoundRect(sx + 3, sy + 6, startImage.getWidth(), startImage.getHeight(), 5, 5);
                g.setColor(new Color(255, 226, 130, 200));
                g.setStroke(new BasicStroke(2));
                g.drawRoundRect(sx + 4, sy + 7, startImage.getWidth() - 2,
                        startImage.getHeight() - 2, 5, 5);
            }
        } finally {
            g.dispose();
        }
    }

    /** 顶部关卡/已选数量标题：用之前抠好的 A3 UiParchmentTip 羊皮纸横向拉长做底。 */
    private void drawHintRibbon(Graphics2D g) {
        FontMetrics fm = getFontMetrics(hint.getFont());
        int tw = fm.stringWidth(hint.getText());
        int rw = Math.min(getWidth() - 32, tw + 44);
        int rh = hint.getHeight();
        int rx = (getWidth() - rw) / 2;
        int ry = hint.getY();
        Graphics2D plaque = (Graphics2D) g.create();
        try {
            plaque.translate(rx, ry);
            UiTheme.paintParchmentTip(plaque, rw, rh);
        } finally {
            plaque.dispose();
        }
    }
}
