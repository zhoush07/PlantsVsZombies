import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/**
 * 戴夫的商店（全屏面板）。
 * 场景是原版 StoreScreen 素材的合成：Store_Background + Store_Car + Store_HatchbackOpen + Store_Sign，
 * 左侧使用官方 Wiki 的完整 CrazyDave 全身立绘；五件商品使用 Almanac_PlantCard 图鉴卡牌框：
 * 上栏三件道具，下栏尾灯之间两张商店专属植物卡。
 * 界面只展示 RunState 并调用 ShopService.buy()，不会自行扣钱。
 */
public class ShopPanel extends JPanel {
    private static final int W = 1120, H = 650;
    private static final ShopService.Product[] PRODUCTS = ShopService.Product.values();
    private static final Rectangle[] CARDS = {
            new Rectangle(592, 135, 120, 179),
            new Rectangle(724, 135, 120, 179),
            new Rectangle(856, 135, 120, 179),
            new Rectangle(534, 318, 120, 179),
            new Rectangle(666, 318, 120, 179)
    };
    private static final Rectangle BACK_RECT = new Rectangle(22, 12, 168, 56);
    private static final Rectangle COIN_BANK = new Rectangle(904, 594, 190, 46);
    private static final int CARD_BUTTON_LOCAL_Y = 150;
    private static final int CARD_BUTTON_H = 28;
    private static final int NONE = -1, BACK_ACTION = 5;

    private static final BufferedImage SCENE = Assets.load("graphics/Screen/ShopScene.png");
    private static final BufferedImage[] ICONS = {
            Assets.load("graphics/Screen/ShopIconSlot.png"),
            Assets.load("graphics/Screen/ShopRake.png"),
            Assets.load("graphics/Screen/ShopIconAid.png"),
            Assets.load("graphics/Plants/TwinSunflower/TwinSunflower1.gif"),
            Assets.load("graphics/Plants/GatlingPea/GatlingPea.gif")
    };
    private static final BufferedImage PLANT_CARD = Assets.load("graphics/Screen/Almanac_PlantCard.png");
    private static final BufferedImage GROUND_DAY = Assets.load("graphics/Screen/Almanac_GroundDay.jpg");
    private static final BufferedImage PRICE_TAG = Assets.load("graphics/Screen/ShopPriceTag.png");
    private static final BufferedImage COIN_BANK_IMAGE = Assets.load("graphics/Screen/ShopCoinBank.png");
    private static final BufferedImage BUY_UP = Assets.load("graphics/Screen/ShopBuyUp.png");
    private static final BufferedImage BUY_DOWN = Assets.load("graphics/Screen/ShopBuyDown.png");
    private static final String[] DESCRIPTIONS = {
            "所有关卡槽 6→7\n重玩生效·仅本次运行",
            "首个僵尸受 1800 伤害\n3 次·新局耗 1 次·不退",
            "选坚果墙点受损坚果\n50 阳光→回满 4000 血",
            "商店专属·选卡新增\n每轮产 2 份阳光",
            "商店专属·选卡新增\n每轮 4 连发豌豆"
    };
    private final RunState runState;
    private final Runnable back;
    private int hover = NONE;
    private int pressed = NONE;

    public ShopPanel(RunState runState, Runnable back) {
        this.runState = runState;
        this.back = back;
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
                int hit = hitAt(toX(e), toY(e));
                if (hit != NONE) {
                    pressed = hit;
                    repaint();
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                int hit = hitAt(toX(e), toY(e));
                if (pressed != NONE && pressed == hit) {
                    int action = pressed;
                    pressed = NONE;
                    perform(action);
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

    private double xScale() { return getWidth() / (double) W; }
    private double yScale() { return getHeight() / (double) H; }
    private double toX(MouseEvent e) { return e.getX() / xScale(); }
    private double toY(MouseEvent e) { return e.getY() / yScale(); }

    private static Rectangle buttonRect(int i) {
        Rectangle c = CARDS[i];
        return new Rectangle(c.x + 16, c.y + CARD_BUTTON_LOCAL_Y, c.width - 32, CARD_BUTTON_H);
    }

    private boolean isSoldOut(ShopService.Product p) {
        return p != ShopService.Product.RAKE && ShopService.isOwnedOrInUse(runState, p);
    }

    private boolean canBuy(int i) {
        ShopService.Product p = PRODUCTS[i];
        return ShopService.isShopUnlocked()
                && !ShopService.isOwnedOrInUse(runState, p)
                && runState.coins >= p.price;
    }

    private int hitAt(double x, double y) {
        if (BACK_RECT.contains(x, y)) return BACK_ACTION;
        for (int i = 0; i < CARDS.length; i++) {
            if (canBuy(i) && buttonRect(i).contains(x, y)) return i;
        }
        return NONE;
    }

    private void updateHover(MouseEvent e) {
        int hit = hitAt(toX(e), toY(e));
        if (hit != hover) {
            hover = hit;
            setCursor(hit == NONE ? Cursor.getDefaultCursor()
                    : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            repaint();
        }
    }

    private void perform(int action) {
        if (action == BACK_ACTION) {
            SoundManager.play(SoundEffect.CLICK);
            back.run();
            return;
        }
        ShopService.Result result = ShopService.buy(runState, PRODUCTS[action]);
        if (result == ShopService.Result.SUCCESS) {
            SoundManager.play(SoundEffect.CLICK);
            hover = pressed = NONE;
            setCursor(Cursor.getDefaultCursor());
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.scale(xScale(), yScale());
            g.drawImage(SCENE, 0, 0, W, H, null);

            for (int i = 0; i < CARDS.length; i++) drawProductCard(g, i);
            drawBackButton(g);
            drawCoinBank(g);
        } finally {
            g.dispose();
        }
    }

    private void drawProductCard(Graphics2D g, int i) {
        Rectangle c = CARDS[i];
        ShopService.Product p = PRODUCTS[i];
        boolean soldOut = isSoldOut(p);

        // 图鉴 PlantCard 的透明预览窗里先铺原版 GroundDay 草地与商品图标，再盖整张卡片框。
        int wx = c.x + (int) Math.round(70 * c.width / 324.0);
        int wy = c.y + (int) Math.round(31 * c.height / 484.0);
        int ww = (int) Math.round(182 * c.width / 324.0);
        int wh = (int) Math.round(134 * c.height / 484.0);
        g.drawImage(GROUND_DAY, wx, wy, ww, wh, null);
        Assets.drawFit(g, ICONS[i], wx + 5, wy + 4, ww - 10, wh - 7);
        g.drawImage(PLANT_CARD, c.x, c.y, c.width, c.height, null);

        Font nameFont = new Font(UiTheme.FANCY_FONT, Font.BOLD, 15);
        UiTheme.drawOutlinedString(g, p.displayName, c.x + c.width / 2f, c.y + 77, nameFont,
                new Color(250, 210, 114), new Color(55, 31, 17), 1.5f);

        int tagW = 92, tagH = 19;
        int tagX = c.x + (c.width - tagW) / 2, tagY = c.y + 82;
        g.drawImage(PRICE_TAG, tagX, tagY, tagW, tagH, null);
        Font priceFont = UiTheme.font(Font.BOLD, 12);
        String price = p.price + " 金币";
        g.setFont(priceFont);
        g.setColor(new Color(83, 48, 10));
        FontMetrics pf = g.getFontMetrics();
        g.drawString(price, tagX + (tagW - pf.stringWidth(price)) / 2,
                tagY + (tagH - pf.getHeight()) / 2 + pf.getAscent() - 1);

        drawWrappedCentered(g, DESCRIPTIONS[i], c.x + c.width / 2, c.y + 104,
                c.width - 26, c.y + 136, UiTheme.font(Font.PLAIN, 9),
                new Color(52, 38, 30));

        drawStatus(g, i, c, p);

        if (soldOut) drawSoldOutStamp(g, c.x + c.width / 2, c.y + 37);

        Rectangle b = buttonRect(i);
        boolean enabled = canBuy(i);
        boolean down = enabled && pressed == i;
        Graphics2D sg = (Graphics2D) g.create();
        try {
            sg.translate(b.x, b.y + (down ? 1 : 0));
            Composite oldComposite = sg.getComposite();
            if (!enabled) {
                sg.setComposite(AlphaComposite.SrcOver.derive(0.56f));
                sg.drawImage(BUY_UP, 0, 0, b.width, b.height, null);
            } else if (down) {
                sg.drawImage(BUY_DOWN, 0, 0, b.width, b.height, null);
            } else if (hover == i) {
                UiTheme.paintButton(sg, b.width, b.height, UiTheme.Kind.WOOD,
                        true, false, false, true);
            } else {
                sg.drawImage(BUY_UP, 0, 0, b.width, b.height, null);
            }
            sg.setComposite(oldComposite);

            Font bf = UiTheme.font(Font.BOLD, enabled ? 12 : 11);
            FontMetrics bfm = sg.getFontMetrics(bf);
            int baseline = (b.height - bfm.getHeight()) / 2 + bfm.getAscent();
            if (enabled) {
                UiTheme.drawOutlinedString(sg, buttonLabel(i), b.width / 2f, baseline, bf,
                        new Color(255, 246, 216), new Color(60, 32, 12), 1.8f);
            } else {
                UiTheme.drawOutlinedString(sg, buttonLabel(i), b.width / 2f, baseline, bf,
                        new Color(235, 222, 195), new Color(41, 27, 19), 1.3f);
            }
        } finally {
            sg.dispose();
        }
    }

    private void drawStatus(Graphics2D g, int i, Rectangle c, ShopService.Product p) {
        String text;
        Color color;
        if (isSoldOut(p)) {
            text = "已拥有";
            color = new Color(132, 45, 31);
        } else if (p == ShopService.Product.RAKE && runState.rakeCharges > 0) {
            text = "剩余 " + runState.rakeCharges + " / "
                    + ShopService.RAKE_CHARGES_PER_PURCHASE + " 次";
            color = new Color(125, 67, 11);
        } else if (runState.coins < p.price) {
            text = "金币不足，还差 " + ShopService.missingCoins(runState, p);
            color = new Color(169, 37, 28);
        } else if (p == ShopService.Product.RAKE) {
            text = "可补给";
            color = new Color(57, 98, 32);
        } else {
            text = "可购买";
            color = new Color(57, 98, 32);
        }
        drawCentered(g, text, c.x + c.width / 2f, c.y + 145,
                UiTheme.font(Font.BOLD, 10), color);
    }

    private String buttonLabel(int i) {
        ShopService.Product p = PRODUCTS[i];
        if (isSoldOut(p)) return "已售罄";
        if (ShopService.isOwnedOrInUse(runState, p)) return "不可重复购买";
        int missing = ShopService.missingCoins(runState, p);
        if (missing > 0) return "金币不足";
        return "购买";
    }

    private void drawSoldOutStamp(Graphics2D original, int cx, int cy) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.translate(cx, cy);
            g.rotate(-0.15);
            g.setColor(new Color(178, 30, 24, 240));
            g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawRoundRect(-48, -19, 96, 38, 7, 7);
            UiTheme.drawOutlinedString(g, "已售罄", 0, 7,
                    UiTheme.font(Font.BOLD, 20), new Color(202, 34, 27),
                    new Color(255, 237, 205, 170), 1.0f);
        } finally {
            g.dispose();
        }
    }

    private void drawBackButton(Graphics2D g) {
        Rectangle r = BACK_RECT;
        boolean hot = hover == BACK_ACTION;
        boolean down = pressed == BACK_ACTION;
        Graphics2D b = (Graphics2D) g.create();
        try {
            b.translate(r.x, r.y + (down ? 2 : 0));
            UiTheme.paintButton(b, r.width, r.height, UiTheme.Kind.WOOD, hot, down, false, true);
            UiTheme.drawButtonText(b, "返回主菜单", UiTheme.font(Font.BOLD, 16),
                    UiTheme.Kind.WOOD, r.width, r.height, true);
        } finally {
            b.dispose();
        }
    }

    private void drawCoinBank(Graphics2D g) {
        Rectangle r = COIN_BANK;
        g.drawImage(COIN_BANK_IMAGE, r.x, r.y, r.width, r.height, null);
        String text = "金币：" + runState.coins;
        Font font = UiTheme.font(Font.BOLD, 17);
        FontMetrics fm = g.getFontMetrics(font);
        int available = r.width - 60;
        if (fm.stringWidth(text) > available) {
            font = UiTheme.font(Font.BOLD, 15);
        }
        float cx = r.x + 55 + available / 2f;
        UiTheme.drawOutlinedString(g, text, cx, r.y + 30, font,
                new Color(204, 255, 118), new Color(43, 26, 12), 2.1f);
    }

    private void drawCentered(Graphics2D g, String text, float centerX, int baseline,
                              Font font, Color color) {
        Graphics2D t = (Graphics2D) g.create();
        try {
            t.setFont(font);
            t.setColor(color);
            t.drawString(text, centerX - t.getFontMetrics().stringWidth(text) / 2f, baseline);
        } finally {
            t.dispose();
        }
    }

    /** 在卡牌纸面上居中逐字换行；遇到中文标点不在行首断行。 */
    private void drawWrappedCentered(Graphics2D g, String text, float centerX, int top,
                                     int maxW, int maxBottom, Font font, Color color) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int lineH = fm.getHeight() + 2;
        int baseline = top + fm.getAscent();
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                baseline += Math.max(8, lineH / 2);
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < paragraph.length(); i++) {
                char ch = paragraph.charAt(i);
                if (fm.stringWidth(line.toString() + ch) > maxW && line.length() > 0
                        && "，。、；：！？）》】”’…,.!?;:".indexOf(ch) < 0
                        && !(isAsciiWordChar(ch)
                                && isAsciiWordChar(line.charAt(line.length() - 1)))) {
                    if (baseline > maxBottom) return;
                    drawCentered(g, line.toString(), centerX, baseline, font, color);
                    baseline += lineH;
                    line.setLength(0);
                }
                line.append(ch);
            }
            if (line.length() > 0) {
                if (baseline > maxBottom) return;
                drawCentered(g, line.toString(), centerX, baseline, font, color);
                baseline += lineH;
            }
        }
    }

    /** 让数字/英文词（如 50、1800、1-2）在换行时保持完整。 */
    private static boolean isAsciiWordChar(char ch) {
        return ch >= '0' && ch <= '9' || ch >= 'A' && ch <= 'Z'
                || ch >= 'a' && ch <= 'z' || ch == '-' || ch == '.' || ch == '+';
    }
}
