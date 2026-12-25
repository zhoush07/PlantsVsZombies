/** 地刺：僵尸踩上来每 1 秒掉 20 血；它挡不住僵尸，也不会被吃掉，撑杆僵尸不会跳过它。 */
public class Spikeweed extends Plant {
    private int damageTime;

    public Spikeweed(int row, int col) {
        super(row, col, "graphics/Plants/Spikeweed/Spikeweed.gif");
    }

    @Override public boolean blocksZombies() {
        return false;
    }

    @Override public void update(GameModel game, int elapsedMs) {
        damageTime += elapsedMs;
        if (damageTime < 1000) {
            return;
        }
        damageTime = 0;

        for (Enemy enemy : game.enemies) {
            if (enemy.row != row || enemy.zombie.isDead()
                    || !game.isOnScreen(enemy.zombie)) {
                continue;
            }
            double center = enemy.zombie.getBounds().getCenterX();
            if (Math.abs(center - (x + 32)) <= 40) {
                enemy.zombie.takeDamage(20);
            }
        }
    }
}
