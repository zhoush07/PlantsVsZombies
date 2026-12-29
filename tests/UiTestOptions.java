import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.lang.reflect.*;

public class UiTestOptions {
    static <T extends Component> T find(Component c, Class<T> cls) {
        if (cls.isInstance(c)) return cls.cast(c);
        if (c instanceof Container) for (Component k : ((Container)c).getComponents()) { T t=find(k,cls); if(t!=null)return t; }
        return null;
    }
    static JButton findButton(Component c, String label) {
        if (c instanceof JButton && label.equals(((JButton)c).getText())) return (JButton)c;
        if (c instanceof Container) for (Component k : ((Container)c).getComponents()) { JButton t=findButton(k,label); if(t!=null)return t; }
        return null;
    }
    static void layoutAll(Component c) { if(c instanceof Container){Container ct=(Container)c;ct.doLayout();for(Component ch:ct.getComponents())layoutAll(ch);} }
    static int px(GameOptionsPanel op, int dx) { return (int)Math.round(dx*op.getWidth()/423.0); }
    static int py(GameOptionsPanel op, int dy) { return (int)Math.round(dy*op.getHeight()/498.0); }
    static void mouse(Component c, int id, int x, int y) {
        c.dispatchEvent(new MouseEvent(c,id,System.currentTimeMillis(),MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));
    }
    public static void main(String[] args) throws Exception {
        SoundManager.setMuted(true);
        SoundManager.setMusicVolume(0.70f); SoundManager.setSfxVolume(0.65f);
        GameController gc = new GameController();
        Field lvl = GameController.class.getDeclaredField("selectedLevel"); lvl.setAccessible(true); lvl.set(gc, Level.L1_1);
        gc.startGame(new PlantType[]{PlantType.PEA, PlantType.SUNFLOWER, PlantType.REPEATER});
        gc.setDoubleBuffered(false); gc.setSize(1120,650); layoutAll(gc);
        JButton menu = findButton(gc, "\u83dc\u5355"); if(menu==null) throw new RuntimeException("no menu btn");
        menu.doClick(); layoutAll(gc);
        GameOptionsPanel op = find(gc, GameOptionsPanel.class); if(op==null) throw new RuntimeException("no options panel");
        GamePanel game = find(gc, GamePanel.class); GameOverlay ov = find(gc, GameOverlay.class);
        System.out.println("opened paused="+game.isPaused()+" overlay="+ov.isVisible()+" panel="+op.getWidth()+"x"+op.getHeight());
        mouse(op,MouseEvent.MOUSE_PRESSED,px(op,268),py(op,185)); mouse(op,MouseEvent.MOUSE_DRAGGED,px(op,268),py(op,185)); mouse(op,MouseEvent.MOUSE_RELEASED,px(op,268),py(op,185));
        mouse(op,MouseEvent.MOUSE_PRESSED,px(op,246),py(op,226)); mouse(op,MouseEvent.MOUSE_RELEASED,px(op,246),py(op,226));
        mouse(op,MouseEvent.MOUSE_PRESSED,px(op,268),py(op,267)); mouse(op,MouseEvent.MOUSE_RELEASED,px(op,268),py(op,267));
        Field speedField=GameController.class.getDeclaredField("gameSpeed"); speedField.setAccessible(true);
        System.out.println("music="+SoundManager.getMusicVolume()+" sfx="+SoundManager.getSfxVolume()+" controllerSpeed="+speedField.get(gc));
        Field gs=GamePanel.class.getDeclaredField("speed"); gs.setAccessible(true); System.out.println("gameSpeedField="+gs.get(game));
        mouse(op,MouseEvent.MOUSE_PRESSED,px(op,114),py(op,403)); mouse(op,MouseEvent.MOUSE_RELEASED,px(op,114),py(op,403));
        System.out.println("after resume paused="+game.isPaused()+" overlayVisible="+ov.isVisible());
        if(game.isPaused() || ov.isVisible()) throw new RuntimeException("resume failed");
        if(Math.abs(SoundManager.getMusicVolume()-0.51)>0.03 || Math.abs(speedField.getDouble(gc)-2.5)>0.11) throw new RuntimeException("slider failed");
        System.out.println("OPTIONS INTERACTION TEST OK");
    }
}
