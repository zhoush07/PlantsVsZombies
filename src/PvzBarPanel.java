import javax.swing.*;
import java.awt.*;

/** 水平木条背景的容器，供顶部控制栏等使用。 */
public class PvzBarPanel extends JPanel {
    public PvzBarPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        UiTheme.paintWoodBar((Graphics2D) g, getWidth(), getHeight());
    }
}
