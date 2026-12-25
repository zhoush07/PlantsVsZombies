import javax.swing.*; import java.awt.*; import java.lang.reflect.*; import java.nio.file.*; import java.nio.charset.StandardCharsets; import java.util.*;
public class ShopControllerFlowTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException(m);}
 static void eq(long a,long b,String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static void eq(Level a, Level b, String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static void eq(ShopService.Result a, ShopService.Result b, String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static int getInt(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.getInt(o);}
 static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
 static void prog(String s)throws Exception{Files.writeString(Path.of("progress.txt"),"unlocked="+s+"\n",StandardCharsets.UTF_8);}
 static <T> T find(Component c,Class<T> type){if(type.isInstance(c))return type.cast(c);if(c instanceof Container)for(Component ch:((Container)c).getComponents()){T r=find(ch,type);if(r!=null)return r;}return null;}
 static boolean menuActionEnabled(GameController c,int action)throws Exception{Method m=MainMenuPanel.class.getDeclaredMethod("actionEnabled",int.class);m.setAccessible(true);return (Boolean)m.invoke((Object)find(c,MainMenuPanel.class),action);}
 static GamePanel battle(GameController c)throws Exception{return (GamePanel)get(c,"currentGame");}
 static void forceWin(GamePanel gp,int sun)throws Exception{GameModel m=gp.model();m.sunshine=sun;m.spawnedCount=m.level.totalZombies;m.defeatedCount=m.level.totalZombies;m.update();ck(m.gameOver&&m.won,"force win");((Runnable)get(gp,"onFinished")).run();}
 static GameOverlay overlay(GameController c){return find(c,GameOverlay.class);}
 static String overlayCoins(GameController c)throws Exception{return ((JLabel)get(overlay(c),"resultCoins")).getText();}
 static String overlayNotice(GameController c)throws Exception{return ((JLabel)get(overlay(c),"resultNotice")).getText();}
 static final PlantType[] S6={PlantType.PEA,PlantType.SUNFLOWER,PlantType.WALLNUT,PlantType.SNOW,PlantType.CHERRY,PlantType.POTATO};
 static final PlantType[] S7={PlantType.PEA,PlantType.SUNFLOWER,PlantType.WALLNUT,PlantType.SNOW,PlantType.CHERRY,PlantType.POTATO,PlantType.REPEATER};
 public static void main(String[] a)throws Exception{
  prog("L1_1"); GameController c=new GameController();
  RunState rs=(RunState)get(c,"runState"); eq(rs.coins,0,"new coins"); ck(!rs.extraSlotBought&&rs.rakeCharges==0&&!rs.wallnutFirstAidOwned,"new state zero");
  eq(((Level)get(c,"selectedLevel")).ordinal(),Level.L1_1.ordinal(),"start selected");
  ck(!ShopService.isShopUnlocked(),"shop locked new"); ck(!menuActionEnabled(c,6),"menu shop locked");
  c.startGame(S6); GamePanel gp=battle(c); eq(gp.model().allowedPlants.length,6,"base six cards");
  forceWin(gp,200); eq(rs.coins,160,"first reward 160"); eq(((Level)get(c,"selectedLevel")).ordinal(),Level.L1_2.ordinal(),"next selected after L1_1");
  eq(ProgressManager.loadUnlocked(),Level.L1_2,"progress to L1_2");
  ck(overlayCoins(c).contains("+160")&&overlayCoins(c).contains("200"),"result coin line actual: "+overlayCoins(c));
  ((Runnable)get(gp,"onFinished")).run(); eq(rs.coins,160,"duplicate callback must not double reward"); ck(overlayCoins(c).contains("+160"),"same displayed reward after duplicate");
  ck(!ShopService.isShopUnlocked(),"still locked after L1_1"); c.showMenu(); ck(!menuActionEnabled(c,6),"menu locked at L1_2"); eq(rs.coins,160,"coins survive menu");
  c.showChooser(); c.startGame(S6); GamePanel gp2=battle(c); forceWin(gp2,500); eq(rs.coins,440,"second reward adds 280 ->440");
  eq(((Level)get(c,"selectedLevel")).ordinal(),Level.L1_3.ordinal(),"next selected after L1_2"); eq(ProgressManager.loadUnlocked(),Level.L1_3,"progress to L1_3"); ck(ShopService.isShopUnlocked(),"shop unlocked after L1_2");
  ck(overlayCoins(c).contains("+280")&&overlayCoins(c).contains("500"),"second reward line: "+overlayCoins(c)); ck(overlayNotice(c).contains("\u89e3\u9501"),"shop unlock notice shown");
  c.showMenu(); ck(menuActionEnabled(c,6),"menu shop enabled in L1_3"); eq(((Level)get(c,"selectedLevel")).ordinal(),Level.L1_3.ordinal(),"selected level preserved after menu");
  // buy extra slot through the non-UI service, then check chooser for all levels uses effective 7
  eq(ShopService.buy(rs,ShopService.Product.EXTRA_SLOT),ShopService.Result.SUCCESS,"buy slot after rewards"); eq(rs.coins,240,"440-200"); eq(ShopService.effectiveSeedSlotLimit(rs),7,"effective 7");
  c.showChooser(); SeedChooserPanel sc=find(c,SeedChooserPanel.class); eq(getInt(sc,"maxSeeds"),7,"chooser L1_3 max 7");
  set(c,"selectedLevel",Level.L1_1); c.showChooser(); sc=find(c,SeedChooserPanel.class); eq(getInt(sc,"maxSeeds"),7,"chooser replay L1_1 max 7");
  set(c,"selectedLevel",Level.L1_2); c.showChooser(); sc=find(c,SeedChooserPanel.class); eq(getInt(sc,"maxSeeds"),7,"chooser replay L1_2 max 7");
  set(c,"selectedLevel",Level.L1_3);
  // seven seeds + fixed shovel in game panel
  c.startGame(S7); GamePanel g7=battle(c); eq(g7.model().allowedPlants.length,7,"seven selected cards in battle"); eq(((EnumMap)g7Field(g7,"cards")).size(),7,"seven card buttons"); ck(g7Field(g7,"shovelButton")!=null,"shovel button remains");
  // rake purchase/decrement/pause/menu/retry
  rs.coins=1000; eq(ShopService.buy(rs,ShopService.Product.RAKE),ShopService.Result.SUCCESS,"buy rake"); eq(rs.coins,920,"rake cost"); eq(rs.rakeCharges,3,"3 rake charges");
  c.startGame(S7); GamePanel rg1=battle(c); eq(rs.rakeCharges,2,"start consumes 1 rake"); ck(rg1.model().modifiers.hasRake()&&rg1.model().rakeActive,"first rake battle has rake");
  rg1.setPaused(true); rg1.setPaused(false); eq(rs.rakeCharges,2,"pause/resume does not consume rake");
  c.showMenu(); eq(rs.rakeCharges,2,"menu does not refund rake");
  c.startGame(S7); GamePanel rg2=battle(c); eq(rs.rakeCharges,1,"new game consumes second rake"); ck(rg2!=rg1,"new game created");
  GameOverlay ov=overlay(c); ((JButton)get(ov,"retry")).doClick(); GamePanel rg3=battle(c); eq(rs.rakeCharges,0,"retry consumes last rake"); ck(rg3!=rg2,"retry replaced battle"); ck(rg3.model().modifiers.hasRake(),"retry battle gets last rake");
  GameOverlay ov3=overlay(c); ((JButton)get(ov3,"retry")).doClick(); GamePanel rg4=battle(c); eq(rs.rakeCharges,0,"no charges stays zero"); ck(!rg4.model().modifiers.hasRake()&&!rg4.model().rakeActive,"no rake when charges zero");
  // wallnut aid purchase snapshot, battle selected
  rs.coins=1000; eq(ShopService.buy(rs,ShopService.Product.WALLNUT_AID),ShopService.Result.SUCCESS,"buy aid"); eq(rs.coins,800,"aid cost"); ck(rs.wallnutFirstAidOwned,"aid state");
  c.startGame(S7); GamePanel ag=battle(c); ck(ag.model().modifiers.hasWallnutFirstAid(),"aid snapshot in new battle");
  // restart with fresh GameController: coins/purchases zero but persistent shop progress remains
  GameController c2=new GameController(); RunState rs2=(RunState)get(c2,"runState"); eq(rs2.coins,0,"fresh controller coins"); ck(!rs2.extraSlotBought&&rs2.rakeCharges==0&&!rs2.wallnutFirstAidOwned,"fresh controller purchases"); ck(ShopService.isShopUnlocked(),"progress still unlocks shop after recreation"); eq(ProgressManager.loadUnlocked(),Level.L1_3,"progress preserved");
  System.out.println("CONTROLLER FLOW OK coins="+rs.coins+" (before fresh) progress="+ProgressManager.loadUnlocked());
 }
 static Object g7Field(Object o,String n)throws Exception{return get(o,n);}
}
