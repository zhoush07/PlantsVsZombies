import java.awt.*;
public class Enemy {
    final int row;
    final Zombie zombie;
    /** 是否已经进入玩家实际可见的屏幕区域（缩放/裁切后的视口）。 */
    boolean appeared;

        Enemy(int row, Zombie zombie) {
            this.row = row;
            this.zombie = zombie;
        }
    }
