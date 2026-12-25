import java.awt.*; import java.awt.event.*; import java.io.*; import java.lang.reflect.*; import java.util.*;
public class DaveIntroFlowTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static void eq(Object a,Object b,String m){if(!Objects.equals(a,b))throw new RuntimeException("FAIL: "+m+" got="+a+" want="+b);}
 static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 static void set(Object o,String name,Object v)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,v);}
 public static void main(String[] a){try{run();}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void run()throws Exception{
  SoundManager.setMuted(true); GameController c=new GameController(); c.setSize(1120,650); c.doLayout();
  set(c,"selectedLevel",Level.L1_5); MainMenuPanel menu=(MainMenuPanel)c.getComponent(0); ck(menu!=null,"menu shown first");
  Method act=MainMenuPanel.class.getDeclaredMethod("actionEnabled",int.class);act.setAccessible(true);
  ck(Boolean.TRUE.equals(act.invoke(menu,0)),"adventure enabled");
  Method doAction=MainMenuPanel.class.getDeclaredMethod("doAction",int.class);doAction.setAccessible(true);
  doAction.invoke(menu,0);
  ck(c.getComponent(0) instanceof DaveIntroPanel,"adventure click -> Dave intro, not direct chooser");
  ck(Arrays.stream(MainMenuPanel.class.getDeclaredMethods()).noneMatch(m->m.getName().equals("drawDescription")),"main menu description removed");
  DaveIntroPanel p=(DaveIntroPanel)c.getComponent(0); String[] pages=(String[])get(p,"pages"); eq(pages.length,3,"three dialogue pages");
  ck(pages[0].contains("1-5")&&pages[0].contains("夜晚 · 决战"),"intro names level "+pages[0]);
  ck(pages[1].contains("16 只僵尸")&&pages[1].contains("600 阳光")&&pages[1].contains("6 张植物卡"),"intro carries level stats "+pages[1]);
  ck(pages[2].contains("夜晚天上不会掉阳光"),"intro carries night sun rule "+pages[2]);
  int clicks=0; while(c.getComponent(0)==p && clicks<20){p.advance();clicks++;} ck(clicks>=3&&clicks<=6,"click count "+clicks);
  ck(c.getComponent(0) instanceof SeedChooserPanel,"after last dialogue -> SeedChooserPanel");
  GameController c2=new GameController(); c2.setSize(1120,650); c2.doLayout(); set(c2,"selectedLevel",Level.L1_3);
  RunState st=(RunState)get(c2,"runState"); st.extraSlotBought=true; c2.showLevelIntro();
  DaveIntroPanel p2=(DaveIntroPanel)c2.getComponent(0); String[] pg2=(String[])get(p2,"pages");
  ck(pg2[1].contains("10 只僵尸")&&pg2[1].contains("500 阳光")&&pg2[1].contains("7 张植物卡"),"effective slot 7 / L1_3 numbers "+pg2[1]);
  ck(pg2[2].contains("夜晚"),"night rule day/night");
  int typed=0; long waitUntil=System.currentTimeMillis()+3000;
  while(System.currentTimeMillis()<waitUntil){typed=(Integer)get(p2,"charsShown");if(typed>0)break;Thread.sleep(20);}
  ck(typed>0&&typed<pg2[0].length(),"typewriter in progress typed="+typed);
  p2.dispatchEvent(new MouseEvent(p2,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,600,300,1,false,MouseEvent.BUTTON1));
  eq(get(p2,"charsShown"),pg2[0].length(),"left click completes current sentence");
  eq(get(p2,"pageIndex"),0,"click while typing stays on page");
  p2.dispatchEvent(new MouseEvent(p2,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,600,300,1,false,MouseEvent.BUTTON1));
  eq(get(p2,"pageIndex"),1,"second click next page");
  for(Level l:Level.values()){String[] x=DaveIntroPanel.dialogueFor(l,7); ck(x[1].contains(l.totalZombies+" 只僵尸")&&x[1].contains(l.initialSun+" 阳光")&&x[1].contains("7 张植物卡"),"stats for "+l); ck(x[2].contains(l.night?"夜晚":"白天"),"sun rule for "+l);}
  for(SoundEffect s:new SoundEffect[]{SoundEffect.DAVE1,SoundEffect.DAVE2,SoundEffect.DAVE3}){File f=new File(s.path());ck(f.isFile()&&f.length()>1000,"voice file "+f);}
  System.out.println("DAVE INTRO FLOW OK clicks="+clicks+" typed="+typed+" dave voices=3");
  System.exit(0);
 }
}