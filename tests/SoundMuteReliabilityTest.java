import java.lang.reflect.*; import java.util.*; import javax.sound.sampled.Clip;
public class SoundMuteReliabilityTest {
 static Object stat(String n)throws Exception{Field f=SoundManager.class.getDeclaredField(n);f.setAccessible(true);return f.get(null);}
 static int threads(){int n=0;for(Thread t:Thread.getAllStackTraces().keySet())if(t.getName().startsWith("game-music")&&t.isAlive())n++;return n;}
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static boolean waitFor(java.util.function.BooleanSupplier c,int ms)throws Exception{long end=System.currentTimeMillis()+ms;while(System.currentTimeMillis()<end){if(c.getAsBoolean())return true;Thread.sleep(20);}return c.getAsBoolean();}
 static int runningClips()throws Exception{Field f=SoundManager.class.getDeclaredField("POOL");f.setAccessible(true);Map<?,?> pool=(Map<?,?>)f.get(null);int n=0;for(Object v:pool.values())if(v instanceof Clip[])for(Clip c:(Clip[])v)if(c.isRunning())n++;return n;}
 public static void main(String[] a)throws Exception{
  SoundManager.setMuted(true);SoundManager.setMusicVolume(0.001f);SoundManager.setSfxVolume(0.001f);SoundManager.setMusic("graphics/audio/buttonclick.mp3");
  ck(threads()==0&&stat("musicPlayer")==null&&stat("loop")==null,"muted start has no music thread/player/loop");
  SoundManager.setMuted(false); ck(waitFor(()->{try{return stat("musicPlayer")!=null&&threads()==1;}catch(Exception e){return false;}},1500),"unmute starts music player/thread");
  Thread.sleep(1300); ck(threads()==1&&stat("musicPlayer")!=null,"short track loops across its end while unmuted");
  SoundManager.play(SoundEffect.CLICK); Thread.sleep(40); int running=runningClips(); ck(running>0,"CLICK clip is running before mute: "+running);
  long t0=System.nanoTime(); SoundManager.setMuted(true); long ms=(System.nanoTime()-t0)/1_000_000L;
  ck(ms<1000,"mute call returns promptly: "+ms+"ms"); ck(SoundManager.isMuted(),"muted flag true");
  ck(waitFor(()->{try{return threads()==0;}catch(Exception e){return false;}},1500),"mute stops game-music thread promptly");
  ck(stat("musicPlayer")==null&&stat("loop")==null,"mute clears player and loop");
  ck(runningClips()==0,"mute immediately stops already-running Clip voices: "+running);
  Thread.sleep(1700); ck(threads()==0&&stat("musicPlayer")==null&&stat("loop")==null,"no music resurrection after > one full short track while muted");
  SoundManager.setMuted(false); ck(waitFor(()->{try{return stat("musicPlayer")!=null&&threads()==1;}catch(Exception e){return false;}},1500),"unmute after mute can start music again");
  SoundManager.setMuted(true); ck(waitFor(()->{try{return threads()==0;}catch(Exception e){return false;}},1500),"final mute cleanup");
  System.out.println("SOUND MUTE RELIABILITY OK: frame loop stops, no resurrection, active clips stopped, remute resume works");System.exit(0);
 }
}