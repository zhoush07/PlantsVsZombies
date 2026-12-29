import javax.swing.*; import java.awt.*; import java.lang.reflect.*;
public class ViewportVisibilityTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static void eq(Object a,Object b,String m){if(!java.util.Objects.equals(a,b))throw new RuntimeException("FAIL: "+m+" got="+a+" want="+b);}
 static void layoutAll(Component c){if(c instanceof Container){Container ct=(Container)c;ct.doLayout();for(Component ch:ct.getComponents())layoutAll(ch);}}
 static <T> T find(Component c,Class<T> type){if(type.isInstance(c))return type.cast(c);if(c instanceof Container)for(Component ch:((Container)c).getComponents()){T r=find(ch,type);if(r!=null)return r;}return null;}
 public static void main(String[] a)throws Exception{
  SoundManager.setMuted(true); GameController gc=new GameController(); Field lf=GameController.class.getDeclaredField("selectedLevel");lf.setAccessible(true);lf.set(gc,Level.L1_1);
  gc.startGame(new PlantType[]{PlantType.PEA,PlantType.SUNFLOWER}); GamePanel gp=find(gc,GamePanel.class); GameModel gm=gp.model();
  gc.setDoubleBuffered(false); gc.setSize(1120,650); layoutAll(gc); gp.syncVisibleWorld();
  System.out.println("visible world at 1120x650: "+gm.visibleLeft+".."+gm.visibleRight);
  ck(gm.visibleRight<1000&&gm.visibleRight>=900,"grid-centered cover view right boundary is narrower than world (not 1000+)"); ck(gm.visibleLeft>=0,"left boundary valid");
  gm.plants[0][0]=new Peashooter(0,0); int yy=GameModel.plantY(0)-45; Zombie z=new NormalZombie(1000,yy); Enemy en=new Enemy(0,z); gm.enemies.add(en);
  ck(!gm.isOnScreen(z),"newly spawned at x1000 is offscreen in 1120x650 view"); ck(!gm.hasTarget(0,265),"offscreen zombie is not a plant target before it appears");
  for(int i=0;i<100;i++) gm.update(); // 2s, still off-screen (x about 972)
  ck(z.getBounds().x>gm.visibleRight,"after 2s still outside actual visible right: x="+z.getBounds().x+" right="+gm.visibleRight);
  eq(gm.spawnedCount,0,"natural spawn timer not reached yet"); eq(gm.appearedCount,0,"offscreen zombie must not count as appeared"); eq(gm.shots.size(),0,"peashooter must not fire at offscreen zombie"); ck(!en.appeared,"enemy appeared flag false");
  int guard=0; while(gm.appearedCount==0&&guard<1000){gm.update();guard++;}
  eq(gm.appearedCount,1,"once zombie enters visible view appeared count becomes1"); ck(en.appeared&&gm.isOnScreen(z),"zombie entered visible bounds at x="+z.getBounds().x); ck(gm.hasTarget(0,265),"visible zombie becomes target"); ck(gm.shots.size()>0,"peashooter starts firing as soon as it is visible, tick="+guard);
  // no-crop 1120x480 keeps old full-width visibility
  GameController gc2=new GameController(); lf.set(gc2,Level.L1_1); gc2.startGame(new PlantType[]{PlantType.PEA}); GamePanel gp2=find(gc2,GamePanel.class); GameModel gm2=gp2.model(); gc2.setDoubleBuffered(false); gc2.setSize(1120,480); layoutAll(gc2); gp2.syncVisibleWorld(); eq(gm2.visibleRight,1120,"1120x480 view sees full world"); Zombie z2=new NormalZombie(1000,GameModel.plantY(0)-45); gm2.enemies.add(new Enemy(0,z2)); ck(gm2.isOnScreen(z2)&&gm2.hasTarget(0,265),"full-world view can target at x1000 as before");
  // resized wide view at 1708x1003 stays viewport-aware (right boundary again ~912)
  gc.setSize(1708,1003); layoutAll(gc); gp.syncVisibleWorld(); ck(gm.visibleRight<1000,"wide scaled window still uses actual visible boundary: "+gm.visibleRight);
  // global effects must skip offscreen zombies too
  GameModel ice=new GameModel(Level.L1_1,new PlantType[]{PlantType.ICESHROOM}); ice.setVisibleWorld(0,917); Zombie iz=new NormalZombie(1000,GameModel.plantY(1)-45); ice.enemies.add(new Enemy(1,iz)); new IceShroom(0,0).update(ice,1000); eq(iz.getHealth(),270,"IceShroom must not freeze/damage offscreen zombie");
  GameModel jal=new GameModel(Level.L1_1,new PlantType[]{PlantType.JALAPENO}); jal.setVisibleWorld(0,917); Zombie jz=new NormalZombie(1000,GameModel.plantY(2)-45); jal.enemies.add(new Enemy(2,jz)); new Jalapeno(0,0).update(jal,1000); eq(jz.getHealth(),270,"Jalapeno must not burn offscreen zombie");
  GameModel natural=new GameModel(Level.L1_1,new PlantType[]{PlantType.PEA}); natural.setVisibleWorld(0,917);
  int ns=0; while(natural.spawnedCount<1&&ns<1000){natural.update();ns++;}
  eq(natural.spawnedCount,1,"natural spawn queue has generated first zombie"); eq(natural.appearedCount,0,"freshly queued x1000 zombie is not counted as appeared"); eq(natural.enemies.size(),1,"queued zombie exists in world"); ck(!natural.enemies.get(0).appeared && !natural.isOnScreen(natural.enemies.get(0).zombie),"queued zombie is still offscreen"); ck(!natural.hasTarget(0,265),"queued offscreen zombie is not targetable in natural flow");
  int ng=0; while(natural.appearedCount==0&&ng<1000){natural.update();ng++;} eq(natural.appearedCount,1,"natural flow counts it only when it crosses into view"); ck(natural.isOnScreen(natural.enemies.get(0).zombie),"natural flow zombie now visible at x="+natural.enemies.get(0).zombie.getBounds().x);
  GameModel boom=new GameModel(Level.L1_1,new PlantType[]{PlantType.CHERRY}); boom.setVisibleWorld(0,700); Zombie far=new NormalZombie(1000,GameModel.plantY(0)-45); boom.enemies.add(new Enemy(0,far)); boom.explode(0,300,300,0,5000); eq(far.getHealth(),270,"explosion must not damage offscreen zombie");  System.out.println("VIEWPORT VISIBILITY OK: 1120x650 right="+gm.visibleRight+" appeared/attack waits until on-screen; 1120x480 full-world unaffected");
 }
}