/** 火爆辣椒：种下 1 秒后烧掉整行僵尸，然后自己消失。 */
public class Jalapeno extends Plant {
    private int fuseTime;

    public Jalapeno(int row, int col) {
        super(row, col, "graphics/Plants/Jalapeno/0.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        fuseTime += elapsedMs;
        if (fuseTime < 1000) {
            return;
        }
        for (Enemy enemy : game.enemies) {
            if (enemy.row == row && !enemy.zombie.isDead()
                    && game.isOnScreen(enemy.zombie)) {
                enemy.zombie.takeDamage(1800);
            }
        }
        // 沿这一行撒一串小爆炸，做出"整行着火"的感觉
        for (int i = 0; i < 5; i++) {
            game.blasts.add(new Blast(280 + i * 160, y + 40, 110, 70));
        }
        game.playSound(SoundEffect.JALAPENO);
        game.removePlant(this);
    }
}
