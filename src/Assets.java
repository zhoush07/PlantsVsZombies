import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 图片只加载一次，并保留透明背景。 */
public final class Assets {
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private Assets() {}
    public static BufferedImage load(String path) {
        return CACHE.computeIfAbsent(path, key -> {
            try {
                BufferedImage image = ImageIO.read(new File(key));
                if (image == null) throw new IOException("图片格式无法读取");
                return image;
            } catch (IOException e) {
                throw new IllegalStateException("加载图片失败：" + new File(key).getAbsolutePath(), e);
            }
        });
    }
    /** 等比放大到铺满整个矩形，多出来的部分裁掉（用来画背景图）。 */
    public static void drawCover(Graphics g0, BufferedImage image, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
            int dw = (int) Math.round(image.getWidth() * scale);
            int dh = (int) Math.round(image.getHeight() * scale);
            g.drawImage(image, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
        } finally {
            g.dispose();
        }
    }

    /** 等比缩小到能塞进矩形，四周留空（用来画图标）。 */
    public static void drawFit(Graphics g0, BufferedImage image, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.min(w / (double) image.getWidth(), h / (double) image.getHeight());
            int dw = (int) Math.round(image.getWidth() * scale);
            int dh = (int) Math.round(image.getHeight() * scale);
            g.drawImage(image, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
        } finally {
            g.dispose();
        }
    }

    /** 生成一张新图片：把路径指向的图等比塞进 w×h（当按钮图标用）。 */
    public static BufferedImage iconFit(String path, int w, int h) {
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        try {
            drawFit(g, load(path), 0, 0, w, h);
        } finally {
            g.dispose();
        }
        return result;
    }

    /** 生成一张新图片：按指定宽度等比缩放（当 JLabel 的大图用）。 */
    public static BufferedImage scaledToWidth(String path, int width) {
        BufferedImage source = load(path);
        int height = (int) Math.round(source.getHeight() * (width / (double) source.getWidth()));
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return result;
    }

    /** 把接近纯白的像素变成透明。用于那些白底不透明的素材。 */
    public static BufferedImage removeWhite(String path) {
        BufferedImage source = load(path);
        int w = source.getWidth(), h = source.getHeight();
        int[] pixels = source.getRGB(0, 0, w, h, null, 0, w);

        for (int i = 0; i < pixels.length; i++) {
            int argb = pixels[i];
            int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
            int min = Math.min(r, Math.min(g, b));
            int alpha;
            if (min >= 246) {
                alpha = 0;                      // 纯白 → 全透明
            } else if (min <= 205) {
                alpha = 255;                    // 有颜色 → 完全不透明
            } else {
                alpha = (246 - min) * 255 / 41; // 中间 → 半透明过渡，边缘不会锯齿
            }
            pixels[i] = (alpha << 24) | (argb & 0x00FFFFFF);
        }

        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, w, h, pixels, 0, w);
        return result;
    }
}
