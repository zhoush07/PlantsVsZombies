import javax.swing.*; import java.awt.*; import java.awt.event.*; import java.nio.file.*; import java.nio.charset.StandardCharsets; import java.lang.reflect.*; import java.util.concurrent.atomic.*;
public class UiTestShopInteractions {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException(m);}
 static void eq(int a,int b,String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static void prog(String s)throws Exception{Files.writeString(Path.of("progress.txt"),"unlocked="+s+"\n",StandardCharsets.UTF_8);}
 static void click(Component c,int x,int y){long t=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,t,MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,t+10,0,x,y,1,false,MouseEvent.BUTTON1));}
 static void move(Component c,int x,int y){c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_MOVED,System.currentTimeMillis(),0,x,y,0,false,MouseEvent.NOBUTTON));}
 static <T> T find(Component c,Class<T> type){if(type.isInstance(c))return type.cast(c);if(c instanceof Container)for(Component ch:((Container)c).getComponents()){T r=find(ch,type);if(r!=null)return r;}return null;}
 public static void main(String[] a)throws Exception{
  prog("L1_2"); GameController locked=new GameController(); locked.showShop(); ck(find(locked,ShopPanel.class)==null,"locked showShop must fallback to menu"); ck(find(locked,MainMenuPanel.class)!=null,"menu shown when locked");
  prog("L1_3");
  RunState s=new RunState(); s.coins=500; AtomicBoolean backed=new AtomicBoolean(); ShopPanel p=new ShopPanel(s,()->backed.set(true)); p.setDoubleBuffered(false); p.setSize(1120,650); p.doLayout();
  click(p,652,220); eq(s.coins,500,"click description must not spend"); ck(!s.extraSlotBought,"description click no buy");
  move(p,652,299); eq(p.getCursor().getType(),Cursor.HAND_CURSOR,"hover buy cursor"); 
  click(p,652,299); eq(s.coins,300,"desktop extra -200"); ck(s.extraSlotBought,"extra bought via UI");
  click(p,652,299); eq(s.coins,300,"second click sold out no charge");
  click(p,916,299); eq(s.coins,100,"aid -200"); ck(s.wallnutFirstAidOwned,"aid bought via UI");
  click(p,916,299); eq(s.coins,100,"second aid click no change"); s.coins=79; p.repaint(); click(p,784,299); eq(s.coins,79,"rake not enough no change"); eq(s.rakeCharges,0,"rake not bought when short");
  s.coins=80; p.repaint(); click(p,784,299); eq(s.coins,0,"rake -80"); eq(s.rakeCharges,3,"rake +3 via UI"); click(p,784,299); eq(s.coins,0,"rake repeat no charge"); eq(s.rakeCharges,3,"rake stays3");
  click(p,106,40); ck(backed.get(),"back button callback at 1120x650");
  RunState s2=new RunState(); s2.coins=500; ShopPanel p2=new ShopPanel(s2,()->{}); p2.setSize(900,500); p2.doLayout(); click(p2,(int)Math.round(652*900/1120.0),(int)Math.round(299*500/650.0)); ck(s2.extraSlotBought,"click works at minimum 900x500"); eq(s2.coins,300,"min extra cost");
  RunState s3=new RunState(); s3.coins=100; ShopPanel p3=new ShopPanel(s3,()->{}); p3.setSize(1708,1003); p3.doLayout(); click(p3,(int)Math.round(784*1708/1120.0),(int)Math.round(299*1003/650.0)); eq(s3.rakeCharges,3,"click works at 1708x1003"); eq(s3.coins,20,"fullscreen rake cost");
  prog("L1_2"); MainMenuPanel ml=new MainMenuPanel(()->{},()->{},Level.L1_5,v->{},new RunState(),()->{throw new RuntimeException("must not open locked");}); ml.setSize(1120,650); ml.doLayout(); Method at=MainMenuPanel.class.getDeclaredMethod("actionAt",int.class,int.class); at.setAccessible(true); eq((Integer)at.invoke(ml,200,596),-1,"locked menu shop hit none");
  prog("L1_3"); AtomicBoolean opened=new AtomicBoolean(); MainMenuPanel mu=new MainMenuPanel(()->{},()->{},Level.L1_5,v->{},new RunState(),()->opened.set(true)); mu.setSize(1120,650); mu.doLayout(); eq((Integer)at.invoke(mu,200,596),6,"unlocked menu shop hit"); move(mu,200,596); eq(mu.getCursor().getType(),Cursor.HAND_CURSOR,"menu shop hover cursor"); click(mu,200,596); ck(opened.get(),"menu shop click callback");
  System.out.println("SHOP UI INTERACTIONS OK");
 }
}
