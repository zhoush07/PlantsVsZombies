/** 大嘴花：吞掉一只靠近的僵尸，然后要咀嚼 42 秒才能再吞。 */
public class Chomper extends Plant {
    private static final int CHEW_MS = 42000;
    private int chewTime;

    public Chomper(int row, int col) {
        super(row, col, "graphics/Plants/Chomper/0.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        if (chewTime > 0) {
            chewTime -= elapsedMs;
            if (chewTime <= 0) {
                setAnimation("graphics/Plants/Chomper/0.gif");
            }
            return;
        }

        Zombie victim = game.enemyNear(row, x + 32, 60);
        if (victim == null) {
            return;
        }
        // 是被整只吞掉，不是受击致死；不能走 BoomDie/灰烬特效。
        victim.swallow();
        setAnimation("graphics/Plants/Chomper/ChomperDigest.gif");
        chewTime = CHEW_MS;
        game.playSound(SoundEffect.BITE);
    }
}
