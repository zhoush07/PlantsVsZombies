import java.awt.Graphics;

/** 所有短暂视觉效果共用的接口。 */
public interface Effect {
    void update(int elapsedMs);

    boolean isFinished();

    void draw(Graphics g);
}
