import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.EnumMap;

/** 只负责界面、缩放、鼠标输入和刷新；植物行为由各植物类完成。 */
public class GamePanel extends JPanel {
    private final GameModel game;
    private String shownTip="";
    private long tipUntil;
    public boolean isWon() { return game.won; }

    /** 给存档用：拿到当前这一局。 */
    public GameModel model() {
        return game;
    }

    /** 结算页第一行：本关是哪一关。 */
    public String resultLevelLine() {
        return game.level.code + "　" + game.level.title;
    }

    /** 结算页第二行：本关战绩。 */
    public String resultScoreLine() {
        return "消灭 " + game.defeatedCount + " / " + game.level.totalZombies
                + "　·　剩余阳光 " + game.sunshine;
    }
    private final BufferedImage background;

    // 顶部"种子银行"：原版那条木纹横条
    private final SeedBank toolbar = new SeedBank();
    private final JLabel statusLabel = new JLabel();
    private final JToggleButton shovelButton = new JToggleButton();
    private final EnumMap<PlantType, JToggleButton> cards = new EnumMap<>(PlantType.class);

    // 卡片放在卡槽里的位置和大小。跑起来如果没对齐，就微调这 5 个数字。
    private static final int CARD_W = 52, CARD_H = 72;
    private static final int SLOT_X = 70, SLOT_W = 56, SLOT_Y = 8;
    private static final int SHOVEL_SLOT = 7;
    static final int HUD_BANK_X = 8, HUD_BANK_Y = 8, HUD_BANK_W = 522, HUD_BANK_H = 87;
    private static final int HUD_MENU_W = 94, HUD_MENU_H = 36, HUD_MENU_RIGHT = 14, HUD_MENU_TOP = 12;
    private static final int HUD_STATS_W = 244, HUD_STATS_H = 54, HUD_STATS_GAP = 10;

    private final Timer timer;
    private boolean paused;
    private boolean closed;
    private boolean finishNotified;

    /** 第 index 个卡槽里，卡片的左边 x 坐标。 */
    private static int slotX(int index) {
        return SLOT_X + index * SLOT_W + (SLOT_W - CARD_W) / 2;
    }

    private Runnable onFinished = () -> {};

    public boolean isPaused() {
        return paused;
    }

    public void setOnFinished(Runnable action) {
        onFinished = action;
    }

    public void setPaused(boolean value) {
        if (closed || game.gameOver || paused == value) {
            return;
        }

        paused = value;
        timer.stop();

        // 清除暂停期间的时间，继续时不会突然补算
        lastTickNanos = System.nanoTime();
        pendingNanos = 0;

        if (!paused && isDisplayable()) {
            timer.start();
        }

        refreshInterface();
        repaint();
    }

    public void stopGame() {
        closed = true;
        timer.stop();
        pendingNanos = 0;
    }

    /** 设置倍速。切换时清掉积攒的时间，避免突然快进一帧。 */
    public void setSpeed(double value) {
        speed = Math.max(0.25, value);
        lastTickNanos = System.nanoTime();
        pendingNanos = 0;
    }

    /** 测试用倍速：1 = 正常。 */
    private double speed = 1;
    private long lastTickNanos;
    private long pendingNanos;

    // 根据现实经过的时间，补齐应该执行的游戏更新
    private void advanceTo(long now) {
        if (paused || closed) {
            return;
        }
        syncVisibleWorld();
        pendingNanos += (long) (Math.max(0, now - lastTickNanos) * speed);
        lastTickNanos = now;

        long stepNanos = GameModel.STEP * 1_000_000L;

        while (pendingNanos >= stepNanos) {
            game.update();
            pendingNanos -= stepNanos;

            if (game.gameOver
                    && game.blasts.isEmpty()
                    && game.effects.isEmpty()
                    && !game.mowersBusy()) {
                pendingNanos = 0;
                break;
            }
        }
    }

    /** 把 cover 缩放后的真实可见 world-x 区间告诉规则层；不是整张 1120 宽世界。 */
    void syncVisibleWorld() {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        double scale = viewScale();
        if (scale <= 0) return;
        int left = (int) Math.floor(-viewOffsetX() / scale);
        int right = (int) Math.ceil((getWidth() - viewOffsetX()) / scale);
        game.setVisibleWorld(left, right);
    }

    public GamePanel() { this(Level.L1_1); }
    public GamePanel(Level level) { this(level, PlantType.standardValues()); }
    public GamePanel(Level level, PlantType[] seeds) {
        this(new GameModel(level, seeds));
    }
    public GamePanel(Level level, PlantType[] seeds, BattleModifiers modifiers) {
        this(new GameModel(level, seeds, modifiers));
    }
    public GamePanel(GameModel model) {
        game = model;
        background = Assets.load(game.level.map);
        setPreferredSize(new Dimension(GameModel.WIDTH, GameModel.HEIGHT));
        setBackground(new Color(223, 234, 210));
        buildInterface();
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) {
                if (paused || closed) {
                    return;
                }
                double scale = viewScale();
                if (scale <= 0) return;
                double x = (event.getX() - viewOffsetX()) / scale;
                double y = (event.getY() - viewOffsetY()) / scale;
                if (x < 0 || y < 0 || x >= GameModel.WIDTH || y >= GameModel.HEIGHT) return;
                game.handleClick((int)x, (int)y);
                refreshInterface();
                repaint();
            }
        });
        timer = new Timer(GameModel.STEP, e -> {
            if (paused || closed) {
                return;
            }

            advanceTo(System.nanoTime());

            // 只通知一次本局结束
            if (game.gameOver && !finishNotified) {
                finishNotified = true;
                onFinished.run();
            }

            refreshInterface();
            repaint();

            // 等死亡和爆炸效果播完，再停止刷新
            if (game.gameOver
                    && game.blasts.isEmpty()
                    && game.effects.isEmpty()
                    && !game.mowersBusy()) {
                ((Timer) e.getSource()).stop();
            }
        });
        refreshInterface();
    }

    public JPanel getToolbar() { return toolbar; }
    public JLabel getStatusBar() { return statusLabel; }

    private void buildInterface() {
        PlantType[] types = game.allowedPlants;

        // 种子包卡片，数量由本关选卡决定
        for (int i = 0; i < types.length; i++) {
            PlantType type = types[i];
            JToggleButton button = new JToggleButton();
            cards.put(type, button);
            button.setIcon(new ImageIcon(Assets.iconFit(
                    "graphics/Cards/card_" + type.cardImage + ".png", CARD_W, CARD_H)));
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setMargin(new Insets(0, 0, 0, 0));
            button.setBounds(slotX(i), SLOT_Y, CARD_W, CARD_H);
            toolbar.add(button);
            button.addActionListener(e -> {
                if (paused || closed) {
                    return;
                }
                game.selectPlant(type);
                refreshInterface();
                repaint();
            });
        }

        // 原版铲子固定在种子银行最右边（第 8 槽），不会跟着卡数量往左跑。
        shovelButton.setIcon(new ImageIcon(
                Assets.iconFit("graphics/Screen/shovel.png", CARD_W, CARD_H)));
        shovelButton.setContentAreaFilled(false);
        shovelButton.setBorderPainted(false);
        shovelButton.setFocusPainted(false);
        shovelButton.setMargin(new Insets(0, 0, 0, 0));
        shovelButton.setBounds(slotX(SHOVEL_SLOT), SLOT_Y, CARD_W, CARD_H);
        toolbar.add(shovelButton);
        shovelButton.addActionListener(e -> {
            if (paused || closed) {
                return;
            }
            game.selectShovel();
            refreshInterface();
            repaint();
        });

        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(36, 23, 13));
        statusLabel.setForeground(UiTheme.CREAM);
        statusLabel.setFont(UiTheme.font(Font.PLAIN, 12));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
    }

    private void refreshInterface() {
        for (PlantType type : game.allowedPlants) {
            JToggleButton button = cards.get(type);
            if (button == null) {
                continue;
            }
            button.setSelected(game.selectedPlant == type);
            button.setEnabled(!game.gameOver && !paused && !closed);
        }
        shovelButton.setSelected(game.shovelSelected);
        shovelButton.setEnabled(!game.gameOver && !paused && !closed);
        statusLabel.setText("F11 全屏 / Esc 退出全屏");

        if (!shownTip.equals(game.tip)) {
            shownTip = game.tip;
            tipUntil = System.nanoTime() + 1_800_000_000L;
        }
        toolbar.repaint();
    }

    private void drawTip(Graphics original) {
        if(paused||closed||game.gameOver||System.nanoTime()>tipUntil)return;
        Graphics2D g=(Graphics2D)original.create();
        try {
            Font font = UiTheme.font(Font.BOLD, 17);
            int width = getFontMetrics(font).stringWidth(shownTip) + 84;
            int height = 64;
            int x = (getWidth() - width) / 2, y = getHeight() / 2 - height / 2;
            g.translate(x, y);
            // 对局内短提示：从原版 UiPaper 抠出的浅色羊皮纸，不带木牌底。
            UiTheme.paintParchmentTip(g, width, height);
            g.setFont(font);
            g.setColor(new Color(64, 39, 20));
            FontMetrics fm = g.getFontMetrics();
            int textX = (width - fm.stringWidth(shownTip)) / 2;
            int textY = (height - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(shownTip, textX, textY);
        } finally {g.dispose();}
    }

    private double viewScale() {
        // 背景要铺满整个窗口：用 cover 方式缩放，两侧/上下多出的部分裁掉。
        return Math.max(getWidth() / (double)GameModel.WIDTH, getHeight() / (double)GameModel.HEIGHT);
    }

    private double viewOffsetX() {
        double centered = (getWidth() - GameModel.WIDTH * viewScale()) / 2.0;
        if (centered >= 0) return centered;
        // 窗口比 1120×480 更“窄高”时，把裁切对准草坪：宁可少露右侧道路，也别把割草机切掉。
        double gridCenter = GameModel.GRID_X + GameModel.COLS * GameModel.CELL_W / 2.0;
        return getWidth() / 2.0 - gridCenter * viewScale();
    }

    private double viewOffsetY() {
        return (getHeight() - GameModel.HEIGHT * viewScale()) / 2.0;
    }

    static Rectangle menuButtonBounds(int width) {
        return new Rectangle(width - HUD_MENU_RIGHT - HUD_MENU_W, HUD_MENU_TOP,
                HUD_MENU_W, HUD_MENU_H);
    }

    private static Rectangle statsPlaqueBounds(int width) {
        Rectangle menu = menuButtonBounds(width);
        return new Rectangle(menu.x - HUD_STATS_GAP - HUD_STATS_W, HUD_MENU_TOP,
                HUD_STATS_W, HUD_STATS_H);
    }
    @Override
    public void addNotify() {
        super.addNotify();

        lastTickNanos = System.nanoTime();
        pendingNanos = 0;

        if (!paused && !closed
                && (!game.gameOver
                || !game.blasts.isEmpty()
                || !game.effects.isEmpty()
                || game.mowersBusy())) {
            timer.start();
        }
    }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    @Override protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D)original.create();
        try {
            double scale = viewScale();
            if (scale <= 0) return;
            g.translate(viewOffsetX(), viewOffsetY());
            g.scale(scale, scale);
            g.clipRect(0, 0, GameModel.WIDTH, GameModel.HEIGHT);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(background, 0, 0, GameModel.WIDTH, GameModel.HEIGHT, this);
            if (game.rakeActive) game.drawRake(g);
            for (int row = 0; row < GameModel.ROWS; row++) {
                for (int col = 0; col < GameModel.COLS; col++) {
                    Plant plant = game.plants[row][col];
                    boolean healing = game.selectedPlant == PlantType.WALLNUT
                            && game.isWallnutHealTarget(row, col);
                    boolean planting = game.selectedPlant != null
                            && (game.selectedPlant == PlantType.COFFEEBEAN
                                    ? plant != null && plant.isAsleep(game)
                                            && !plant.isWakingUp()
                                    : plant == null || healing);
                    boolean digging = game.shovelSelected && plant != null;
                    if (planting || digging) {
                        g.setColor(healing ? new Color(125,255,135,70)
                                : (planting ? new Color(255,255,100,55) : new Color(255,100,60,90)));
                        g.fillRect(GameModel.GRID_X + col * GameModel.CELL_W,
                                GameModel.GRID_Y + row * GameModel.CELL_H,
                                GameModel.CELL_W, GameModel.CELL_H);
                    }
                    if (plant != null) plant.draw(g);
                }
            }
            for (LawnMower mower : game.mowers) mower.draw(g);
            for (Enemy enemy : game.enemies) enemy.zombie.draw(g);
            for (Shot shot : game.shots) shot.bullet.draw(g);
            for (Blast blast : game.blasts) blast.draw(g);
            for (Effect effect : game.effects) effect.draw(g);
            for (Sun sun : game.suns) sun.draw(g);
        } finally { g.dispose(); }
        drawStatsPlaque(original);
        drawTip(original);
    }

    /** 悬在背景上的出场/已消灭木牌；不在任何棕色底框里。 */
    private void drawStatsPlaque(Graphics original) {
        Rectangle r = statsPlaqueBounds(getWidth());
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.translate(r.x, r.y);
            UiTheme.paintButton(g, r.width, r.height, UiTheme.Kind.WOOD,
                    false, false, false, true);
            boolean challenge = game.level.challenge;
            String stats = challenge
                    ? "第 " + game.currentWaveNumber() + " / " + game.level.waveCount + " 波　出场 "
                    + game.appearedCount + " / " + game.level.totalZombies
                    + "　已消灭 " + game.defeatedCount
                    : "出场 " + game.appearedCount + " / " + game.level.totalZombies
                    + "　　已消灭 " + game.defeatedCount;
            UiTheme.drawButtonText(g, stats, UiTheme.font(Font.BOLD, challenge ? 13 : 15),
                    UiTheme.Kind.WOOD, r.width, r.height, true);
        } finally {
            g.dispose();
        }
    }

    /** 顶部种子银行：画原版木纹条，把图里画死的"50"换成真实阳光数。 */
    private class SeedBank extends JPanel {
        private final BufferedImage bank =
                Assets.load("graphics/Screen/ChooserBackground.png");
        private final BufferedImage shovelSlotImage =
                Assets.load("graphics/Screen/shovelSlot.png");
        private final int BANK_W = 522, BANK_H = 87;

        SeedBank() {
            setLayout(null);                 // 关掉自动排版，改成手动摆位置
            setPreferredSize(new Dimension(BANK_W, BANK_H));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics original) {
            super.paintComponent(original);
            Graphics2D g = (Graphics2D) original.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setColor(new Color(0, 0, 0, 95));
                g.fillRoundRect(4, 4, BANK_W - 8, BANK_H - 7, 12, 12);
                g.drawImage(bank, 0, 0, BANK_W, BANK_H, null);
                g.drawImage(shovelSlotImage, 456, SLOT_Y, 68, 72, null);

                // 原图左下角那个"50"是画死在图里的，用一块浅色盖掉，改画真实阳光
                g.setColor(new Color(246, 236, 208));
                g.fillRect(16, 58, 62, 26);
                g.setColor(new Color(70, 40, 12));
                g.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
                g.drawString(String.valueOf(game.sunshine), 22, 79);
            } finally {
                g.dispose();
            }
        }

        // 注意：这里覆写的是 paint 而不是 paintComponent。
        // 因为遮罩要画在卡片按钮"上面"，paintComponent 画的东西会被按钮盖住。
        @Override
        public void paint(Graphics original) {
            super.paint(original);

            Graphics2D g = (Graphics2D) original.create();
            try {
                PlantType[] types = game.allowedPlants;
                for (int i = 0; i < types.length; i++) {
                    PlantType type = types[i];
                    int x = slotX(i);
                    int remaining = game.cooldowns[type.ordinal()];
                    boolean poor = game.sunshine < type.cost;

                    // 冷却中或买不起：盖一层半透明黑
                    if (remaining > 0 || poor) {
                        g.setColor(new Color(0, 0, 0, 120));
                        g.fillRect(x, SLOT_Y, CARD_W, CARD_H);
                    }
                    // 冷却中：显示剩余秒数
                    if (remaining > 0) {
                        g.setColor(Color.WHITE);
                        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 15));
                        String text = ((remaining + 999) / 1000) + "s";
                        int tw = g.getFontMetrics().stringWidth(text);
                        g.drawString(text, x + (CARD_W - tw) / 2, SLOT_Y + CARD_H / 2 + 6);
                    }
                    // 已选中：画一圈金色边框
                    if (game.selectedPlant == type) {
                        g.setColor(new Color(255, 226, 120));
                        g.setStroke(new BasicStroke(3));
                        g.drawRect(x - 1, SLOT_Y - 1, CARD_W + 1, CARD_H + 1);
                    }
                }
                if (game.shovelSelected) {
                    int x = slotX(SHOVEL_SLOT);
                    g.setColor(new Color(255, 226, 120));
                    g.setStroke(new BasicStroke(3));
                    g.drawRect(x - 1, SLOT_Y - 1, CARD_W + 1, CARD_H + 1);
                }
            } finally {
                g.dispose();
            }
        }
    }
}
