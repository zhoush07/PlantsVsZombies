import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 原版 PvZ Almanac 风格的图鉴：
 * 左侧种子包卡片网格，右侧 PlantCard/ZombieCard 动态预览与说明，底部原版索引/翻页/关闭按钮。
 * 全部底板和按钮来自已有素材库，面板文字和鼠标交互在 1120×650 设计坐标里完成。
 */
public class EncyclopediaPanel extends JPanel {
    private static final int W = 1120, H = 650;
    private static final int PLANTS = 0, ZOMBIES = 1, INDEX = 2;

    private static final int NONE = -1;
    private static final int ACT_INDEX = 0, ACT_PREV = 1, ACT_NEXT = 2, ACT_CLOSE = 3;
    private static final int ACT_PLANT = 4, ACT_ZOMBIE = 5;

    private static final Rectangle[] BUTTONS = {
            new Rectangle(45, 613, 230, 29),
            new Rectangle(321, 613, 186, 29),
            new Rectangle(606, 613, 186, 29),
            new Rectangle(946, 613, 125, 29)
    };
    private static final String[] BUTTON_LABELS = {"图鉴索引", "上一页", "下一页", "关闭"};

    private static final int DETAIL_X = 642, DETAIL_Y = 92, DETAIL_W = 454, DETAIL_H = 520;
    private static final Rectangle PLANT_INDEX = new Rectangle(38, 187, 510, 274);
    private static final Rectangle ZOMBIE_INDEX = new Rectangle(566, 184, 516, 277);

    private static final BufferedImage PLANT_BACK = Assets.load("graphics/Screen/Almanac_PlantBack.jpg");
    private static final BufferedImage ZOMBIE_BACK = Assets.load("graphics/Screen/Almanac_ZombieBack.jpg");
    private static final BufferedImage INDEX_BACK = Assets.load("graphics/Screen/Almanac_IndexBack.jpg");
    private static final BufferedImage PLANT_CARD = Assets.load("graphics/Screen/Almanac_PlantCard.png");
    private static final BufferedImage ZOMBIE_CARD = Assets.load("graphics/Screen/Almanac_ZombieCard.png");
    private static final BufferedImage GROUND_DAY = Assets.load("graphics/Screen/Almanac_GroundDay.jpg");
    private static final BufferedImage INDEX_BUTTON = Assets.load("graphics/Screen/Almanac_IndexButton.png");
    private static final BufferedImage INDEX_BUTTON_HI = Assets.load("graphics/Screen/Almanac_IndexButtonHighlight.png");
    private static final BufferedImage NEXT_BUTTON = Assets.load("graphics/Screen/Almanac_NextButton.png");
    private static final BufferedImage NEXT_BUTTON_HI = Assets.load("graphics/Screen/Almanac_NextButtonHighlight.png");
    private static final BufferedImage CLOSE_BUTTON = Assets.load("graphics/Screen/Almanac_CloseButton.png");
    private static final BufferedImage CLOSE_BUTTON_HI = Assets.load("graphics/Screen/Almanac_CloseButtonHighlight.png");
    private static final BufferedImage ZOMBIE_WINDOW = Assets.load("graphics/Screen/Almanac_ZombieWindow.png");

    private static final Rectangle[] PLANT_RECTS = makePlantRects();
    private static final Rectangle[] ZOMBIE_RECTS = makeZombieRects();

    private record Entry(String name, String image, String cardImage, String description, boolean zombie) { }

    private final List<Entry> plants = new ArrayList<>();
    private final List<Entry> zombies = new ArrayList<>();

    private int page = PLANTS;
    private int selectedPlant = 0;
    private int selectedZombie = 0;
    private int hover = NONE;
    private int pressed = NONE;
    private int hoverCard = NONE;

    private final Runnable back;

    public EncyclopediaPanel(Runnable back) {
        this.back = back;
        setPreferredSize(new Dimension(W, H));
        setOpaque(true);
        buildEntries();

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                updateHover(e);
            }
            @Override public void mouseExited(MouseEvent e) {
                hover = pressed = hoverCard = NONE;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }
            @Override public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                double x = toX(e), y = toY(e);
                int a = actionAt(x, y);
                if (a != NONE) {
                    pressed = a;
                    repaint();
                    return;
                }
                int c = cardAt(x, y);
                if (c != NONE) {
                    pressed = -10 - c;
                    repaint();
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                double x = toX(e), y = toY(e);
                int a = actionAt(x, y);
                if (a != NONE && pressed == a) {
                    pressed = NONE;
                    perform(a);
                } else if (pressed <= -10) {
                    int c = -10 - pressed;
                    pressed = NONE;
                    if (cardAt(x, y) == c) chooseCard(c);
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

    private static Rectangle[] makePlantRects() {
        // 原版 Almanac_PlantBack 的 8 列卡槽：x = 26 + 52*col，y = 92 + 78*row（800×600 坐标）。
        Rectangle[] r = new Rectangle[PlantType.values().length];
        for (int i = 0; i < r.length; i++) {
            int col = i % 8, row = i / 8;
            int cx = (int) Math.round((51 + 52 * col) * 1.4);
            int cy = (int) Math.round((127 + 78 * row) * (650.0 / 600.0));
            r[i] = new Rectangle(cx - 30, cy - 42, 60, 83);
        }
        return r;
    }

    private static Rectangle[] makeZombieRects() {
        // 原版 GetZombiePosition：x = 22 + 85*col，y = 86 + 80*row；窗口 76×76。
        Rectangle[] r = new Rectangle[7];
        for (int i = 0; i < r.length; i++) {
            int col = i % 5, row = i / 5;
            int cx = (int) Math.round((22 + 38 + 85 * col) * 1.4);
            int cy = (int) Math.round((86 + 38 + 80 * row) * (650.0 / 600.0));
            r[i] = new Rectangle(cx - 40, cy - 40, 80, 80);
        }
        return r;
    }

    private void buildEntries() {
        String[] folders = {"Peashooter", "SunFlower", "Repeater", "SnowPea", "CherryBomb", "PotatoMine",
                "WallNut", "Jalapeno", "IceShroom", "Threepeater", "Spikeweed", "Chomper",
                "Squash", "SunShroom", "PuffShroom", "ScaredyShroom", "CoffeeBean",
                "TwinSunflower", "GatlingPea"};
        String[] behaviors = {
                "普通豌豆每颗伤害20；每1.43秒攻击一次，只攻击本行前方目标。",
                "首次种植7秒后产生25阳光，之后每24秒产生一个。不会攻击。",
                "每1.43秒进行一轮攻击；两颗豌豆间隔0.16秒，每颗伤害20。",
                "每1.43秒发射寒冰豌豆，伤害20。命中后移动和啃咬速度减半10秒，重复命中刷新时间。",
                "种下1秒后爆炸，对附近本行及上下相邻行造成1800伤害，随后消失。",
                "准备15秒后就绪。同一行僵尸靠近时触发，造成1800范围伤害，随后消失；准备期间可以被吃掉。",
                "生命值4000，不攻击。专门挡僵尸；血量降到2/3和1/3时外壳会裂开。",
                "种下1秒后烧掉整行所有僵尸，造成1800伤害，随后消失。",
                "种下1秒后对全场僵尸造成20伤害并冻结3.25秒，随后减速16秒，然后消失。夜间植物，白天睡觉。",
                "三条线任意一条有僵尸时开火；每1.43秒朝本行和上下相邻行各发一颗豌豆，每颗20伤害。",
                "僵尸踩在上面每1秒受到20伤害。它挡不住僵尸，也不会被吃掉；撑杆僵尸不会跳过它。",
                "吞掉一只靠近的僵尸（2400伤害），然后要咀嚼42秒才能再吞。",
                "僵尸走到跟前时跳起来压扁它（1800伤害），然后消失。",
                "首次种植7秒后产生15阳光，之后每24秒一次；2分钟后长大，每次25阳光。夜间植物，白天睡觉。",
                "免费，射程 3 格；孢子飞满 3 格（195 像素）就消失。每1.43秒发射一颗孢子，20伤害；60秒后消失。夜间植物，白天睡觉。",
                "每1.43秒发射一颗孢子，20伤害；僵尸进入身边 3×3 范围时缩头停止攻击。夜间植物，白天睡觉。",
                "一次性植物：只能种在睡着的蘑菇上，把它唤醒后自己消失；不能种在空地上。",
                "商店专属：金币买断后在选卡界面作为新卡出现，直接种在空地上。首次7秒、之后每24秒同时产生2个25阳光。",
                "商店专属：金币买断后在选卡界面作为新卡出现，直接种在空地上。每1.43秒一轮，每轮连发4颗豌豆，每颗20伤害。"
        };
        PlantType[] types = PlantType.values();
        for (int i = 0; i < types.length; i++) {
            PlantType t = types[i];
            String body = "阳光费用：" + t.cost + "　　卡片冷却：" + (t.cooldown / 1000.0) + " 秒\n"
                    + (t == PlantType.COFFEEBEAN ? "一次性使用\n\n" : "生命值：300\n\n")
                    + behaviors[i];
            plants.add(new Entry(t.displayName, "graphics/Plants/" + folders[i] + "/0.gif",
                    "graphics/Cards/card_" + t.cardImage + ".png", body, false));
        }
        zombie("普通僵尸", "Zombie", 270, 13.8, "没有额外防护，需要14颗普通豌豆才能消灭。");
        zombie("路障僵尸", "ConeheadZombie", 640, 13.8, "需要32颗普通豌豆才能消灭。剩余270血时路障消失，变成普通僵尸外观。");
        zombie("铁桶僵尸", "BucketheadZombie", 1370, 13.8, "需要69颗普通豌豆才能消灭。剩余270血时铁桶消失，变成普通僵尸外观。");
        zombie("旗帜僵尸", "FlagZombie", 270, 17.6, "走得比普通僵尸快，举着旗子。需要14颗普通豌豆。");
        zombie("橄榄球僵尸", "FootballZombie", 1670, 26.0, "生命值1670，跑得更快，需要84颗普通豌豆。");
        zombie("铁门僵尸", "ScreenDoorZombie", 1370, 13.8, "带着铁门，生命值1370；剩余270血时铁门消失，变成普通僵尸外观。");
        zombie("撑杆僵尸", "PoleVaultingZombie", 500, 26.0, "生命值500，会撑杆跳过遇到的第一株植物；跳过之后速度降到每秒13.8像素，再遇到植物就正常啃咬。");
    }

    private void zombie(String name, String folder, int health, double speed, String special) {
        String body = "生命值：" + health + "\n移动速度：每秒" + speed + "像素（游戏内部坐标）"
                + "\n啃咬：每秒100点伤害\n\n" + special
                + "\n\n遇到本行植物会停下啃咬；植物消失后继续移动。";
        zombies.add(new Entry(name, "graphics/Zombies/" + folder + "/0.gif", "", body, true));
    }

    private double xScale() { return getWidth() / (double) W; }
    private double yScale() { return getHeight() / (double) H; }
    private double toX(MouseEvent e) { return e.getX() / xScale(); }
    private double toY(MouseEvent e) { return e.getY() / yScale(); }

    private int cardAt(double x, double y) {
        Rectangle[] rects = page == PLANTS ? PLANT_RECTS : page == ZOMBIES ? ZOMBIE_RECTS : null;
        if (rects == null) return NONE;
        int count = page == PLANTS ? plants.size() : zombies.size();
        for (int i = 0; i < count; i++) {
            if (rects[i].contains(x, y)) return i;
        }
        return NONE;
    }

    private boolean actionEnabled(int a) {
        if (a == ACT_INDEX) return page != INDEX;
        if (a == ACT_PREV) return page == ZOMBIES || page == INDEX;
        if (a == ACT_NEXT) return page == PLANTS || page == INDEX;
        if (a == ACT_PLANT) return page == INDEX;
        if (a == ACT_ZOMBIE) return page == INDEX;
        return true;
    }

    private int actionAt(double x, double y) {
        if (page == INDEX) {
            if (PLANT_INDEX.contains(x, y)) return ACT_PLANT;
            if (ZOMBIE_INDEX.contains(x, y)) return ACT_ZOMBIE;
        }
        int[] actions = {ACT_INDEX, ACT_PREV, ACT_NEXT, ACT_CLOSE};
        for (int i = 0; i < BUTTONS.length; i++) {
            if (BUTTONS[i].contains(x, y)) {
                return actionEnabled(actions[i]) ? actions[i] : NONE;
            }
        }
        return NONE;
    }

    private void updateHover(MouseEvent e) {
        double x = toX(e), y = toY(e);
        int a = actionAt(x, y);
        int c = a == NONE ? cardAt(x, y) : NONE;
        if (a != hover || c != hoverCard) {
            hover = a;
            hoverCard = c;
            setCursor(a != NONE || c != NONE ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            repaint();
        }
    }

    private void chooseCard(int i) {
        int before = page == PLANTS ? selectedPlant : selectedZombie;
        if (page == PLANTS) selectedPlant = i;
        else if (page == ZOMBIES) selectedZombie = i;
        if (before != i) SoundManager.play(SoundEffect.CLICK);
        repaint();
    }

    private void perform(int action) {
        SoundManager.play(SoundEffect.CLICK);
        if (action == ACT_CLOSE) {
            back.run();
            return;
        }
        if (action == ACT_INDEX) page = INDEX;
        else if (action == ACT_PLANT) page = PLANTS;
        else if (action == ACT_ZOMBIE) page = ZOMBIES;
        else if (action == ACT_PREV) page = (page == INDEX) ? PLANTS : (page == ZOMBIES ? PLANTS : page);
        else if (action == ACT_NEXT) page = (page == INDEX) ? ZOMBIES : (page == PLANTS ? ZOMBIES : page);
        hover = hoverCard = NONE;
        pressed = NONE;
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

            if (page == PLANTS) drawPlants(g);
            else if (page == ZOMBIES) drawZombies(g);
            else drawIndex(g);

            drawButtons(g);
        } finally {
            g.dispose();
        }
    }

    private void drawTitle(Graphics2D g, String title) {
        Font font = new Font(UiTheme.FANCY_FONT, Font.BOLD, 28);
        UiTheme.drawOutlinedString(g, title, W / 2f, 50f, font,
                new Color(242, 201, 91), new Color(55, 33, 15), 2.6f);
    }

    private void drawPlants(Graphics2D g) {
        g.drawImage(PLANT_BACK, 0, 0, W, H, null);
        drawTitle(g, "图鉴——植物");
        for (int i = 0; i < plants.size(); i++) drawPlantCard(g, i);
        Entry e = plants.get(selectedPlant);
        drawPreview(g, e, false);
        drawDetailText(g, e, false);
    }

    private void drawZombies(Graphics2D g) {
        g.drawImage(ZOMBIE_BACK, 0, 0, W, H, null);
        drawTitle(g, "图鉴——僵尸");
        for (int i = 0; i < zombies.size(); i++) drawZombieCard(g, i);
        Entry e = zombies.get(selectedZombie);
        drawPreview(g, e, true);
        drawDetailText(g, e, true);
    }

    private void drawPlantCard(Graphics2D g, int i) {
        Rectangle r = PLANT_RECTS[i];
        BufferedImage card = Assets.load(plants.get(i).cardImage());
        g.drawImage(card, r.x, r.y, r.width, r.height, null);
        drawCardHighlight(g, r, i == selectedPlant, i == hoverCard);
    }

    private void drawZombieCard(Graphics2D g, int i) {
        Rectangle r = ZOMBIE_RECTS[i];
        g.drawImage(ZOMBIE_WINDOW, r.x, r.y, r.width, r.height, null);
        BufferedImage sprite = Assets.load(zombies.get(i).image());
        Assets.drawFit(g, sprite, r.x + 6, r.y + 5, r.width - 12, r.height - 10);
        drawCardHighlight(g, r, i == selectedZombie, i == hoverCard);
    }

    private void drawCardHighlight(Graphics2D g, Rectangle r, boolean selected, boolean hovered) {
        if (!selected && !hovered) return;
        Graphics2D h = (Graphics2D) g.create();
        try {
            h.setColor(selected ? new Color(255, 235, 120, 220) : new Color(255, 250, 210, 150));
            h.setStroke(new BasicStroke(selected ? 2.4f : 1.6f));
            h.drawRoundRect(r.x - 2, r.y - 2, r.width + 3, r.height + 3, 8, 8);
        } finally {
            h.dispose();
        }
    }

    /** 先画原版 GroundDay 再画生物，最后盖原版透明 PlantCard/ZombieCard。 */
    private void drawPreview(Graphics2D g, Entry e, boolean zombie) {
        int gx = (int) Math.round(521 * 1.4);
        int gy = (int) Math.round(107 * (650.0 / 600.0));
        g.drawImage(GROUND_DAY, gx, gy, 280, 217, null);

        int ix, iy, iw, ih;
        if (zombie) {
            ix = DETAIL_X + (int) Math.round(71 * DETAIL_W / 324.0);
            iy = DETAIL_Y + (int) Math.round(57 * DETAIL_H / 497.0);
            iw = (int) Math.round(185 * DETAIL_W / 324.0);
            ih = (int) Math.round(174 * DETAIL_H / 497.0);
        } else {
            ix = DETAIL_X + (int) Math.round(70 * DETAIL_W / 324.0);
            iy = DETAIL_Y + (int) Math.round(31 * DETAIL_H / 484.0);
            iw = (int) Math.round(182 * DETAIL_W / 324.0);
            ih = (int) Math.round(134 * DETAIL_H / 484.0);
        }

        BufferedImage sprite = Assets.load(e.image());
        int padX = zombie ? 5 : 10;
        int padTop = zombie ? 8 : 8;
        Assets.drawFit(g, sprite, ix + padX, iy + padTop,
                iw - padX * 2, ih - padTop - 3);
        g.drawImage(zombie ? ZOMBIE_CARD : PLANT_CARD, DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H, null);
    }

    private void drawDetailText(Graphics2D g, Entry e, boolean zombie) {
        int nameBaseline = zombie ? DETAIL_Y + 300 : DETAIL_Y + 222;
        Font nameFont = new Font(UiTheme.FANCY_FONT, Font.BOLD, 25);
        UiTheme.drawOutlinedString(g, e.name(), DETAIL_X + DETAIL_W / 2f, nameBaseline, nameFont,
                zombie ? new Color(200, 255, 238) : new Color(255, 225, 123),
                new Color(58, 34, 24), 2.2f);

        int tx = DETAIL_X + 34;
        int ty = zombie ? DETAIL_Y + 320 : DETAIL_Y + 246;
        // 原版 PlantCard 纸面在 x=21..291/324；留出右边距，正文不要贴到卡片描边上。
        int tw = DETAIL_W - 84;
        int th = zombie ? DETAIL_Y + 510 : DETAIL_Y + 510;
        drawWrapped(g, e.description(), tx, ty, tw, th,
                UiTheme.font(Font.PLAIN, 14.5f), new Color(42, 42, 64));
    }

    /** 按字体真实宽度逐字换行；遇到空行保留段间距。 */
    private void drawWrapped(Graphics2D g, String text, int x, int top, int maxW, int maxBottom,
                             Font font, Color color) {
        Graphics2D t = (Graphics2D) g.create();
        try {
            t.setFont(font);
            FontMetrics fm = t.getFontMetrics();
            t.setColor(color);
            int lineH = fm.getHeight() + 4;
            int baseline = top + fm.getAscent();
            for (String paragraph : text.split("\n", -1)) {
                if (paragraph.isEmpty()) {
                    baseline += Math.max(10, lineH / 2);
                    continue;
                }
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < paragraph.length(); i++) {
                    char ch = paragraph.charAt(i);
                    if (fm.stringWidth(line.toString() + ch) > maxW && line.length() > 0
                            && !isClosingPunctuation(ch)) {
                        if (baseline > maxBottom) return;
                        t.drawString(line.toString(), x, baseline);
                        baseline += lineH;
                        line.setLength(0);
                    }
                    line.append(ch);
                }
                if (line.length() > 0) {
                    if (baseline > maxBottom) return;
                    t.drawString(line.toString(), x, baseline);
                    baseline += lineH;
                }
            }
        } finally {
            t.dispose();
        }
    }

    private static boolean isClosingPunctuation(char ch) {
        return "，。、；：！？）》】”’…,.!?;:".indexOf(ch) >= 0;
    }

    private void drawIndex(Graphics2D g) {
        g.drawImage(INDEX_BACK, 0, 0, W, H, null);
        drawTitle(g, "图鉴索引");
        drawIndexChoice(g, PLANT_INDEX, "植物图鉴", true, ACT_PLANT);
        drawIndexChoice(g, ZOMBIE_INDEX, "僵尸图鉴", false, ACT_ZOMBIE);
    }

    private void drawIndexChoice(Graphics2D g, Rectangle r, String text, boolean isPlant, int action) {
        BufferedImage sample = Assets.load(isPlant ? plants.get(0).image() : zombies.get(0).image());
        if (hover == action || pressed == action) {
            g.setColor(new Color(255, 245, 180, 34));
            g.fillRoundRect(r.x + 12, r.y + 12, r.width - 24, r.height - 24, 18, 18);
        }
        if (isPlant) {
            Assets.drawFit(g, sample, r.x + 90, r.y + 24, r.width - 180, 180);
        } else {
            Assets.drawFit(g, sample, r.x + 85, r.y + 12, r.width - 170, 190);
        }
        Font font = new Font(UiTheme.FANCY_FONT, Font.BOLD, 34);
        UiTheme.drawOutlinedString(g, text, r.x + r.width / 2f, r.y + r.height - 35, font,
                isPlant ? new Color(255, 225, 145) : new Color(218, 233, 255),
                new Color(40, 27, 23), 2.8f);
    }

    private void drawButtons(Graphics2D g) {
        for (int i = 0; i < BUTTONS.length; i++) {
            int action = i;
            Rectangle r = BUTTONS[i];
            boolean enabled = actionEnabled(action);
            boolean hot = hover == action || pressed == action;
            BufferedImage img;
            if (action == ACT_CLOSE) img = hot ? CLOSE_BUTTON_HI : CLOSE_BUTTON;
            else if (action == ACT_NEXT) img = hot ? NEXT_BUTTON_HI : NEXT_BUTTON;
            else img = hot ? INDEX_BUTTON_HI : INDEX_BUTTON;

            if (!enabled) {
                Composite old = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.42f));
                g.drawImage(img, r.x, r.y, r.width, r.height, null);
                g.setComposite(old);
            } else {
                g.drawImage(img, r.x, r.y, r.width, r.height, null);
            }

            Font font = UiTheme.font(Font.BOLD, 14.5f);
            FontMetrics fm = g.getFontMetrics(font);
            int baseline = r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent() - 1;
            float cx = action == ACT_CLOSE ? r.x + r.width * 0.40f : r.x + r.width / 2f;
            Color fill = !enabled ? new Color(120, 105, 86, 150) : new Color(44, 37, 72);
            UiTheme.drawOutlinedString(g, BUTTON_LABELS[i], cx, baseline, font,
                    fill, new Color(255, 243, 204, 120), 0.8f);
        }
    }
}
