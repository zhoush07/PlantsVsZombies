import java.awt.*; import java.awt.event.*; import java.lang.reflect.*; import java.nio.file.*; import java.nio.charset.StandardCharsets; import java.util.*;
public class ShopPlantEndToEndTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static void eq(Object a,Object b,String m){if(!Objects.equals(a,b))throw new RuntimeException("FAIL: "+m+" got="+a+" want="+b);}
 static void prog(String s)throws Exception{Files.writeString(Path.of("progress.txt"),"unlocked="+s+"\n",StandardCharsets.UTF_8);}
 static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 static Method method(Class<?> c,String n,Class<?>... p)throws Exception{Method m=c.getDeclaredMethod(n,p);m.setAccessible(true);return m;}
 static void click(Component c,int x,int y){long t=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,t,MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,t+10,0,x,y,1,false,MouseEvent.BUTTON1));}
 static <T> T find(Component c,Class<T> type){if(type.isInstance(c))return type.cast(c);if(c instanceof Container)for(Component ch:((Container)c).getComponents()){T r=find(ch,type);if(r!=null)return r;}return null;}
 public static void main(String[] a){try{run();}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void run()throws Exception{
  SoundManager.setMuted(true); prog("L1_5"); GameController c=new GameController(); c.setSize(1120,650); c.doLayout();
  RunState rs=(RunState)get(c,"runState"); rs.coins=1000; c.showShop(); ShopPanel sp=(ShopPanel)c.getComponent(0); ck(sp!=null,"shop panel shown"); sp.setSize(1120,650); sp.doLayout();
  click(sp,594,482); eq(rs.coins,700,"bought twin from shop UI"); ck(rs.twinSunflowerOwned,"twin flag"); click(sp,726,482); eq(rs.coins,300,"bought gatling from shop UI"); ck(rs.gatlingPeaOwned,"gatling flag");
  click(sp,106,40); ck(c.getComponent(0) instanceof MainMenuPanel,"wood back returns to menu");
  MainMenuPanel menu=(MainMenuPanel)c.getComponent(0); method(MainMenuPanel.class,"doAction",int.class).invoke(menu,0); ck(c.getComponent(0) instanceof DaveIntroPanel,"adventure goes to Dave intro");
  DaveIntroPanel di=(DaveIntroPanel)c.getComponent(0); int guard=0; while(c.getComponent(0)==di&&guard<20){di.advance();guard++;} ck(c.getComponent(0) instanceof SeedChooserPanel,"after Dave intro chooser");
  SeedChooserPanel sc=(SeedChooserPanel)c.getComponent(0); PlantType[] types=(PlantType[])get(sc,"types"); eq(types.length,19,"chooser now includes both bought plants"); ck(Arrays.asList(types).contains(PlantType.TWIN_SUNFLOWER)&&Arrays.asList(types).contains(PlantType.GATLING_PEA),"new cards visible");
  Method toggle=method(SeedChooserPanel.class,"toggle",PlantType.class); toggle.invoke(sc,PlantType.TWIN_SUNFLOWER); toggle.invoke(sc,PlantType.GATLING_PEA); java.util.List<?> chosen=(java.util.List<?>)get(sc,"chosen"); eq(chosen.size(),2,"selected both new cards"); ck(chosen.contains(PlantType.TWIN_SUNFLOWER)&&chosen.contains(PlantType.GATLING_PEA),"two new choices");
  method(SeedChooserPanel.class,"confirm").invoke(sc); GamePanel gp=find(c,GamePanel.class); ck(gp!=null,"battle started with new shop plants"); PlantType[] allowed=gp.model().allowedPlants; eq(allowed.length,2,"battle seeds count"); ck(Arrays.asList(allowed).contains(PlantType.TWIN_SUNFLOWER)&&Arrays.asList(allowed).contains(PlantType.GATLING_PEA),"battle toolbar receives new cards");
  System.out.println("SHOP PLANT END-TO-END OK: buy UI -> menu -> Dave intro -> 19-card chooser -> battle with both new plants"); System.exit(0);
 }
}