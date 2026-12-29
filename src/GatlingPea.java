/** 商店专属植物：直接种在空地上（不是双发射手升级）。每轮开火四连发。 */
public class GatlingPea extends Peashooter {
    private static final int EXTRA_SHOTS = 3;
    private static final int BURST_INTERVAL = 110;

    private int shotsQueued;
    private int nextShotTime;

    public GatlingPea(int row, int col) {
        super(row, col, "graphics/Plants/GatlingPea/GatlingPea.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        if (shotsQueued > 0) {
            nextShotTime -= elapsedMs;
            while (shotsQueued > 0 && nextShotTime <= 0) {
                super.fire(game);
                shotsQueued--;
                nextShotTime += BURST_INTERVAL;
            }
        }
        super.update(game, elapsedMs);
    }

    @Override protected void fire(GameModel game) {
        super.fire(game);
        shotsQueued = EXTRA_SHOTS;
        nextShotTime = BURST_INTERVAL;
    }
}
