/** 寒冰菇：夜间植物；种下 1 秒后对全场造成 20 伤害，冻结 3.25 秒，之后减速 16 秒。 */
public class IceShroom extends Plant {
    private int fuseTime;

    public IceShroom(int row, int col) {
        super(row, col, "graphics/Plants/IceShroom/0.gif");
    }

    @Override protected boolean nocturnal() {
        return true;
    }

    @Override public void update(GameModel game, int elapsedMs) {
        if (isAsleep(game)) {
            setAnimation("graphics/Plants/IceShroom/IceShroomSleep.gif");
            return;
        }
        setAnimation("graphics/Plants/IceShroom/0.gif");

        fuseTime += elapsedMs;
        if (fuseTime < 1000) {
            return;
        }
        for (Enemy enemy : game.enemies) {
            if (!enemy.zombie.isDead() && game.isOnScreen(enemy.zombie)) {
                enemy.zombie.takeDamage(20);
                enemy.zombie.applyFreeze(3250);
                enemy.zombie.applySlow(16000);
            }
        }
        game.blasts.add(new Blast(x + 32, y + 32, 300, 220));
        game.playSound(SoundEffect.FREEZE);
        game.removePlant(this);
    }
}
