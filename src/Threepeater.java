/** 三线射手：三条线任意一条有僵尸时开火，一次朝本行和上下相邻行各发一颗豌豆。 */
public class Threepeater extends Peashooter {
    public Threepeater(int row, int col) {
        super(row, col, "graphics/Plants/Threepeater/Threepeater.gif");
    }

    @Override protected boolean canFire(GameModel game) {
        for (int r = Math.max(0, row - 1);
             r <= Math.min(GameModel.ROWS - 1, row + 1); r++) {
            if (game.hasTarget(r, x + 55)) return true;
        }
        return false;
    }

    @Override protected void fire(GameModel game) {
        react();
        for (int r = Math.max(0, row - 1); r <= Math.min(GameModel.ROWS - 1, row + 1); r++) {
            game.addShot(r, new Bullet(x + 55, GameModel.plantY(r) + 15));
        }
    }
}
