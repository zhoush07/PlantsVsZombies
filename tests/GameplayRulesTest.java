public class GameplayRulesTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException(m);}
 static void eq(int a,int b,String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static int cx(int c){return GameModel.GRID_X+c*GameModel.CELL_W+32;}
 static int cy(int r){return GameModel.GRID_Y+r*GameModel.CELL_H+32;}
 static PlantType[] seeds(){return new PlantType[]{PlantType.WALLNUT,PlantType.PEA,PlantType.SUNFLOWER};}
 public static void main(String[] a)throws Exception{
  // ---- rake: first spawn in rake row, trigger 1800, counts preserved, only once ----
  GameModel g=new GameModel(Level.L1_1,seeds(),new BattleModifiers(true,false));
  ck(g.rakeActive,"rake should start active"); ck(g.modifiers.hasRake(),"modifier snapshot rake");
  int steps=0; while(g.spawnedCount<1 && steps<2000){g.update();steps++;}
  eq(g.spawnedCount,1,"first spawn count"); eq(g.enemies.size(),1,"first enemy exists");
  Enemy first=g.enemies.get(0); eq(first.row,GameModel.RAKE_ROW,"first spawn must be on rake row");
  eq(first.zombie.getHealth(),270,"first zombie normal health");
  while(g.rakeActive && steps<4000){g.update();steps++;}
  ck(!g.rakeActive,"rake should have triggered");
  eq(first.zombie.getHealth(),0,"rake dealt lethal 1800"); eq(g.defeatedCount,1,"kill count kept after rake");
  ck(g.spawnedCount>=1,"spawn progress kept after rake");
  Zombie late=new NormalZombie(GameModel.RAKE_X+10,GameModel.plantY(GameModel.RAKE_ROW)-45);
  g.enemies.add(new Enemy(GameModel.RAKE_ROW,late)); int hp=late.getHealth(); g.update(); eq(late.getHealth(),hp,"rake must not trigger twice");
  // without modifier snapshot no rake
  GameModel plain=new GameModel(Level.L1_1,seeds(),BattleModifiers.NONE); ck(!plain.rakeActive,"no rake by default");
  // ---- wallnut first aid ----
  GameModel noAid=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},BattleModifiers.NONE); noAid.sunshine=500;
  Plant old=(WallNut)PlantType.WALLNUT.create(2,3); noAid.plants[2][3]=old; old.takeDamage(1000);
  noAid.selectPlant(PlantType.WALLNUT); noAid.handleClick(cx(3),cy(2));
  ck(noAid.plants[2][3]==old,"without aid damaged walnut must not be replaced"); eq(old.getHealth(),3000,"no aid hp unchanged"); eq(noAid.sunshine,500,"no aid sun unchanged"); eq(noAid.cooldowns[PlantType.WALLNUT.ordinal()],0,"no aid no cooldown");
  GameModel aid=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},new BattleModifiers(false,true)); aid.sunshine=500;
  WallNut hurt=(WallNut)PlantType.WALLNUT.create(2,3); aid.plants[2][3]=hurt; hurt.takeDamage(1000);
  aid.selectPlant(PlantType.WALLNUT); aid.handleClick(cx(3),cy(2));
  Plant healed=aid.plants[2][3]; ck(healed!=hurt,"aid should replace damaged nut"); ck(healed instanceof WallNut,"replacement stays WallNut"); eq(healed.getHealth(),4000,"healed full health"); eq(healed.row,2,"same row"); eq(healed.col,3,"same col"); eq(aid.sunshine,450,"heal costs 50 sun"); eq(aid.cooldowns[PlantType.WALLNUT.ordinal()],30000,"heal starts 30s cooldown"); ck(aid.selectedPlant==null,"selection cleared after heal"); ck(aid.effects.size()>0,"planting effect played");
  // full health cannot be repainted/replaced
  GameModel full=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},new BattleModifiers(false,true)); full.sunshine=500; Plant fullNut=PlantType.WALLNUT.create(1,1); full.plants[1][1]=fullNut; full.selectPlant(PlantType.WALLNUT); full.handleClick(cx(1),cy(1)); ck(full.plants[1][1]==fullNut,"full nut unchanged"); eq(full.sunshine,500,"full nut no sun cost"); eq(full.cooldowns[PlantType.WALLNUT.ordinal()],0,"full nut no cooldown");
  // non-wallnut cannot be healed with aid
  GameModel other=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},new BattleModifiers(false,true)); other.sunshine=500; Plant pea=PlantType.PEA.create(1,2); other.plants[1][2]=pea; pea.takeDamage(100); other.selectPlant(PlantType.WALLNUT); other.handleClick(cx(2),cy(1)); ck(other.plants[1][2]==pea,"non-wallnut unchanged"); eq(pea.getHealth(),200,"non-wallnut hp unchanged"); eq(other.sunshine,500,"non-wallnut no sun"); eq(other.cooldowns[PlantType.WALLNUT.ordinal()],0,"non-wallnut no cooldown");
  // empty grid still normal planting
  GameModel empty=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},new BattleModifiers(false,true)); empty.sunshine=500; empty.selectPlant(PlantType.WALLNUT); empty.handleClick(cx(0),cy(0)); ck(empty.plants[0][0] instanceof WallNut,"empty grid normal plant"); eq(empty.plants[0][0].getHealth(),4000,"new nut full hp"); eq(empty.sunshine,450,"normal empty plant costs 50"); eq(empty.cooldowns[PlantType.WALLNUT.ordinal()],30000,"normal empty plant starts cooldown");
  // active cooldown blocks healing and does not spend sun
  GameModel cool=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},new BattleModifiers(false,true)); cool.sunshine=500; Plant c1=PlantType.WALLNUT.create(1,1); Plant c2=PlantType.WALLNUT.create(1,2); cool.plants[1][1]=c1; cool.plants[1][2]=c2; c1.takeDamage(1000); c2.takeDamage(1000); cool.selectPlant(PlantType.WALLNUT); cool.handleClick(cx(1),cy(1)); eq(cool.sunshine,450,"first heal sun"); Plant afterFirst=cool.plants[1][2]; cool.selectedPlant=PlantType.WALLNUT; cool.handleClick(cx(2),cy(1)); ck(cool.plants[1][2]==afterFirst,"cooldown blocks second heal"); eq(afterFirst.getHealth(),3000,"cooldown keeps second nut damaged"); eq(cool.sunshine,450,"cooldown no extra sun");
  // heal while a zombie is actively chewing, then the new nut is a valid chew target
  GameModel chew=new GameModel(Level.L1_1,new PlantType[]{PlantType.WALLNUT},new BattleModifiers(false,true)); chew.sunshine=500;
  WallNut bitten=(WallNut)PlantType.WALLNUT.create(2,4); chew.plants[2][4]=bitten;
  NormalZombie biter=new NormalZombie(600,GameModel.plantY(2)-45); chew.enemies.add(new Enemy(2,biter));
  int loop=0; while(bitten.getHealth()==4000 && loop<1400){chew.update();loop++;}
  ck(bitten.getHealth()<4000,"zombie should bite damaged nut"); ck(!biter.isDead(),"biter alive");
  chew.selectPlant(PlantType.WALLNUT); chew.handleClick(cx(4),cy(2)); Plant repaired=chew.plants[2][4];
  ck(repaired!=bitten && repaired instanceof WallNut,"heal while being chewed works"); eq(repaired.getHealth(),4000,"chewed nut healed to 4000");
  int lop=0; while(repaired.getHealth()==4000 && lop<100){chew.update();lop++;}
  ck(repaired.getHealth()<4000,"zombie can keep chewing replacement"); ck(!repaired.isDead(),"replacement survives short bite");
  System.out.println("GAMEPLAY RULES OK (rake steps="+steps+", chew ticks="+loop+", reacquire ticks="+lop+")");
 }
}
