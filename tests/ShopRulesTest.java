import java.nio.file.*; import java.nio.charset.StandardCharsets; import java.util.*;
public class ShopRulesTest {
 static void prog(String s)throws Exception{Files.writeString(Path.of("progress.txt"),"unlocked="+s+"\n",StandardCharsets.UTF_8);}
 static void ck(boolean b,String m){if(!b)throw new RuntimeException(m);}
 static void eq(long a,long b,String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static void eq(ShopService.Result a, ShopService.Result b, String m){if(a!=b)throw new RuntimeException(m+" got "+a+" expected "+b);}
 static void buyFail(RunState s,ShopService.Product p,ShopService.Result r){int c=s.coins;boolean ex=s.extraSlotBought;int rk=s.rakeCharges;boolean aid=s.wallnutFirstAidOwned; eq(ShopService.buy(s,p),r,"buy result "+p);eq(s.coins,c,"coins unchanged "+p);ck(s.extraSlotBought==ex && s.rakeCharges==rk && s.wallnutFirstAidOwned==aid,"state unchanged "+p);}
 public static void main(String[] a)throws Exception{
  prog("L1_1"); ck(!ShopService.isShopUnlocked(),"locked at L1_1");
  prog("L1_2"); ck(!ShopService.isShopUnlocked(),"locked at L1_2");
  RunState locked=new RunState(); locked.coins=1000; buyFail(locked,ShopService.Product.EXTRA_SLOT,ShopService.Result.LOCKED); buyFail(locked,ShopService.Product.RAKE,ShopService.Result.LOCKED); buyFail(locked,ShopService.Product.WALLNUT_AID,ShopService.Result.LOCKED);
  prog("L1_3"); ck(ShopService.isShopUnlocked(),"unlocked at L1_3");
  prog("L1_4"); ck(ShopService.isShopUnlocked(),"unlocked at L1_4");
  RunState fresh=new RunState(); eq(fresh.coins,0,"fresh coins"); eq(fresh.rakeCharges,0,"fresh rake"); ck(!fresh.extraSlotBought&&!fresh.wallnutFirstAidOwned,"fresh purchases");
  eq(ShopService.effectiveSeedSlotLimit(fresh),6,"fresh slots"); fresh.extraSlotBought=true; eq(ShopService.effectiveSeedSlotLimit(fresh),7,"bought slots"); fresh.extraSlotBought=false;
  for(Level l:Level.values()) eq(l.maxSeeds,6,"level "+l+" base slots");
  int[] suns={0,9,10,199,200,999,12345}; int[] bases={120,180,240,300,400}; for(int li=0;li<Level.values().length;li++){Level lv=Level.values()[li]; eq(lv.baseCoins,bases[li],"base "+lv); for(int sun:suns) eq(ShopService.victoryCoinReward(lv,sun),bases[li]+sun/5,"reward "+lv+" "+sun);} eq(ShopService.victoryCoinReward(Level.L1_1,-5),120,"negative sun no bonus"); eq(ShopService.victoryCoinReward(Level.L1_1,4),120,"floor at 4"); eq(ShopService.victoryCoinReward(Level.L1_1,5),121,"5 sun -> 1 coin");
  RunState rw=new RunState(); eq(ShopService.grantVictoryReward(rw,Level.L1_1,200),160,"grant 200"); eq(rw.coins,160,"balance 160"); eq(ShopService.grantVictoryReward(rw,Level.L1_1,200),160,"grant again next battle"); eq(rw.coins,320,"balance 320"); eq(ShopService.grantVictoryReward(rw,Level.L1_4,300),360,"L1_4 reward 300+60"); eq(rw.coins,680,"balance 680 after L1_4");
  String fileBefore=Files.readString(Path.of("progress.txt"));
  RunState s=new RunState();
  buyFail(s,ShopService.Product.EXTRA_SLOT,ShopService.Result.NOT_ENOUGH_COINS);
  buyFail(s,ShopService.Product.RAKE,ShopService.Result.NOT_ENOUGH_COINS);
  buyFail(s,ShopService.Product.WALLNUT_AID,ShopService.Result.NOT_ENOUGH_COINS);
  s.coins=199; buyFail(s,ShopService.Product.EXTRA_SLOT,ShopService.Result.NOT_ENOUGH_COINS); eq(s.coins,199,"still 199");
  s.coins=200; eq(ShopService.buy(s,ShopService.Product.EXTRA_SLOT),ShopService.Result.SUCCESS,"buy extra"); eq(s.coins,0,"after extra"); ck(s.extraSlotBought,"flag extra"); eq(ShopService.effectiveSeedSlotLimit(s),7,"slots 7");
  s.coins=1000; int before=s.coins; buyFail(s,ShopService.Product.EXTRA_SLOT,ShopService.Result.ALREADY_OWNED); eq(s.coins,before,"no repeat charge extra");
  eq(ShopService.effectiveSeedSlotLimit(s),7,"slots max7");
  RunState r=new RunState(); r.coins=79; buyFail(r,ShopService.Product.RAKE,ShopService.Result.NOT_ENOUGH_COINS);
  r.coins=80; eq(ShopService.buy(r,ShopService.Product.RAKE),ShopService.Result.SUCCESS,"buy rake"); eq(r.coins,0,"after rake"); eq(r.rakeCharges,3,"three rake charges");
  r.coins=1000; buyFail(r,ShopService.Product.RAKE,ShopService.Result.RAKE_IN_USE); eq(r.rakeCharges,3,"rake capped at3");
  r.rakeCharges=2; buyFail(r,ShopService.Product.RAKE,ShopService.Result.RAKE_IN_USE); r.rakeCharges=0; eq(ShopService.buy(r,ShopService.Product.RAKE),ShopService.Result.SUCCESS,"repurchase at 0"); eq(r.coins,920,"second rake cost"); eq(r.rakeCharges,3,"replenished 3");
  RunState aid=new RunState(); aid.coins=199; buyFail(aid,ShopService.Product.WALLNUT_AID,ShopService.Result.NOT_ENOUGH_COINS); aid.coins=200; eq(ShopService.buy(aid,ShopService.Product.WALLNUT_AID),ShopService.Result.SUCCESS,"buy aid"); eq(aid.coins,0,"after aid"); ck(aid.wallnutFirstAidOwned,"aid owned"); aid.coins=1000; buyFail(aid,ShopService.Product.WALLNUT_AID,ShopService.Result.ALREADY_OWNED); eq(aid.coins,1000,"no repeat charge aid");
  ck(Files.readString(Path.of("progress.txt")).equals(fileBefore),"progress file untouched by shop purchases");
  RunState restarted=new RunState(); eq(restarted.coins,0,"restart coins"); eq(restarted.rakeCharges,0,"restart rake"); ck(!restarted.extraSlotBought&&!restarted.wallnutFirstAidOwned,"restart purchases zero");
  ck(ShopService.isShopUnlocked(),"progress persists across RunState recreation");
  System.out.println("SHOP SERVICE RULES OK");
 }
}
