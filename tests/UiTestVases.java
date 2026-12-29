import javax.swing.*; import java.awt.*; import java.awt.event.*; import java.lang.reflect.*;
public class UiTestVases {
 static void click(Component c,int x,int y){long t=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,t,MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,t+10,0,x,y,1,false,MouseEvent.BUTTON1));}
 public static void main(String[] a)throws Exception{
  SoundManager.setMuted(false); int W=1120,H=650;
  MainMenuPanel p=new MainMenuPanel(()->{},()->{},Level.L1_5,v->{}); p.setDoubleBuffered(false); p.setSize(W,H); p.doLayout();
  double s=Math.max(W/900.0,H/600.0),ox=(W-900*s)/2,oy=(H-600*s)/2;
  Method at=MainMenuPanel.class.getDeclaredMethod("actionAt",int.class,int.class); at.setAccessible(true);
  int lx=(int)Math.round(ox+686*s),ly=(int)Math.round(oy+500*s), mx=(int)Math.round(ox+764*s),my=(int)Math.round(oy+520*s),rx=(int)Math.round(ox+831*s),ry=(int)Math.round(oy+520*s);
  System.out.println("action left/mid/right="+at.invoke(p,lx,ly)+"/"+at.invoke(p,mx,my)+"/"+at.invoke(p,rx,ry));
  if((Integer)at.invoke(p,lx,ly)!=4||(Integer)at.invoke(p,mx,my)!=-1||(Integer)at.invoke(p,rx,ry)!=5) throw new RuntimeException("hit map wrong");
  click(p,lx,ly); System.out.println("after left click muted="+SoundManager.isMuted()); if(!SoundManager.isMuted()) throw new RuntimeException("sound toggle failed");
  click(p,lx,ly); if(SoundManager.isMuted()) throw new RuntimeException("sound toggle back failed");
  System.out.println("VASE HIT TEST OK");
 }
}
