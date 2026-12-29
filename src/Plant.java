import java.awt.Color;
import java.awt.Graphics;

public abstract class Plant {
    public final int row, col;
    protected final int x, y;

    private GifAnimation animation;
    private long animationTime;
    private int reactionTime;

    public final void advanceAnimation(int elapsedMs) {
        animationTime += elapsedMs;
        reactionTime = Math.max(0, reactionTime - elapsedMs);
        if (wakeUpTime > 0) {
            wakeUpTime -= elapsedMs;
            if (wakeUpTime <= 0) {
                wakeUpTime = 0;
                awake = true;
            }
        }
    }
    protected final void react() { reactionTime = 160; }
    protected final void setAnimation(String path) {
        GifAnimation next = GifAnimation.load(path);
        if (next != animation) { animation = next; animationTime = 0; }
    }
    public final AnimationEffect deathEffect() {
        return new AnimationEffect(animation.frame(animationTime), x, y, 65, 65);
    }
    private boolean consumed;
    private int health;
    private final int maxHealth;
    /** 被咖啡豆唤醒后，本局白天保持清醒。 */
    private boolean awake;
    /** 唤醒动画剩余时间；期间仍按睡眠状态处理。 */
    private int wakeUpTime;
    private int wakeUpDuration;
    /** 这株植物是哪张卡种出来的，存档用。 */
    PlantType type;

    /** 默认血量：官方普通植物 300 血。 */
    protected Plant(int row, int col, String imagePath) {
        this(row, col, imagePath, 300);
    }

    /** 新写法：可以指定血量上限（例如坚果墙 4000）。 */
    protected Plant(int row, int col, String imagePath, int maxHealth) {
        this.row = row;
        this.col = col;

        x = GameModel.GRID_X + col * GameModel.CELL_W;
        y = GameModel.plantY(row);

        this.maxHealth = maxHealth;
        this.health = maxHealth;
        animation = GifAnimation.load(imagePath);
    }

    public abstract void update(GameModel game, int elapsedMs);

    public void takeDamage(int damage) {
        health = Math.max(0, health - damage);
        react();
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

    /** 当前血量百分比（100 = 满血）。坚果墙用它决定换哪张裂图。 */
    protected final int healthPercent() {
        return health * 100 / maxHealth;
    }

    /** 僵尸会不会被这株植物挡住。地刺返回 false。 */
    public boolean blocksZombies() {
        return true;
    }

    /** 蘑菇类重写为 true：夜间植物，白天睡。 */
    protected boolean nocturnal() {
        return false;
    }

    /** 咖啡豆唤醒：立即清醒（读档时也用）。 */
    public final void wakeUp() {
        awake = true;
        wakeUpTime = 0;
    }

    /** 咖啡豆开始唤醒：经过 durationMs 后才真正清醒，期间仍保持睡眠动作。 */
    public final void startWakingUp(int durationMs) {
        if (awake || wakeUpTime > 0) {
            return;
        }
        wakeUpTime = Math.max(1, durationMs);
        wakeUpDuration = wakeUpTime;
    }

    public final boolean isWakingUp() {
        return wakeUpTime > 0;
    }

    /** 是否已经被咖啡豆唤醒（存档用）。 */
    public final boolean isAwake() {
        return awake;
    }

    /** 当前是不是在睡觉（夜间植物 + 白天关卡 + 还没被咖啡豆叫醒）。 */
    public final boolean isAsleep(GameModel game) {
        return nocturnal() && !game.level.night && !awake;
    }

    public int getX() {
        return x;
    }

    public void draw(Graphics g) {
        int recoil = reactionTime * 4 / 160;
        int drawHeight = 65;
        int drawY = y;
        if (wakeUpTime > 0 && wakeUpDuration > 0) {
            float progress = 1f - wakeUpTime / (float) wakeUpDuration;
            // 原版：前 30% 时间保持原高度，之后用 0.7 秒压到 0.8 倍高，醒来瞬间弹回。
            float squash = Math.min(1f, Math.max(0f, (progress - 0.3f) / 0.7f));
            float eased = (float) (0.5 - 0.5 * Math.cos(Math.PI * squash));
            drawHeight = 65 - Math.round(13 * eased);  // 被咖啡豆压到 0.8 倍高
            drawY = y + 65 - drawHeight;
        }
        g.drawImage(animation.frame(animationTime), x - recoil, drawY, 65, drawHeight, null);

        // 受伤后才显示植物血条（现在按比例算，血量上限不再是 100）
        if (health < maxHealth) {
            g.setColor(Color.DARK_GRAY);
            g.fillRect(x + 7, y - 7, 50, 5);

            g.setColor(Color.GREEN);
            g.fillRect(x + 7, y - 7, 50 * health / maxHealth, 5);
        }
    }

    protected final void explode(
            GameModel game, int rowRange, int horizontalRange) {

        if (consumed) {
            return;
        }

        consumed = true;
        game.explode(
                row, x + 32, y + 32,
                rowRange, horizontalRange);

        game.removePlant(this);
    }
}
