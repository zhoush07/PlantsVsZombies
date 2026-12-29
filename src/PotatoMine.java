import java.awt.Color;
import java.awt.Graphics;

/** 土豆雷：准备十五秒后，等待同一行僵尸靠近。 */
public class PotatoMine extends Plant {
    private int preparationTime;
    public PotatoMine(int row, int col) { super(row, col, "graphics/Plants/PotatoMine/0.gif"); }
    @Override public void update(GameModel game, int elapsedMs) {
        preparationTime = Math.min(15000, preparationTime + elapsedMs);
        if (preparationTime >= 15000) {
            setAnimation("graphics/Plants/PotatoMine/PotatoMine.gif");
        }
        if (preparationTime >= 15000 && game.hasNearbyEnemy(row, x + 32, 45)) {
            game.playSound(SoundEffect.POTATO);
            explode(game, 0, 65);
        }
    }
    @Override public void draw(Graphics g) {
        super.draw(g);
        g.setColor(preparationTime < 15000 ? Color.ORANGE : Color.GREEN);
        g.fillOval(x + 48, y, 10, 10);
        if (preparationTime < 15000) {
            g.setColor(new Color(90, 60, 20));
            g.fillRect(x + 5, y + 65, 55, 4);
            g.setColor(Color.ORANGE);
            g.fillRect(x + 5, y + 65, 55 * preparationTime / 15000, 4);
        }
    }
}
