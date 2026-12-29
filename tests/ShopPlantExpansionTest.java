import java.awt.*; import java.awt.event.*; import java.lang.reflect.*; import java.nio.file.*; import java.nio.charset.StandardCharsets; import java.util.*;
public class ShopPlantExpansionTest {
 static void ck(boolean b,String m){if(!b)throw new RuntimeException("FAIL: "+m);}
 static void eq(Object a,Object b,String m){if(!Objects.equals(a,b))throw new RuntimeException("FAIL: "+m+" got="+a+" want="+b);}
 static void prog(String s)throws Exception{Files.writeString(Path.of("progress.txt"),"unlocked="+s+"\n",StandardCharsets.UTF_8);}
 static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 static void set(Object o,String name,Object v)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,v);}
 static void click(Component c,int x,int y){long t=System.currentTimeMillis();c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,t,MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,MouseEvent.BUTTON1));c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_RELEASED,t+10,0,x,y,1,false,MouseEvent.BUTTON1));}
 static void move(Component c,int x,int y){c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_MOVED,System.currentTimeMillis(),0,x,y,0,false,MouseEvent.NOBUTTON));}
 static <T> T find(Component c,Class<T> type){if(type.isInstance(c))return type.cast(c);if(c instanceof Container)for(Component ch:((Container)c).getComponents()){T r=find(ch,type);if(r!=null)return r;}return null;}
 static boolean has(PlantType[] ts,PlantType t){return Arrays.asList(ts).contains(t);}
 static class CountingModel extends GameModel {
  int added; CountingModel(Level l,PlantType[] seeds){super(l,seeds);} @Override public void addShot(int row,Bullet b){added++;super.addShot(row,b);}
 }
 public static void main(String[] a){try{run();}catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void run()throws Exception{
  SoundManager.setMuted(true);
  eq(PlantType.standardValues().length,17,"original standard count"); eq(PlantType.values().length,19,"total count after extension");
  ck(PlantType.TWIN_SUNFLOWER.shopOnly&&PlantType.GATLING_PEA.shopOnly,"new plants flagged shopOnly"); eq(PlantType.TWIN_SUNFLOWER.cost,150,"twin sun cost"); eq(PlantType.GATLING_PEA.cost,250,"gatling sun cost");
  eq(ShopService.Product.TWIN_SUNFLOWER.price,300,"twin coin price"); eq(ShopService.Product.GATLING_PEA.price,400,"gatling coin price");
  RunState fresh=new RunState(); eq(ShopService.selectablePlants(fresh).length,17,"fresh only standard"); ck(!has(ShopService.selectablePlants(fresh),PlantType.TWIN_SUNFLOWER)&&!has(ShopService.selectablePlants(fresh),PlantType.GATLING_PEA),"fresh no shop plants"); ck(!fresh.twinSunflowerOwned&&!fresh.gatlingPeaOwned,"fresh owned false");
  prog("L1_2"); RunState locked=new RunState(); locked.coins=1000;
  eq(ShopService.buy(locked,ShopService.Product.TWIN_SUNFLOWER),ShopService.Result.LOCKED,"locked twin"); eq(ShopService.buy(locked,ShopService.Product.GATLING_PEA),ShopService.Result.LOCKED,"locked gatling"); eq(locked.coins,1000,"locked no charge"); ck(!locked.twinSunflowerOwned&&!locked.gatlingPeaOwned,"locked flags");
  prog("L1_5"); RunState r=new RunState(); r.coins=299; eq(ShopService.buy(r,ShopService.Product.TWIN_SUNFLOWER),ShopService.Result.NOT_ENOUGH_COINS,"twin short"); eq(r.coins,299,"short unchanged"); ck(!r.twinSunflowerOwned,"twin not owned on short");
  r.coins=300; eq(ShopService.buy(r,ShopService.Product.TWIN_SUNFLOWER),ShopService.Result.SUCCESS,"buy twin"); eq(r.coins,0,"twin price 300"); ck(r.twinSunflowerOwned,"twin owned"); PlantType[] afterTwin=ShopService.selectablePlants(r); eq(afterTwin.length,18,"18 after twin"); ck(has(afterTwin,PlantType.TWIN_SUNFLOWER)&&!has(afterTwin,PlantType.GATLING_PEA),"twin only unlock");
  r.coins=1000; eq(ShopService.buy(r,ShopService.Product.TWIN_SUNFLOWER),ShopService.Result.ALREADY_OWNED,"twin repeat"); eq(r.coins,1000,"repeat no charge");
  r.coins=399; eq(ShopService.buy(r,ShopService.Product.GATLING_PEA),ShopService.Result.NOT_ENOUGH_COINS,"gatling short"); eq(r.coins,399,"gatling short unchanged"); r.coins=400; eq(ShopService.buy(r,ShopService.Product.GATLING_PEA),ShopService.Result.SUCCESS,"buy gatling"); eq(r.coins,0,"gatling price 400"); ck(r.gatlingPeaOwned,"gatling owned"); eq(ShopService.selectablePlants(r).length,19,"19 after both"); eq(ShopService.buy(r,ShopService.Product.GATLING_PEA),ShopService.Result.ALREADY_OWNED,"gatling repeat"); eq(ShopService.effectiveSeedSlotLimit(r),6,"shop plants do not add slot capacity");
  // UI buy via new bottom-row cards at centers (594,482) / (726,482)
  RunState ui=new RunState(); ui.coins=1000; ShopPanel p=new ShopPanel(ui,()->{}); p.setDoubleBuffered(false); p.setSize(1120,650); p.doLayout();
  move(p,594,482); eq(p.getCursor().getType(),Cursor.HAND_CURSOR,"twin card hover hand cursor");
  click(p,594,482); eq(ui.coins,700,"UI twin -300"); ck(ui.twinSunflowerOwned,"UI twin purchased");
  click(p,594,482); eq(ui.coins,700,"UI soldout twin no repeat charge");
  move(p,726,482); eq(p.getCursor().getType(),Cursor.HAND_CURSOR,"gatling card hover hand cursor"); click(p,726,482); eq(ui.coins,300,"UI gatling -400"); ck(ui.gatlingPeaOwned,"UI gatling purchased"); click(p,726,482); eq(ui.coins,300,"UI soldout gatling no repeat charge");
  RunState uiShort=new RunState(); uiShort.coins=399; ShopPanel ps=new ShopPanel(uiShort,()->{}); ps.setSize(1120,650); ps.doLayout(); click(ps,726,482); eq(uiShort.coins,399,"short UI unchanged"); ck(!uiShort.gatlingPeaOwned,"short UI not owned");
  // Controller chooser must include only purchased shop plants
  GameController c=new GameController(); c.setSize(1120,650); c.doLayout(); c.showChooser(); SeedChooserPanel sc0=(SeedChooserPanel)c.getComponent(0); eq(((PlantType[])get(sc0,"types")).length,17,"chooser default 17");
  RunState cr=(RunState)get(c,"runState"); cr.twinSunflowerOwned=true; cr.gatlingPeaOwned=true; c.showChooser(); SeedChooserPanel sc=(SeedChooserPanel)c.getComponent(0); PlantType[] ct=(PlantType[])get(sc,"types"); eq(ct.length,19,"chooser 19 after bought"); ck(has(ct,PlantType.TWIN_SUNFLOWER)&&has(ct,PlantType.GATLING_PEA),"chooser has both new cards");
  Method toggle=SeedChooserPanel.class.getDeclaredMethod("toggle",PlantType.class); toggle.setAccessible(true); toggle.invoke(sc,PlantType.TWIN_SUNFLOWER); java.util.List<?> chosen=(java.util.List<?>)get(sc,"chosen"); ck(chosen.contains(PlantType.TWIN_SUNFLOWER),"new card selectable in chooser"); toggle.invoke(sc,PlantType.TWIN_SUNFLOWER); ck(!chosen.contains(PlantType.TWIN_SUNFLOWER),"new card toggle off"); toggle.invoke(sc,PlantType.GATLING_PEA); ck(chosen.contains(PlantType.GATLING_PEA),"gatling selectable in chooser");
  // planting standalone on empty ground and no overwrite of parent plant
  GameModel g=new GameModel(Level.L1_1,ShopService.selectablePlants(r)); eq(g.allowedPlants.length,19,"battle allowed 19"); g.sunshine=1000; int cx=GameModel.GRID_X+4*GameModel.CELL_W+GameModel.CELL_W/2, cy=GameModel.GRID_Y+2*GameModel.CELL_H+GameModel.CELL_H/2; g.selectedPlant=PlantType.TWIN_SUNFLOWER; g.handleClick(cx,cy); ck(g.plants[2][4] instanceof TwinSunflower,"twin planted standalone"); eq(g.sunshine,850,"twin sun cost"); eq(g.cooldowns[PlantType.TWIN_SUNFLOWER.ordinal()],7500,"twin cooldown"); eq(g.selectedPlant,null,"selection cleared");
  g.sunshine=1000; g.cooldowns[PlantType.GATLING_PEA.ordinal()]=0; int gx=GameModel.GRID_X+5*GameModel.CELL_W+GameModel.CELL_W/2; g.selectedPlant=PlantType.GATLING_PEA; g.handleClick(gx,cy); ck(g.plants[2][5] instanceof GatlingPea,"gatling planted standalone"); eq(g.sunshine,750,"gatling sun cost"); eq(g.cooldowns[PlantType.GATLING_PEA.ordinal()],7500,"gatling cooldown");
  GameModel noUpgrade=new GameModel(Level.L1_1,ShopService.selectablePlants(r)); noUpgrade.sunshine=1000; noUpgrade.plants[0][0]=new Sunflower(0,0); Plant mother=noUpgrade.plants[0][0]; noUpgrade.selectedPlant=PlantType.TWIN_SUNFLOWER; int mx=GameModel.GRID_X+GameModel.CELL_W/2, my=GameModel.GRID_Y+GameModel.CELL_H/2; noUpgrade.handleClick(mx,my); ck(noUpgrade.plants[0][0]==mother,"twin does not replace sunflower"); eq(noUpgrade.sunshine,1000,"blocked twin costs nothing");
  noUpgrade.plants[1][0]=new Repeater(1,0); Plant repeater=noUpgrade.plants[1][0]; noUpgrade.selectedPlant=PlantType.GATLING_PEA; noUpgrade.handleClick(GameModel.GRID_X+GameModel.CELL_W/2,GameModel.GRID_Y+GameModel.CELL_H+GameModel.CELL_H/2); ck(noUpgrade.plants[1][0]==repeater,"gatling does not replace repeater"); eq(noUpgrade.sunshine,1000,"blocked gatling costs nothing");
  // Twin sunflower produces two 25 suns at 7s then every 24s
  GameModel sg=new GameModel(Level.L1_1,new PlantType[]{PlantType.TWIN_SUNFLOWER}); TwinSunflower tw=new TwinSunflower(1,2); tw.update(sg,6999); eq(sg.suns.size(),0,"no sun before 7s"); tw.update(sg,1); eq(sg.suns.size(),2,"two suns at first production"); int total=0; for(Sun s:sg.suns) total+=s.value; eq(total,50,"two 25 suns"); tw.update(sg,23999); eq(sg.suns.size(),2,"no sun before 24s next"); tw.update(sg,1); eq(sg.suns.size(),4,"two more suns after 24s"); eq(sg.sunshine,500,"sun not auto-collected");
  sg.handleClick(340+22,160+18+22); eq(sg.sunshine,525,"one sun collect adds25"); 
  // Gatling pea fires 4-pea bursts and reloads after normal peashooter period
  CountingModel gm=new CountingModel(Level.L1_1,new PlantType[]{PlantType.GATLING_PEA}); gm.plants[0][0]=new GatlingPea(0,0); gm.spawnedCount=Level.L1_1.totalZombies; gm.enemies.add(new Enemy(0,new NormalZombie(950,GameModel.plantY(0)-45)));
  int guard=0; while(gm.added==0&&guard<200){gm.update();guard++;} eq(gm.added,1,"gatling first shot of volley"); guard=0; while(gm.added<4&&guard<100){gm.update();guard++;} eq(gm.added,4,"one volley = four shots");
  for(int i=0;i<25;i++) gm.update(); eq(gm.added,4,"no extra shots after burst"); guard=0; while(gm.added<8&&guard<200){gm.update();guard++;} eq(gm.added,8,"next cycle fires four more");
  System.out.println("SHOP PLANT EXPANSION OK: 17->18->19, UI buy 300/400, empty planting only, twin50/24000ms, gatling 4-shot burst");
  System.exit(0);
 }
}