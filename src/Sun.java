import java.awt.*;
public class Sun {
    final int x;
    final int y;
    final int value;
    int age;

    // 原版会转的太阳图。全项目只解码一次，所有阳光共用。
    private static final GifAnimation ANIMATION =
            GifAnimation.load("graphics/Screen/Sun.gif");

    Sun(int x, int y) {
        this(x, y, 25);
    }

    Sun(int x, int y, int value) {
        this.x = x;
        this.y = y;
        this.value = value;
    }

    private int bob() { return (int)(Math.sin(age / 300.0) * 4); }
    boolean contains(int mouseX, int mouseY) {
        int dx = mouseX - (x + 22);
        int dy = mouseY - (y + 22 + bob());
        return dx * dx + dy * dy <= 22 * 22;
    }

    void draw(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            // 画成 50×50，中心对准原来 44×44 的点击判定范围
            g.drawImage(ANIMATION.frame(age), x - 3, y + bob() - 3, 50, 50, null);
        } finally {
            g.dispose();
        }
    }
}