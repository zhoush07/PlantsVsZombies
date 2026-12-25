import java.awt.*;
import java.awt.image.BufferedImage;

/** 种植时用原版 GrowSoil.png 的 5 个土块做飞溅效果。 */
public class PlantingEffect implements Effect {
    private static final int DURATION = 420;
    private static final int GRAVITY = 220;
    private static final BufferedImage SOURCE =
            Assets.load("graphics/Screen/GrowSoil.png");
    private static final Rectangle[] PARTS = {
            new Rectangle(47, 2, 14, 18),
            new Rectangle(23, 0, 14, 12),
            new Rectangle(44, 17, 11, 11),
            new Rectangle(14, 12, 9, 9),
            new Rectangle(0, 21, 5, 5)
    };
    private static final int[] VX = {18, -6, 30, -32, -42};
    private static final int[] VY = {-80, -120, -55, -95, -75};

    private final int x, y;
    private int age;

    public PlantingEffect(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override public void update(int elapsedMs) {
        age += elapsedMs;
    }

    @Override public boolean isFinished() {
        return age >= DURATION;
    }

    @Override public void draw(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            float t = age / 1000f;
            float fade = Math.min(1f, Math.max(0f, (DURATION - age) / 160f));
            g.setComposite(AlphaComposite.SrcOver.derive(fade));
            for (int i = 0; i < PARTS.length; i++) {
                Rectangle r = PARTS[i];
                BufferedImage clod = SOURCE.getSubimage(r.x, r.y, r.width, r.height);
                int dx = Math.round(VX[i] * t);
                int dy = Math.round(VY[i] * t + 0.5f * GRAVITY * t * t);
                g.drawImage(clod, x + 2 + r.x + dx, y + 37 + r.y + dy, null);
            }
        } finally {
            g.dispose();
        }
    }
}
