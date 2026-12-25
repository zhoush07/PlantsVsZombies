import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;

public class Zombie {
    /** 生成后由 GameModel 注入同一个音频端口；独立 new 的僵尸默认走系统音频。 */
    AudioPort audio = AudioPort.system();
    void attachAudio(AudioPort audio) {
        this.audio = audio == null ? AudioPort.system() : audio;
    }
    /** 僵尸本体血量（PvZ1 官方 270）。护甲打掉后剩这么多。 */
    protected static final int BODY_HEALTH = 270;
    private double x;
    private final int y;

    private final int maxHealth;
    private int health;
    private int slowTime;
    private int freezeTime;

    private int biteTime;
    private Plant target;

    private final GifAnimation walkAnimation;
    private final GifAnimation attackAnimation;
    private final GifAnimation normalWalk = GifAnimation.load("graphics/Zombies/Zombie/Zombie.gif");
    private final GifAnimation normalAttack = GifAnimation.load("graphics/Zombies/Zombie/ZombieAttack.gif");
    private long animationTime;
    private boolean attacking;
    private boolean exploded;
    private boolean eaten;
    private int hitTime;

    public AnimationEffect deathEffect() {
        String path = deathAnimationPath();
        GifAnimation death = GifAnimation.load(path);
        // 让死亡动画和行走动画用同一套"世界缩放比例"
        int dw = Math.round(drawWidth() * death.frame(0).getWidth()
                / (float) walkAnimation.frame(0).getWidth());
        int dh = Math.round(drawHeight() * death.frame(0).getHeight()
                / (float) walkAnimation.frame(0).getHeight());
        return new AnimationEffect(path,
                (int) x + drawOffsetX(), y + 110 - dh, dw, dh);
    }

    public Zombie(int x, int y) {
        this(x, y, 270, "graphics/Zombies/Zombie/0.gif");
    }

    protected Zombie(int x, int y, int health, String path) {
        this.x = x;
        this.y = y;
        this.health = health;
        this.maxHealth = health;
        String directory = path.substring(0, path.lastIndexOf('/') + 1);
        String type = directory.substring(0, directory.length() - 1);
        type = type.substring(type.lastIndexOf('/') + 1);
        walkAnimation = GifAnimation.load(directory + type + ".gif");
        attackAnimation = GifAnimation.load(directory + type + "Attack.gif");
    }

    // 有植物就停下来啃咬，没有植物就继续走
    public void update(Plant plant, int elapsedMs) {
        if (isDead()) {
            return;
        }

        hitTime = Math.max(0, hitTime - elapsedMs);

        if (freezeTime > 0) {
            freezeTime = Math.max(0, freezeTime - elapsedMs);
            return;
        }

        boolean newAttack = plant != null && !plant.isDead();
        if (newAttack != attacking) { attacking = newAttack; animationTime = 0; }
        animationTime += slowTime > 0 ? elapsedMs / 2 : elapsedMs;

        // 换了目标，重新开始计算啃咬时间
        if (plant != target) {
            target = plant;
            biteTime = 0;
        }

        if (target != null && !target.isDead()) {
            // 被减速时啃咬速度也减半
            biteTime += slowTime > 0 ? elapsedMs / 2 : elapsedMs;

            // 每隔一秒造成 100 点伤害（官方 100 伤害/秒）
            while (biteTime >= 1000 && !target.isDead()) {
                target.takeDamage(100);
                audio.play(SoundEffect.BITE);
                biteTime -= 1000;
            }
        } else {
            target = null;
            biteTime = 0;

            double speed = baseSpeed() * (slowTime > 0 ? 0.5 : 1.0);
            x -= speed * elapsedMs / 1000.0;
        }

        // 停下来啃咬时，减速时间也正常流逝
        slowTime = Math.max(0, slowTime - elapsedMs);
    }

    public void move() {
        update(null, 20);
    }

    public void applySlow() {
        applySlow(10000);
    }

    public void applySlow(int durationMs) {
        slowTime = Math.max(slowTime, durationMs);
    }

    /** 冰冻：持续时间内完全不移动、不啃咬。 */
    public void applyFreeze(int durationMs) {
        freezeTime = Math.max(freezeTime, durationMs);
    }

    /** 官方 4.7 秒/格；格子宽 65 像素。 */
    protected double baseSpeed() {
        return GameModel.CELL_W / 4.7;
    }

    /** 撑杆僵尸用：直接跳到指定位置。 */
    protected void jumpTo(double newX) {
        x = newX;
    }

    /** 有没有可以被"打掉"的护甲（决定掉血后会不会换成普通僵尸外观）。 */
    protected boolean hasArmor() {
        return maxHealth > BODY_HEALTH;
    }

    /** 画到屏幕上的尺寸。默认 85×110；画布特别大的僵尸（比如撑杆）可以重写。 */
    protected int drawWidth() {
        return 85;
    }

    protected int drawHeight() {
        return 110;
    }

    /** 画图时相对碰撞框的水平偏移，默认 0。 */
    protected int drawOffsetX() {
        return 0;
    }

    /** 取当前横坐标（撑杆跳和存档用）。 */
    public double getX() {
        return x;
    }

    /** 是不是被炸死的（决定用 BoomDie 还是普通 Die）。 */
    protected boolean isExploded() {
        return exploded;
    }

    /** 护甲被打掉后，走路用哪套动画。默认变成普通僵尸。 */
    protected GifAnimation armorLostWalk() {
        return normalWalk;
    }

    /** 护甲被打掉后，啃咬用哪套动画。默认变成普通僵尸。 */
    protected GifAnimation armorLostAttack() {
        return normalAttack;
    }

    /** 画图时用哪个动画。默认按"护甲掉没掉 / 在不在啃"选；子类可以重写。 */
    protected GifAnimation drawAnimation() {
        boolean armorLost = hasArmor() && health <= BODY_HEALTH;
        return armorLost
                ? (attacking ? armorLostAttack() : armorLostWalk())
                : (attacking ? attackAnimation : walkAnimation);
    }

    /** 画图时动画播到第几毫秒。默认就是 animationTime。 */
    protected long drawAnimationTime() {
        return animationTime;
    }

    /** 死亡动画的文件路径。默认用普通僵尸的，有自己动画的子类可以重写。 */
    protected String deathAnimationPath() {
        return exploded
                ? "graphics/Zombies/Zombie/BoomDie.gif"
                : "graphics/Zombies/Zombie/ZombieDie.gif";
    }

    public void takeDamage(int damage) {
        if (isDead()) return;
        boolean armored = hasArmor() && health > BODY_HEALTH;   // 护甲还在
        health = Math.max(0, health - damage);
        if (armored) {
            audio.play(SoundEffect.ARMOR_HIT);
        }
        hitTime = 140;
        if (isDead()) exploded = damage >= 1800;
    }

    /** 被大嘴花整只吞下：直接消失，不播放爆炸灰烬或普通死亡动画。 */
    public void swallow() {
        if (isDead()) return;
        eaten = true;
        exploded = false;
        health = 0;
    }

    public boolean isEaten() {
        return eaten;
    }

    public boolean isDead() {
        return health == 0;
    }

    public int getHealth() {
        return health;
    }

    public void setHealth(int value) {
        health = Math.max(1, Math.min(maxHealth, value));
    }

    public int getSlowTime() {
        return slowTime;
    }

    /** 僵尸身体中心越过 HOUSE_X 才算进屋。 */
    public boolean hasReachedHouse() {
        return getBounds().getCenterX() <= GameModel.HOUSE_X;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, y, 85, 110);
    }

    public void draw(Graphics g) {
        if (isDead()) return;
        GifAnimation animation = drawAnimation();
        int w = drawWidth();
        int h = drawHeight();
        // 底边始终贴着 y+110，这样脚的位置不变
        g.drawImage(animation.frame(drawAnimationTime()),
                (int) x + drawOffsetX(), y + 110 - h, w, h, null);
        if (hitTime > 0) {
            g.setColor(new Color(255, 230, 130, hitTime));
            int size = 8 + (140 - hitTime) / 10;
            g.drawOval((int)x + 20 - size/2, y + 45 - size/2, size, size);
        }

        g.setColor(Color.DARK_GRAY);
        g.fillRect((int) x + 15, y - 10, 50, 6);

        g.setColor(slowTime > 0 ? Color.CYAN : Color.RED);
        g.fillRect(
                (int) x + 15, y - 10,
                50 * health / maxHealth, 6);

    }
}
