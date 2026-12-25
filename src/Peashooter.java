/** 普通射手：每 1430 毫秒攻击一次。 */
public class Peashooter extends Plant {
    private int attackTime;
    public Peashooter(int row, int col) {
        this(row, col, "graphics/Plants/Peashooter/1.gif");
    }
    protected Peashooter(int row, int col, String path) { super(row, col, path); }

    @Override public void update(GameModel game, int elapsedMs) {
        attackTime = Math.min(1430, attackTime + elapsedMs);
        if (attackTime >= 1430 && canFire(game)) {
            fire(game);
            attackTime = 0;
        }
    }

    /** 什么时候该开火。默认只看自己这一行，三线射手会重写它。 */
    protected boolean canFire(GameModel game) {
        return game.hasTarget(row, x + 55);
    }

    protected void fire(GameModel game) {
        react();game.addShot(row, new Bullet(x + 55, y + 15));
    }
}
