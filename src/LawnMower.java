import java.awt.*;
import java.awt.image.BufferedImage;

/** 割草机：每行一台，停在草坪左边缘；僵尸走到最左边时启动，向右横扫本行，只能用一次。 */
public class LawnMower {
    private static final BufferedImage IMAGE =
            Assets.iconFit("graphics/Screen/car.png", 71, 57);

    private static final int SPEED = 600;      // 每秒冲多少像素
    private static final int TRIGGER_X = GameModel.GRID_X + 5;

    final int row;
    private int x;
    /** 已经启动过（这张保险用掉了）。 */
    boolean used;
    /** 已经完全开出屏幕，从场上消失。 */
    boolean gone;

    LawnMower(int row) {
        this.row = row;
        this.x = GameModel.GRID_X - 72;        // 停在草坪左边
    }

    /** 启动。已经用过的不再启动。 */
    void start(AudioPort audio) {
        if (!used) {
            used = true;
            audio.play(SoundEffect.LAWNMOWER);
        }
    }

    void start() {
        start(AudioPort.system());
    }

    int getX() {
        return x;
    }

    void restore(boolean used, boolean gone, int x) {
        this.used = used;
        this.gone = gone;
        this.x = x;
    }

    /** 正在场上冲（还没冲出屏幕）。 */
    boolean isRunning() {
        return used && !gone;
    }

    /** 这一行的僵尸是不是已经走到该启动的位置了。 */
    static boolean reachedTrigger(double zombieX) {
        return zombieX < TRIGGER_X;
    }

    void update(GameModel game, int elapsedMs) {
        if (!used || gone) {
            return;
        }

        x += SPEED * elapsedMs / 1000;

        // 撞到这一行的僵尸就碾死
        Rectangle bounds = getBounds();
        for (Enemy enemy : game.enemies) {
            if (enemy.row == row && !enemy.zombie.isDead()
                    && bounds.intersects(enemy.zombie.getBounds())) {
                enemy.zombie.takeDamage(1800);
            }
        }

        if (x > GameModel.WIDTH) {
            gone = true;
        }
    }

    Rectangle getBounds() {
        return new Rectangle(x, GameModel.plantY(row) + 12, 71, 57);
    }

    void draw(Graphics g) {
        if (gone) {
            return;
        }
        g.drawImage(IMAGE, x, GameModel.plantY(row) + 12, null);
    }
}
