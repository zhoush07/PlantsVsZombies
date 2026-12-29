import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.image.BufferedImage;

/** 统一使用原版素材里裁出的木牌、木纹和纸面，不再自绘“仿木纹”渐变。 */
public final class UiTheme {
    public static final Color CREAM = new Color(255, 241, 199);
    public static final Color GOLD = new Color(255, 218, 104);
    public static final Color WOOD_DARK = new Color(45, 25, 12);
    public static final Color WOOD = new Color(113, 65, 31);
    public static final Color INK = new Color(48, 31, 17);
    public static final Color PAPER = new Color(252, 198, 136);
    public static final Color PAPER_LIGHT = new Color(255, 223, 162);
    public static final Color PAPER_DARK = new Color(222, 165, 102);
    public static final Color STONE_TEXT = new Color(35, 30, 39);
    public static final String DISPLAY_FONT = "华文琥珀";
    public static final String FANCY_FONT = "华文新魏";
    public static final String UI_FONT = "Microsoft YaHei";

    public enum Kind { WOOD, STONE, SEED }

    // 原版 WoodSign2 木牌原图（网上素材库的 WoodSign2_Accountless 分件，只清掉自带英文文字，
    // 外轮廓/木纹/钉子/阴影都保留原图像素）；UiLevelBar 是 AwardSelector_Back 的箭条；
    // UiPaper 是 AwardSelector_Back 的空白纸牌；UiWoodTile 是 ChooserBackground 的木纹。
    private static final BufferedImage WOOD_SIGN =
            Assets.load("graphics/Screen/UiWoodSign.png");
    private static final BufferedImage WOOD_SIGN_HOVER =
            Assets.load("graphics/Screen/UiWoodSignHover.png");
    private static final BufferedImage PAPER_IMAGE =
            Assets.load("graphics/Screen/UiPaper.png");
    private static final BufferedImage WOOD_TILE =
            Assets.load("graphics/Screen/UiWoodTile.png");
    /** 从 UiPaper 浅色纸面抠出的透明羊皮纸（不含木框底），用于对局内短提示。 */
    private static final BufferedImage PARCHMENT_TIP =
            Assets.load("graphics/Screen/UiParchmentTip.png");
    /** 原版 SeedChooser_Button：B12 普通 / B13 高亮叠加层 / B14 禁用。 */
    private static final BufferedImage SEED_BUTTON =
            Assets.load("graphics/Screen/UiSeedChooserButton.png");
    private static final BufferedImage SEED_BUTTON_GLOW =
            Assets.load("graphics/Screen/UiSeedChooserButtonGlow.png");
    private static final BufferedImage SEED_BUTTON_DISABLED =
            Assets.load("graphics/Screen/UiSeedChooserButtonDisabled.png");

    private UiTheme() { }

    public static Font font(int style, float size) {
        return new Font(UI_FONT, style, Math.round(size));
    }

    /** 统一木牌按钮底板：九切片拉伸原版 WoodSign2 木牌，普通/悬停用它的两个原版状态。 */
    public static void paintButton(Graphics2D original, int width, int height, Kind kind,
                                   boolean hover, boolean pressed, boolean selected,
                                   boolean enabled) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (kind == Kind.SEED) {
                if (pressed) g.translate(0, 1);
                g.drawImage(enabled ? SEED_BUTTON : SEED_BUTTON_DISABLED,
                        0, 0, width, height, null);
                if (enabled && hover) {
                    g.drawImage(SEED_BUTTON_GLOW, 0, 0, width, height, null);
                }
                return;
            }
            if (!enabled) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.62f));
            // A1/A2 都是 291×68、外轮廓一致的原版木牌；悬停直接切 A2，不再自绘发光/描边。
            BufferedImage sign = hover && kind == Kind.WOOD ? WOOD_SIGN_HOVER : WOOD_SIGN;
            if (height < 42) {
                // 选购/开始这类矮按钮不能硬套14px九宫格（上下角会挤掉中段），
                // 直接整张压入按钮矩形，保证 A1/A2 的完整木牌轮廓都能看到。
                g.drawImage(sign, 0, 0, width, height, null);
            } else {
                drawNineSlice(g, sign, 0, 0, width, height, 14);
            }
        } finally {
            g.dispose();
        }
    }

    public static void drawButtonText(Graphics2D original, String text, Font font,
                                      Kind kind, int width, int height, boolean enabled) {
        if (text == null || text.isEmpty()) return;
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            int tx = (width - fm.stringWidth(text)) / 2;
            if (kind == Kind.SEED) {
                int ty = (height - fm.getHeight()) / 2 + fm.getAscent() - 1;
                if (enabled) {
                    drawOutlinedString(g, text, width / 2f, ty, font,
                            new Color(255, 241, 196), new Color(52, 28, 12), 2.1f);
                } else {
                    g.setColor(new Color(215, 192, 153));
                    g.drawString(text, tx, ty);
                }
                return;
            }
            // WoodSign2 的牌面是图片 y=7..48，下面还有钉子和绳子；字要居中在牌面上，而不是整个组件高。
            int faceCenter = Math.round(height * 0.405f);
            int ty = faceCenter - fm.getHeight() / 2 + fm.getAscent() - 1;
            if (enabled) {
                drawOutlinedString(g, text, width / 2f, ty, font,
                        new Color(252, 238, 198), new Color(48, 31, 17), 2.6f);
            } else {
                g.setColor(new Color(190, 175, 147));
                g.drawString(text, tx, ty);
            }
        } finally {
            g.dispose();
        }
    }

    /** 直接铺 ChooserBackground 上的原版木纹像素（顶部控制栏、种子银行空白处）。 */
    public static void paintWoodBar(Graphics2D original, int width, int height) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setPaint(new java.awt.TexturePaint(WOOD_TILE,
                    new Rectangle(0, 0, WOOD_TILE.getWidth(), WOOD_TILE.getHeight())));
            g.fillRect(0, 0, width, height);
            g.setColor(new Color(160, 86, 42, 85));
            g.drawLine(0, 0, width, 0);
            g.setColor(new Color(52, 23, 10, 150));
            g.drawLine(0, height - 1, width, height - 1);
        } finally {
            g.dispose();
        }
    }

    /** 图鉴、暂停框共用：原版 AwardSelector 的空白木框纸牌，九切片放大。 */
    public static void paintParchment(Graphics2D original, float x, float y, float w, float h, float arc) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int ix = Math.round(x), iy = Math.round(y), iw = Math.round(w), ih = Math.round(h);
            g.setColor(new Color(0, 0, 0, 85));
            g.fillRoundRect(ix + 4, iy + 5, iw, ih, 18, 18);
            drawNineSlice(g, PAPER_IMAGE, ix, iy, iw, ih, 24);
        } finally {
            g.dispose();
        }
    }

    /** 对局内提示用纯羊皮纸：九宫格拉伸，保留原纸面的磨损圆角。 */
    public static void paintParchmentTip(Graphics2D original, int width, int height) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawNineSlice(g, PARCHMENT_TIP, 0, 0, width, height, 18);
        } finally {
            g.dispose();
        }
    }

    private static void drawNineSlice(Graphics2D g, BufferedImage img,
                                      int x, int y, int w, int h, int inset) {
        if (w <= 0 || h <= 0) return;
        int iw = img.getWidth(), ih = img.getHeight();
        int cw = Math.min(inset, iw / 2);
        int ch = Math.min(inset, ih / 2);
        if (w < cw * 2 || h < ch * 2) {
            g.drawImage(img, x, y, w, h, null);
            return;
        }
        int midW = w - cw * 2, midH = h - ch * 2;
        int srcMidW = iw - cw * 2, srcMidH = ih - ch * 2;
        g.drawImage(img, x, y, x + cw, y + ch, 0, 0, cw, ch, null);
        g.drawImage(img, x + cw, y, x + cw + midW, y + ch, cw, 0, cw + srcMidW, ch, null);
        g.drawImage(img, x + cw + midW, y, x + w, y + ch, iw - cw, 0, iw, ch, null);
        g.drawImage(img, x, y + ch, x + cw, y + ch + midH, 0, ch, cw, ch + srcMidH, null);
        g.drawImage(img, x + cw, y + ch, x + cw + midW, y + ch + midH,
                cw, ch, cw + srcMidW, ch + srcMidH, null);
        g.drawImage(img, x + cw + midW, y + ch, x + w, y + ch + midH,
                iw - cw, ch, iw, ch + srcMidH, null);
        g.drawImage(img, x, y + ch + midH, x + cw, y + h, 0, ih - ch, cw, ih, null);
        g.drawImage(img, x + cw, y + ch + midH, x + cw + midW, y + h,
                cw, ih - ch, cw + srcMidW, ih, null);
        g.drawImage(img, x + cw + midW, y + ch + midH, x + w, y + h,
                iw - cw, ih - ch, iw, ih, null);
    }

    public static void drawOutlinedString(Graphics2D original, String text, float centerX,
                                          float baseline, Font font, Color fill, Color outline,
                                          float strokeWidth) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            java.awt.font.GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), text);
            float x = centerX - (float) gv.getLogicalBounds().getWidth() / 2f;
            java.awt.Shape shape = gv.getOutline(x, baseline);
            g.setColor(outline);
            g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(shape);
            g.setColor(fill);
            g.fill(shape);
        } finally {
            g.dispose();
        }
    }

    /** 把滚动条的旧式金属样式换成暖木色，同时去掉上下小箭头。 */
    public static void styleScrollPane(JScrollPane scroll, Color viewportBackground) {
        scroll.setBorder(BorderFactory.createLineBorder(new Color(100, 54, 22), 2));
        scroll.getViewport().setBackground(viewportBackground);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(true);
        BasicScrollBarUI ui = new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = new Color(111, 62, 29);
                trackColor = new Color(226, 174, 110);
            }
            @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
                g.setColor(new Color(232, 179, 116));
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(thumbColor);
                    g2.fillRoundRect(bounds.x + 2, bounds.y + 2,
                            Math.max(1, bounds.width - 4), Math.max(1, bounds.height - 4), 7, 7);
                } finally {
                    g2.dispose();
                }
            }
            private JButton zeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }
        };
        scroll.getVerticalScrollBar().setUI(ui);
        scroll.getHorizontalScrollBar().setUI(ui);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(13, 0));
        scroll.getVerticalScrollBar().setBackground(new Color(232, 179, 116));
        scroll.getVerticalScrollBar().setUnitIncrement(18);
    }
}
