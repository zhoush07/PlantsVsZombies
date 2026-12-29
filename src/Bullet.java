import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

public class Bullet {
    public enum Kind { PEA, ICE, SPORE }
    /** GameModel.addShot 会把它注入同一场的 AudioPort。 */
    AudioPort audio = AudioPort.system();
    void attachAudio(AudioPort audio) {
        this.audio = audio == null ? AudioPort.system() : audio;
    }

    private int x;
    private final int y;
    private final Kind kind;
    private final int maxX;
    private int age;

    private static final BufferedImage PEA_NORMAL =
            Assets.iconFit("graphics/Bullets/PeaNormal/PeaNormal_0.png", 16, 16);
    private static final BufferedImage PEA_ICE =
            Assets.iconFit("graphics/Bullets/PeaIce/PeaIce_0.png", 16, 16);
    private static final GifAnimation SPORE =
            GifAnimation.load("graphics/Plants/ShroomBullet.gif");

    public Bullet(int x, int y) {
        this(x, y, Kind.PEA, GameModel.WIDTH);
    }

    public Bullet(int x, int y, boolean ice) {
        this(x, y, ice ? Kind.ICE : Kind.PEA, GameModel.WIDTH);
    }

    private Bullet(int x, int y, Kind kind, int maxX) {
        this.x = x;
        this.y = y;
        this.kind = kind;
        this.maxX = maxX;
    }

    /** 孢子子弹：range 是从出膛点算起最多飞多少像素。 */
    public static Bullet spore(int x, int y, int range) {
        return new Bullet(x, y, Kind.SPORE, x + range);
    }

    public void hit(Zombie zombie) {
        zombie.takeDamage(20);
        if (kind == Kind.ICE) zombie.applySlow();
        audio.play(SoundEffect.SPLAT);
    }

    /** 命中特效：孢子用孢子爆裂图，其他用豌豆爆裂图。 */
    public AnimationEffect hitEffect() {
        Rectangle hit = getBounds();
        if (kind == Kind.SPORE) {
            return new AnimationEffect(
                    "graphics/Plants/ShroomBulletHit.gif",
                    hit.x - 5, hit.y - 4, 26, 23);
        }
        return new AnimationEffect(
                Assets.load("graphics/Bullets/PeaNormalExplode/PeaNormalExplode_0.png"),
                hit.x, hit.y, 26, 26);
    }

    public void move() {
        x += 8;
        age += 20;
    }

    public boolean isOffScreen() {
        return x > maxX;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, 16, 16);
    }

    public void draw(Graphics g) {
        if (kind == Kind.SPORE) {
            g.drawImage(SPORE.frame(age), x - 16, y - 4, 48, 24, null);
        } else {
            g.drawImage(kind == Kind.ICE ? PEA_ICE : PEA_NORMAL, x, y, null);
        }
    }
}
