/** 小喷菇：免费，射程 3 格；孢子飞到 3 格就消失。夜间植物，白天睡觉。 */
public class PuffShroom extends Peashooter {
    private static final int RANGE = GameModel.CELL_W * 3;
    // 60 秒寿命是 PvZ2 特性；如果想严格按一代，删掉 LIFETIME、age 和 update 里的寿命判断。
    private static final int LIFETIME = 60000;

    private int age;

    public PuffShroom(int row, int col) {
        super(row, col, "graphics/Plants/PuffShroom/PuffShroom.gif");
    }

    @Override protected boolean nocturnal() {
        return true;
    }

    @Override public void update(GameModel game, int elapsedMs) {
        age += elapsedMs;
        if (age >= LIFETIME) {
            game.effects.add(deathEffect());
            game.removePlant(this);
            return;
        }
        if (isAsleep(game)) {
            setAnimation("graphics/Plants/PuffShroom/PuffShroomSleep.gif");
            return;
        }
        setAnimation("graphics/Plants/PuffShroom/PuffShroom.gif");
        super.update(game, elapsedMs);
    }

    @Override protected boolean canFire(GameModel game) {
        return game.hasTargetWithin(row, x + 55, RANGE);
    }

    @Override protected void fire(GameModel game) {
        react();
        game.addShot(row, Bullet.spore(x + 55, y + 15, RANGE));
    }
}
