import javax.swing.*;
import java.awt.*;

/** 木纹/石板风格按钮。 */
public class PvzButton extends JButton {
    private final UiTheme.Kind kind;

    public PvzButton(String text, UiTheme.Kind kind) {
        this(text, kind, 14);
    }

    public PvzButton(String text, UiTheme.Kind kind, int fontSize) {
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

    public UiTheme.Kind kind() { return kind; }

    @Override
    protected void paintComponent(Graphics original) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            UiTheme.paintButton(g, getWidth(), getHeight(), kind,
                    getModel().isRollover() && isEnabled(), getModel().isPressed(),
                    false, isEnabled());
            UiTheme.drawButtonText(g, getText(), getFont(), kind,
                    getWidth(), getHeight(), isEnabled());
        } finally {
            g.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int pad = kind == UiTheme.Kind.SEED ? 42 : 28;
        int minW = kind == UiTheme.Kind.SEED ? 82 : 48;
        int minH = kind == UiTheme.Kind.SEED ? 46 : 52;
        return new Dimension(Math.max(minW, fm.stringWidth(getText()) + pad),
                Math.max(minH, fm.getHeight() + 10));
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }
}
