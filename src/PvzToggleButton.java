import javax.swing.*;
import java.awt.*;

/** 开关按钮：选中状态用金色内描边。 */
public class PvzToggleButton extends JToggleButton {
    private final UiTheme.Kind kind;

    public PvzToggleButton(String text, UiTheme.Kind kind) {
        this(text, kind, 14);
    }

    public PvzToggleButton(String text, UiTheme.Kind kind, int fontSize) {
        super(text);
        this.kind = kind;
        setFont(UiTheme.font(Font.BOLD, fontSize));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFocusable(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            UiTheme.paintButton(g, getWidth(), getHeight(), kind,
                    getModel().isRollover() && isEnabled(), getModel().isPressed(),
                    isSelected(), isEnabled());
            UiTheme.drawButtonText(g, getText(), getFont(), kind,
                    getWidth(), getHeight(), isEnabled());
        } finally {
            g.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(Math.max(48, fm.stringWidth(getText()) + 28),
                Math.max(52, fm.getHeight() + 10));
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }
}
