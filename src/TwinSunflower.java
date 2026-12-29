/** 商店专属植物：直接种在空地上（不是向日葵升级）。每个周期一次产两个25阳光。 */
public class TwinSunflower extends Plant {
    private int productionTime;
    private int interval = 7000;

    public TwinSunflower(int row, int col) {
        super(row, col, "graphics/Plants/TwinSunflower/TwinSunflower1.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        productionTime += elapsedMs;
        if (productionTime >= interval) {
            productionTime = 0;
            interval = 24000;
            // 两个头各产一个太阳，一共 50 阳光。
            game.addSun(x, y + 18);
            game.addSun(x + 25, y + 32);
            react();
        }
    }
}
