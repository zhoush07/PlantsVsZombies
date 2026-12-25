public class RakeOverkillTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException(m);}
 public static void main(String[] a){
  GameModel g=new GameModel(Level.L1_1,new PlantType[]{PlantType.PEA},new BattleModifiers(true,false));
  Zombie tank=new Zombie(GameModel.RAKE_X+5,GameModel.plantY(GameModel.RAKE_ROW)-45,5000,"graphics/Zombies/Zombie/0.gif");
  g.enemies.add(new Enemy(GameModel.RAKE_ROW,tank)); g.update();
  ck(!g.rakeActive,"rake consumed even if zombie survives"); ck(tank.getHealth()==3200,"exactly 1800 damage high hp: "+tank.getHealth());
  for(int i=0;i<200;i++) g.update(); ck(tank.getHealth()==3200,"rake cannot hit a second time"); ck(!g.rakeActive,"rake stays consumed");
  System.out.println("RAKE OVERKILL CONSUME OK");
 }
}
