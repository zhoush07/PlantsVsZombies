import java.util.*;
public class ArchitectureRefactorTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static class FakeAudio implements AudioPort { final List<SoundEffect> played=new ArrayList<>(); boolean music=true; public void play(SoundEffect cue){played.add(cue);} public void setMusicEnabled(boolean e){music=e;} }
 public static void main(String[] a)throws Exception{
  SoundManager.setMuted(true);
  String[] names={"普通僵尸","路障僵尸","铁桶僵尸","旗帜僵尸","橄榄球僵尸","铁门僵尸","撑杆跳僵尸"}; int[] threat={1,2,4,2,5,3,3};
  ck(ZombieType.values().length==7,"7 zombie types"); for(int i=0;i<7;i++){ck(names[i].equals(ZombieType.values()[i].displayName),"name "+i);ck(threat[i]==ZombieType.values()[i].threat,"threat "+i);} ck(ZombieType.fromCode(-1)==ZombieType.NORMAL&&ZombieType.fromCode(99)==ZombieType.NORMAL,"fallback"); ck(ZombieType.fromCode(0).create(0,0) instanceof NormalZombie,"factory normal");
  ck(ZombieType.fromCode(0).create(0,0).getClass()==NormalZombie.class&&ZombieType.fromCode(1).create(0,0).getClass()==ConeheadZombie.class&&ZombieType.fromCode(2).create(0,0).getClass()==BucketheadZombie.class&&ZombieType.fromCode(3).create(0,0).getClass()==FlagZombie.class&&ZombieType.fromCode(4).create(0,0).getClass()==FootballZombie.class&&ZombieType.fromCode(5).create(0,0).getClass()==ScreenDoorZombie.class&&ZombieType.fromCode(6).create(0,0).getClass()==PoleVaultingZombie.class,"factory maps all 7 classes");
  FakeAudio fa=new FakeAudio(); GameModel story=new GameModel(Level.L1_1,PlantType.standardValues(),BattleModifiers.NONE,fa); ck(story.audio==fa,"audio injected"); ck(story.spawnSchedule instanceof StorySpawnSchedule,"story strategy"); ck(story.currentWaveNumber()==0&&story.waveGapLeft()==0,"story wave queries");
  GameModel ch=new GameModel(new ChallengeConfig(true,7,3,600,1,0b111).toLevel(),PlantType.standardValues(),BattleModifiers.NONE,fa); ck(ch.spawnSchedule instanceof WaveSpawnSchedule,"challenge strategy"); ck(ch.currentWaveNumber()==1,"challenge starts wave1"); ck(new GameModel(Level.L1_1).audio!=null,"default audio");
  story.selectPlant(PlantType.SUNFLOWER); ck(fa.played.contains(SoundEffect.CARD_LIFT),"model selection uses injected audio: "+fa.played);
  Bullet b=new Bullet(0,0); story.addShot(0,b); ck(b.audio==fa,"bullet gets model audio"); Zombie z=ZombieType.NORMAL.create(0,0); b.hit(z); ck(fa.played.contains(SoundEffect.SPLAT),"bullet hit uses injected audio: "+fa.played);
  story.spawnZombie(); ck(!story.enemies.isEmpty(),"zombie spawned for injection probe"); ck(story.enemies.get(story.enemies.size()-1).zombie.audio==fa,"zombie gets model audio");
  System.out.println("ARCHITECTURE REFACTOR OK: ZombieType metadata/factory, SpawnSchedule strategy, AudioPort injection on model/plants/bullet/zombie; fake audio="+fa.played);
 }
}