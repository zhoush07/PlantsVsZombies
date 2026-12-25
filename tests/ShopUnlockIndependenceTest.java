import javax.swing.*; import java.lang.reflect.*; import java.nio.file.*; import java.nio.charset.StandardCharsets;
public class ShopUnlockIndependenceTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException(m);}
 static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
 static void prog(String s)throws Exception{Files.writeString(Path.of("progress.txt"),"unlocked="+s+"\n",StandardCharsets.UTF_8);}
 static boolean menuEnabled(GameController c)throws Exception{Method m=MainMenuPanel.class.getDeclaredMethod("actionEnabled",int.class);m.setAccessible(true);MainMenuPanel p=(MainMenuPanel)c.getComponent(0);return (Boolean)m.invoke(p,6);}
 public static void main(String[] a)throws Exception{
  for(Level old:new Level[]{Level.L1_4,Level.L1_5}){
   prog(old.name()); GameController c=new GameController(); RunState rs=(RunState)get(c,"runState");
   ck(ShopService.isShopUnlocked(),"old save unlocks shop "+old); ck(old==get(c,"selectedLevel"),"selected starts old save level"); ck(rs.coins==0&&rs.rakeCharges==0&&!rs.extraSlotBought&&!rs.wallnutFirstAidOwned,"fresh zero on old save "+old); ck(ShopService.effectiveSeedSlotLimit(rs)==6,"fresh 6 slots on old save"); ck(menuEnabled(c),"menu visible on old save "+old);
  }
  prog("L1_3"); GameController c=new GameController(); set(c,"selectedLevel",Level.L1_1); c.showMenu(); ck(menuEnabled(c),"shop remains visible when selecting L1_1 with L1_3 saved"); ck(ShopService.isShopUnlocked(),"unlock independent of selectedLevel"); ck(get(c,"selectedLevel")==Level.L1_1,"selection retained");
  System.out.println("SHOP UNLOCK INDEPENDENCE OK");
 }
}
