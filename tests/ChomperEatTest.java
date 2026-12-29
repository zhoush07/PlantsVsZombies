import java.lang.reflect.*;
public class ChomperEatTest{
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static void eq(Object a,Object b,String m){if(!java.util.Objects.equals(a,b))throw new RuntimeException("FAIL: "+m+" got="+a+" want="+b);}
 static int intField(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return ((Number)f.get(o)).intValue();}
 public static void main(String[] a)throws Exception{
  SoundManager.setMuted(true);
  GameModel g=new GameModel(Level.L1_1,new PlantType[]{PlantType.CHOMPER});
  Chomper ch=new Chomper(2,3); g.plants[2][3]=ch;
  int y=GameModel.plantY(2)-45; int zx=Math.round(ch.x+32-42.5f);
  Zombie fat=new Zombie(zx,y,5000,"graphics/Zombies/Zombie/0.gif"); g.enemies.add(new Enemy(2,fat));
  g.update();
  ck(fat.isDead(),"Chomper should eat even 5000hp zombie"); ck(fat.isEaten(),"eaten flag set"); ck(g.enemies.isEmpty(),"eaten zombie removed"); eq(g.defeatedCount,1,"eaten counts as defeated"); eq(g.effects.size(),0,"eaten zombie must not leave death/ash effect"); ck(intField(ch,"chewTime")>0,"Chomper chew timer started");
  Zombie second=new NormalZombie(zx,y); g.enemies.add(new Enemy(2,second)); g.update(); ck(!second.isDead(),"chewing Chomper does not eat a second zombie yet"); ck(!second.isEaten(),"second zombie not eaten during chew");
  GameModel g2=new GameModel(Level.L1_1,new PlantType[]{PlantType.CHOMPER}); NormalZombie normal=new NormalZombie(800,GameModel.plantY(1)-45); g2.enemies.add(new Enemy(1,normal)); normal.takeDamage(270); g2.update(); ck(normal.isDead()&&!normal.isEaten(),"normal bullet-like kill not marked eaten"); eq(g2.effects.size(),1,"normal kill still adds death effect"); eq(g2.defeatedCount,1,"normal kill counts"); eq(g2.enemies.size(),0,"normal dead removed");
  GameModel g3=new GameModel(Level.L1_1,new PlantType[]{PlantType.CHOMPER}); g3.spawnedCount=Level.L1_1.totalZombies; g3.defeatedCount=Level.L1_1.totalZombies-1; Chomper ch3=new Chomper(2,3); g3.plants[2][3]=ch3; Zombie last=new NormalZombie(Math.round(ch3.x+32-42.5f),y); g3.enemies.add(new Enemy(2,last)); g3.update(); ck(last.isEaten()&&g3.won,"last zombie eaten -> victory still works"); eq(g3.effects.size(),0,"victory by Chomper leaves no ash");
  System.out.println("CHOMPER SWALLOW DEATH OK: no ash, removed, def="+g.defeatedCount+"+1, normal kill effect="+g2.effects.size());
 }
}