/** 阳光菇：首次 7 秒后产 15；之后每 24 秒一次；120 秒后长大，每次 25。夜间植物，白天睡觉。 */
public class SunShroom extends Plant {
    private static final int GROW_TIME = 120000;
    private static final int INTERVAL = 24000;

    private int productionTime;
    private int aliveTime;
    private int wait = 7000;
    private boolean grown;

    public SunShroom(int row, int col) {
        super(row, col, "graphics/Plants/SunShroom/SunShroom.gif");
    }

    @Override protected boolean nocturnal() {
        return true;
    }

    @Override public void update(GameModel game, int elapsedMs) {
        if (isAsleep(game)) {
            setAnimation("graphics/Plants/SunShroom/SunShroomSleep.gif");
            return;
        }

        aliveTime += elapsedMs;
        if (!grown && aliveTime >= GROW_TIME) {
            grown = true;
        }
        setAnimation(grown
                ? "graphics/Plants/SunShroom/SunShroom2.gif"
                : "graphics/Plants/SunShroom/SunShroom.gif");

        productionTime += elapsedMs;
        if (productionTime >= wait) {
            productionTime = 0;
            wait = INTERVAL;
            game.addSun(x + 12, y + 20, grown ? 25 : 15);
            react();
        }
    }
}
