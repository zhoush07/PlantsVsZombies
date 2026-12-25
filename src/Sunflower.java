/** 向日葵：首次种植 7 秒后产生 25 阳光，之后每 24 秒一次。 */
public class Sunflower extends Plant {
    private int productionTime;
    private int interval = 7000;

    public Sunflower(int row, int col) {
        super(row, col, "graphics/Plants/SunFlower/1.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        productionTime += elapsedMs;
        if (productionTime >= interval) {
            productionTime = 0;
            interval = 24000;
            game.addSun(x + 12, y + 20);
            react();
        }
    }
}