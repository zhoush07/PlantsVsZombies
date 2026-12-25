import java.util.function.BiFunction;

/** 卡片登记表：名称、价格、冷却时间、卡片图片名，以及对应植物类。 */
public enum PlantType {
    PEA("豌豆射手", 100, 7500, "peashooter", Peashooter::new),
    SUNFLOWER("向日葵", 50, 7500, "sunflower", Sunflower::new),
    REPEATER("双发射手", 200, 7500, "repeaterpea", Repeater::new),
    SNOW("寒冰射手", 175, 7500, "snowpea", SnowPea::new),
    CHERRY("樱桃炸弹", 150, 50000, "cherrybomb", CherryBomb::new),
    POTATO("土豆雷", 25, 30000, "potatomine", PotatoMine::new),
    WALLNUT("坚果墙", 50, 30000, "wallnut", WallNut::new),
    JALAPENO("火爆辣椒", 125, 50000, "jalapeno", Jalapeno::new),
    ICESHROOM("寒冰菇", 75, 50000, "iceshroom", IceShroom::new),
    THREEPEATER("三线射手", 325, 7500, "threepeashooter", Threepeater::new),
    SPIKEWEED("地刺", 100, 7500, "spikeweed", Spikeweed::new),
    CHOMPER("大嘴花", 150, 7500, "chomper", Chomper::new),
    SQUASH("窝瓜", 50, 30000, "squash", Squash::new),
    SUNSHROOM("阳光菇", 25, 7500, "sunshroom", SunShroom::new),
    PUFFSHROOM("小喷菇", 0, 7500, "puffshroom", PuffShroom::new),
    SCAREDYSHROOM("胆小菇", 25, 7500, "scaredyshroom", ScaredyShroom::new),
    COFFEEBEAN("咖啡豆", 75, 7500, "coffeabean", CoffeeBean::new),
    TWIN_SUNFLOWER("双胞向日葵", 150, 7500, "twinsunflower", TwinSunflower::new, true),
    GATLING_PEA("机枪射手", 250, 7500, "gatlingpea", GatlingPea::new, true);

    public final String displayName, cardImage;
    public final int cost, cooldown;
    public final boolean shopOnly;
    private final BiFunction<Integer, Integer, Plant> factory;

    PlantType(String name, int cost, int cooldown, String card,
              BiFunction<Integer, Integer, Plant> factory) {
        this(name, cost, cooldown, card, factory, false);
    }

    PlantType(String name, int cost, int cooldown, String card,
              BiFunction<Integer, Integer, Plant> factory, boolean shopOnly) {
        displayName = name;
        this.cost = cost;
        this.cooldown = cooldown;
        cardImage = card;
        this.factory = factory;
        this.shopOnly = shopOnly;
    }

    /** 原版 17 张普通植物；商店专属植物要买断后才进入选卡。 */
    public static PlantType[] standardValues() {
        return java.util.Arrays.stream(values())
                .filter(type -> !type.shopOnly)
                .toArray(PlantType[]::new);
    }

    public Plant create(int row, int col) {
        Plant plant = factory.apply(row, col);
        plant.type = this;
        return plant;
    }
}
