/** 坚果墙：4000 血，不攻击，专门挡僵尸。血越少外壳裂得越厉害。 */
public class WallNut extends Plant {
    public static final int FULL_HEALTH = 4000;

    public WallNut(int row, int col) {
        super(row, col, "graphics/Plants/WallNut/0.gif", FULL_HEALTH);
    }

    @Override public void update(GameModel game, int elapsedMs) {
        int percent = healthPercent();
        if (percent > 66) {
            setAnimation("graphics/Plants/WallNut/0.gif");
        } else if (percent > 33) {
            setAnimation("graphics/Plants/WallNut/Wallnut_cracked1.gif");
        } else {
            setAnimation("graphics/Plants/WallNut/Wallnut_cracked2.gif");
        }
    }
}
