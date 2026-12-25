import javax.imageio.ImageIO; import javax.swing.*; import java.awt.*; import java.awt.event.*; import java.awt.image.BufferedImage; import java.lang.reflect.*; import java.nio.file.*; import java.nio.charset.StandardCharsets;
public class ClearSaveButtonTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static void eq(Object a,Object b,String m){if(!java.util.Objects.equals(a,b))throw new RuntimeException("FAIL: "+m+" got="+a+" want="+b);}
 static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void layoutAll(Component c){if(c instanceof Container){Container ct=(Container)c;ct.doLayout();for(Component k:ct.getComponents())layoutAll(k);}}
 static <T extends Component> T find(Component c,Class<T> t){if(t.isInstance(c))return t.cast(c);if(c instanceof Container)for(Component k:((Container)c).getComponents()){T x=find(k,t);if(x!=null)return x;}return null;}
 static void mouse(Component c,int x,int y){long n=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,n,InputEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,n+20,0,x,y,1,false,MouseEvent.BUTTON1));}
 public static void main(String[] a)throws Exception{
  Path pf=Paths.get("progress.txt"); String orig=Files.exists(pf)?Files.readString(pf):null; SoundManager.setMuted(true);
  try {
   Files.writeString(pf,"unlocked=L1_5\n",StandardCharsets.UTF_8);
   BufferedImage normal=ImageIO.read(new java.io.File("graphics/Screen/ClearSave_0.png")), hover=ImageIO.read(new java.io.File("graphics/Screen/ClearSave_1.png"));
   ck(normal.getWidth()==293&&normal.getHeight()==150&&hover.getWidth()==293&&hover.getHeight()==150,"B1 clear-save assets 293x150"); ck((normal.getRGB(34,0)>>>24)>0,"rope reaches y=0 edge of sprite"); ck(!java.util.Arrays.equals(normal.getRGB(0,0,293,150,null,0,293),hover.getRGB(0,0,293,150,null,0,293)),"hover asset differs");
   GameController gc=new GameController(); gc.setSize(1120,650); layoutAll(gc); MainMenuPanel menu=find(gc,MainMenuPanel.class); ck(menu!=null,"menu shown");
   Method boundsM=MainMenuPanel.class.getDeclaredMethod("clearSaveScreenBounds"); boundsM.setAccessible(true); Rectangle r=(Rectangle)boundsM.invoke(menu);
   ck(r.x==0&&r.y==0,"clear-save button anchored to page top-left"); ck(r.width==365&&r.height==187,"clear-save button scaled 293x150 by view scale: "+r);
   RunState run=(RunState)get(gc,"runState"); run.coins=777; run.extraSlotBought=true; run.rakeCharges=2; run.wallnutFirstAidOwned=true; run.twinSunflowerOwned=true; run.gatlingPeaOwned=true;
   int cx=r.x+r.width/2,cy=r.y+r.height/2;
   mouse(menu,cx,cy); eq(Boolean.TRUE,get(menu,"clearArmed"),"first click arms confirmation"); ck(Files.exists(pf)&&ProgressManager.loadUnlocked()==Level.L1_5,"first click must not erase save"); eq(777,run.coins,"first click must not erase coins");
   mouse(menu,cx,cy);
   ck(!Files.exists(pf),"second click deletes progress file"); eq(Level.L1_1,ProgressManager.loadUnlocked(),"progress resets to L1_1"); eq(Level.L1_1,get(gc,"selectedLevel"),"selected level resets"); ck(!ShopService.isShopUnlocked(),"shop locked after clear");
   eq(0,run.coins,"coins reset"); ck(!run.extraSlotBought&&run.rakeCharges==0&&!run.wallnutFirstAidOwned&&!run.twinSunflowerOwned&&!run.gatlingPeaOwned,"shop/session state reset");
   ChallengeConfig draft=(ChallengeConfig)get(gc,"challengeDraft"); ck(!draft.night&&draft.totalZombies==12&&draft.waves==3&&draft.initialSun==500&&draft.speedIndex==1&&draft.zombieMask==7,"challenge draft reset");
   MainMenuPanel fresh=find(gc,MainMenuPanel.class); ck(fresh!=null&&fresh!=menu,"menu rebuilt after clear"); Method enabled=MainMenuPanel.class.getDeclaredMethod("actionEnabled",int.class); enabled.setAccessible(true); ck(Boolean.FALSE.equals(enabled.invoke(fresh,6)),"shop entry locked in rebuilt menu"); ck(Boolean.FALSE.equals(enabled.invoke(fresh,7)),"survival entry locked in rebuilt menu");
   System.out.println("CLEAR SAVE BUTTON OK: B1 rope anchored at top-left, first click arms, second clears progress/session to L1_1 and rebuilds locked menu");
  } finally { if(orig!=null)Files.writeString(pf,orig,StandardCharsets.UTF_8); else Files.deleteIfExists(pf); }
 }
}
