/** 胆小菇：僵尸进入身边 3×3 范围时缩头；夜间植物，白天睡觉；发射孢子。 */
public class ScaredyShroom extends Peashooter {
    public ScaredyShroom(int row, int col) {
        super(row, col, "graphics/Plants/ScaredyShroom/ScaredyShroom.gif");
    }

    @Override protected boolean nocturnal() {
        return true;
    }

    private boolean zombieNearby(GameModel game) {
        for (Enemy enemy : game.enemies) {
            if (enemy.zombie.isDead()) continue;
            if (!game.isOnScreen(enemy.zombie)) continue;
            if (Math.abs(enemy.row - row) > 1) continue;
            double centerX = enemy.zombie.getBounds().getCenterX();
            int zcol = (int) Math.floor(
                    (centerX - GameModel.GRID_X) / GameModel.CELL_W);
            if (Math.abs(zcol - col) <= 1) return true;
        }
        return false;
    }

    @Override public void update(GameModel game, int elapsedMs) {
        if (isAsleep(game)) {
            setAnimation("graphics/Plants/ScaredyShroom/ScaredyShroomSleep.gif");
            return;
        }
        boolean scared = zombieNearby(game);
        setAnimation(scared
                ? "graphics/Plants/ScaredyShroom/ScaredyShroomCry.gif"
                : "graphics/Plants/ScaredyShroom/ScaredyShroom.gif");
        super.update(game, elapsedMs);
    }

    @Override protected boolean canFire(GameModel game) {
        return !zombieNearby(game) && game.hasTarget(row, x + 55);
    }

    @Override protected void fire(GameModel game) {
        react();
        game.addShot(row, Bullet.spore(
                x + 55, y + 15, GameModel.WIDTH - (x + 55)));
    }
}
