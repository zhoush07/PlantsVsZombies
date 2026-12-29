/** 窝瓜：僵尸走到跟前时跳起来压扁它（1800 伤害），然后消失。 */
public class Squash extends Plant {
    private static final int TRIGGER_RANGE = 90;

    private int attackTime = -1;      // -1 = 还没发动

    public Squash(int row, int col) {
        super(row, col, "graphics/Plants/Squash/0.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        if (attackTime >= 0) {
            attackTime += elapsedMs;
            if (attackTime >= 700) {
                game.playSound(SoundEffect.BOOM);
                game.explode(row, x + 32, y + 32, 0, 80);
                game.removePlant(this);
            }
            return;
        }

        if (game.hasNearbyEnemy(row, x + 32, TRIGGER_RANGE)) {
            attackTime = 0;
            setAnimation("graphics/Plants/Squash/SquashAttack.gif");
            game.playSound(SoundEffect.SQUASH);
        }
    }
}