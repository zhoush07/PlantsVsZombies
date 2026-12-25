import javax.imageio.ImageIO; import javax.swing.*; import java.awt.*; import java.awt.event.*; import java.awt.image.BufferedImage; import java.io.File; import java.lang.reflect.*;
public class UiTestOptionsSound {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static <T extends Component> T find(Component c,Class<T> cls){if(cls.isInstance(c))return cls.cast(c);if(c instanceof Container)for(Component k:((Container)c).getComponents()){T t=find(k,cls);if(t!=null)return t;}return null;}
 static void layoutAll(Component c){if(c instanceof Container){Container ct=(Container)c;ct.doLayout();for(Component ch:ct.getComponents())layoutAll(ch);}}
 static int px(GameOptionsPanel op,int dx){return (int)Math.round(dx*op.getWidth()/423.0);} static int py(GameOptionsPanel op,int dy){return (int)Math.round(dy*op.getHeight()/498.0);}
 static void press(Component c,int x,int y){long t=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,t,MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,t+30,0,x,y,1,false,MouseEvent.BUTTON1));}
 static void move(Component c,int x,int y){c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_MOVED,System.currentTimeMillis(),0,x,y,0,false,MouseEvent.NOBUTTON));}
 static void save(GameController gc,String path)throws Exception{BufferedImage img=new BufferedImage(gc.getWidth(),gc.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();gc.paint(g);g.dispose();ImageIO.write(img,"png",new File(path));}
 public static void main(String[] a)throws Exception{
  SoundManager.setMusicVolume(.70f);SoundManager.setSfxVolume(.65f);SoundManager.setMuted(true);
  GameController gc=new GameController();Field lf=GameController.class.getDeclaredField("selectedLevel");lf.setAccessible(true);lf.set(gc,Level.L1_1);gc.startGame(new PlantType[]{PlantType.PEA,PlantType.SUNFLOWER});
  gc.setDoubleBuffered(false);gc.setSize(1120,650);layoutAll(gc);
  JButton menu=null;for(Component c:all(gc))if(c instanceof JButton&&((JButton)c).getText().equals("菜单"))menu=(JButton)c;
  ck(menu!=null,"menu button exists");menu.doClick();layoutAll(gc);
  GameOptionsPanel op=find(gc,GameOptionsPanel.class);GameOverlay ov=find(gc,GameOverlay.class);GamePanel game=find(gc,GamePanel.class);
  ck(op!=null&&ov.isVisible()&&game.isPaused(),"options opened from in-game menu");ck(SoundManager.isMuted(),"started muted from main-menu state");
  move(op,px(op,211),py(op,334));ck(op.getCursor().getType()==Cursor.HAND_CURSOR,"mute checkbox hover hand cursor");
  press(op,px(op,211),py(op,334));ck(!SoundManager.isMuted(),"clicking checkbox unmuted while paused");ck(game.isPaused()&&ov.isVisible(),"mute click does not resume game");ck(Math.abs(SoundManager.getMusicVolume()-.70f)<.001f&&Math.abs(SoundManager.getSfxVolume()-.65f)<.001f,"volume settings preserved by unmute");
  save(gc,a[0]+"/options_sound_on.png");
  press(op,px(op,211),py(op,334));ck(SoundManager.isMuted(),"second click mutes again");press(op,px(op,211),py(op,334));ck(!SoundManager.isMuted(),"third click unmuted again");
  press(op,px(op,114),py(op,403));ck(!game.isPaused()&&!ov.isVisible(),"resume still works after toggling mute");ck(!SoundManager.isMuted(),"unmuted state survives resuming the battle");
  menu.doClick();layoutAll(gc);op=find(gc,GameOptionsPanel.class);ck(op!=null&&!SoundManager.isMuted(),"reopened options sees live unmuted state");ck(op.getCursor()!=null,"options exists");
  System.out.println("OPTIONS SOUND TOGGLE OK: muted->unmuted->muted->unmuted; persisted through resume");System.exit(0);
 }
 static java.util.List<Component> all(Component c){java.util.List<Component> out=new java.util.ArrayList<>();out.add(c);if(c instanceof Container)for(Component k:((Container)c).getComponents())out.addAll(all(k));return out;}
}