import javax.swing.*; import java.awt.*; import java.awt.event.*; import java.lang.reflect.*; import java.nio.file.*; import java.nio.charset.StandardCharsets;
public class SurvivalMenuGeometryTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static Object st(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f.get(null);}
 static Rectangle rect(String n)throws Exception{return (Rectangle)st(MainMenuPanel.class,n);}
 static void layoutAll(Component c){if(c instanceof Container){Container ct=(Container)c;ct.doLayout();for(Component k:ct.getComponents())layoutAll(k);}}
 static MainMenuPanel find(Component c){if(c instanceof MainMenuPanel)return (MainMenuPanel)c;if(c instanceof Container)for(Component k:((Container)c).getComponents()){MainMenuPanel m=find(k);if(m!=null)return m;}return null;}
 static int[] screen(MainMenuPanel m,double dx,double dy){double s=Math.max(m.getWidth()/900.0,m.getHeight()/600.0);double ox=(m.getWidth()-900*s)/2.0,oy=(m.getHeight()-600*s)/2.0;return new int[]{(int)Math.round(ox+dx*s),(int)Math.round(oy+dy*s)};}
 static void mouse(Component c,int x,int y){long n=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,n,InputEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,n+20,0,x,y,1,false,MouseEvent.BUTTON1));}
 public static void main(String[] a)throws Exception{
  Path pf=Paths.get("progress.txt"); String orig=Files.exists(pf)?Files.readString(pf):null; SoundManager.setMuted(true);
  try { Files.writeString(pf,"unlocked=L1_3\n",StandardCharsets.UTF_8); GameController gc=new GameController(); gc.setSize(1120,650); layoutAll(gc); MainMenuPanel m=find(gc); ck(m!=null,"menu found");
   Rectangle cr=rect("CHALLENGE_RECT"), ar=rect("ADVENTURE_RECT"), lr=rect("LEVEL_RECT"), pr=rect("PREV_RECT"), nr=rect("NEXT_RECT");
   ck(lr.width==256&&lr.height==58,"level selector keeps original 256x58 size"); ck(ar.width==372&&ar.height==162&&cr.width==331&&cr.height==153,"two official plaques enlarged to near front-face edges");
   double ang=(Double)st(MainMenuPanel.class,"LEVEL_ANGLE"), cx=(Integer)st(MainMenuPanel.class,"LEVEL_CENTER_X"), cy=(Double)st(MainMenuPanel.class,"LEVEL_CENTER_Y"); ck(Math.abs(ang-Math.atan(0.154508))<1e-10,"angle equals fitted adventure bottom slope: "+Math.toDegrees(ang)); ck(Math.abs(Math.toDegrees(ang)-8.783)<0.05,"about8.78deg down-right"); ck(cx==630&&cy==245.0,"rotated strip center at requested (630,245)");
   double co=Math.cos(ang),si=Math.sin(ang); double[][] corners={{-128,-29},{128,-29},{128,29},{-128,29}}; double minY=1e9,maxY=-1e9; for(double[] q:corners){double py=cy+q[0]*si+q[1]*co;minY=Math.min(minY,py);maxY=Math.max(maxY,py);} ck(Math.abs(minY-196.8)<0.5&&Math.abs(maxY-293.2)<0.5,"rotated strip bounds fit between adventure and survival: "+minY+".."+maxY);
   double lx=pr.x+pr.width/2.0,ly=pr.y+pr.height/2.0; double px=cx+(lx-cx)*co-(ly-cy)*si, py=cy+(lx-cx)*si+(ly-cy)*co; int[] p=screen(m,px,py); mouse(m,p[0],p[1]); ck(((Level)get(gc,"selectedLevel"))==Level.L1_2,"rotated prev arrow lowers level: "+get(gc,"selectedLevel"));
   GameController gc2=new GameController(); gc2.setSize(1120,650); layoutAll(gc2); MainMenuPanel m2=find(gc2); lx=nr.x+nr.width/2.0;ly=nr.y+nr.height/2.0;px=cx+(lx-cx)*co-(ly-cy)*si;py=cy+(lx-cx)*si+(ly-cy)*co; p=screen(m2,px,py); mouse(m2,p[0],p[1]); ck(((Level)get(gc2,"selectedLevel"))==Level.L1_4,"rotated next arrow raises level: "+get(gc2,"selectedLevel"));
   Method at=MainMenuPanel.class.getDeclaredMethod("actionAt",int.class,int.class); at.setAccessible(true); ck((Integer)at.invoke(m,-10,-10)==-1,"outside menu returns NONE");
   System.out.println("SURVIVAL MENU GEOMETRY OK: whole strip rotated "+Math.round(Math.toDegrees(ang)*100)/100.0+"deg parallel to Adventure bottom edge; rotated prev/next click levels work");
  } finally { if(orig!=null)Files.writeString(pf,orig,StandardCharsets.UTF_8); }
 }
}
