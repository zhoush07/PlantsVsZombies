/** 关卡配置：主线是静态表，生存模式由 ChallengeConfig 动态创建。 */
public final class Level {
    //        编号    枚举名    标题             夜晚   地图                                    阳光 僵尸 基础金币 首波 间隔起点 最小间隔 卡数 出怪顺序
    public static final Level L1_1 = story(0, "L1_1", "1-1", "白天 · 前院",       false, "graphics/Map/map0.jpg",         500, 8,  120, 18000, 15000, 12000, 6, "00000011");
    public static final Level L1_2 = story(1, "L1_2", "1-2", "白天 · 前院",       false, "graphics/Map/map0.jpg",         450, 10, 180, 16000, 14000, 10000, 6, "0000111333");
    public static final Level L1_3 = story(2, "L1_3", "1-3", "夜晚 · 前院",       true,  "graphics/Map/Background_1.jpg", 500, 10, 240, 16000, 13000, 9000,  6, "0000111234");
    public static final Level L1_4 = story(3, "L1_4", "1-4", "白天 · 僵尸潮",     false, "graphics/Map/map0.jpg",         450, 14, 300, 14000, 12000, 7500,  6, "00011122334566");
    public static final Level L1_5 = story(4, "L1_5", "1-5", "夜晚 · 决战",       true,  "graphics/Map/Background_1.jpg", 600, 16, 400, 14000, 11000, 6500,  6, "0011223344556661");
    private static final Level[] STANDARD_LEVELS = {L1_1, L1_2, L1_3, L1_4, L1_5};

    public final String code, title, map;
    public final boolean night;
    /** true = 生存模式动态生成；false = 主线五关。 */
    public final boolean challenge;
    public final int initialSun, totalZombies, maxSeeds;
    /** 这一关的胜利基础金币；生存关按配置难度算出。 */
    public final int baseCoins;
    /** 生存关的波数；主线为0（沿用原连续出怪节奏）。 */
    public final int waveCount;
    /** 生存关两波之间的休整毫秒。 */
    public final int waveGapMs;
    /** 出怪速度百分比，100 为基准。 */
    public final int spawnSpeedPercent;
    private final String enumName;
    private final int standardIndex;
    private final int firstDelay, startInterval, minimumInterval;
    private final String zombiePlan;

    private Level(int standardIndex, String enumName, String code, String title, boolean night, String map,
                  int initialSun, int totalZombies, int baseCoins, int firstDelay, int startInterval,
                  int minimumInterval, int maxSeeds, String zombiePlan,
                  boolean challenge, int waveCount, int waveGapMs, int spawnSpeedPercent) {
        this.standardIndex = standardIndex;
        this.enumName = enumName;
        this.code = code;
        this.title = title;
        this.night = night;
        this.map = map;
        this.initialSun = initialSun;
        this.totalZombies = totalZombies;
        this.baseCoins = baseCoins;
        this.firstDelay = firstDelay;
        this.startInterval = startInterval;
        this.minimumInterval = minimumInterval;
        this.maxSeeds = maxSeeds;
        this.zombiePlan = zombiePlan;
        this.challenge = challenge;
        this.waveCount = waveCount;
        this.waveGapMs = waveGapMs;
        this.spawnSpeedPercent = spawnSpeedPercent;
    }

    private static Level story(int index, String enumName, String code, String title, boolean night, String map,
                               int initialSun, int totalZombies, int baseCoins, int firstDelay, int startInterval,
                               int minimumInterval, int maxSeeds, String zombiePlan) {
        return new Level(index, enumName, code, title, night, map, initialSun, totalZombies, baseCoins,
                firstDelay, startInterval, minimumInterval, maxSeeds, zombiePlan, false, 0, 0, 100);
    }

    /** 生存配置生成的动态关卡；不计入主线表，也不参与主线解锁。 */
    static Level challenge(boolean night, int initialSun, int totalZombies, int baseCoins, int firstDelay,
                           int startInterval, int minimumInterval, int waveCount, int waveGapMs,
                           int spawnSpeedPercent, String zombiePlan) {
        String title = (night ? "夜晚" : "白天") + " · " + totalZombies + "只 / " + waveCount + "波";
        return new Level(-1, null, "生存模式", title, night,
                night ? "graphics/Map/Background_1.jpg" : "graphics/Map/map0.jpg",
                initialSun, totalZombies, baseCoins, firstDelay, startInterval, minimumInterval, 6,
                zombiePlan, true, waveCount, waveGapMs, spawnSpeedPercent);
    }

    /** 与旧 enum API 兼容：主线五关，顺序与 ordinal 一致。 */
    public static Level[] values() { return STANDARD_LEVELS.clone(); }

    /** 存档读取用：只解析主线关卡名。 */
    public static Level valueOf(String name) {
        for (Level level : STANDARD_LEVELS) {
            if (level.enumName.equals(name)) return level;
        }
        throw new IllegalArgumentException("No level " + name);
    }

    public String name() { return enumName; }
    public int ordinal() { return standardIndex; }

    /** 第 alreadySpawned 只僵尸出场前要等多少毫秒。 */
    public int spawnDelay(int alreadySpawned) {
        if (alreadySpawned == 0) return firstDelay;
        return Math.max(minimumInterval, startInterval - (alreadySpawned / 3) * 1000);
    }

    /** 第 index 只僵尸是哪种：0 普通 / 1 路障 / 2 铁桶 / 3 旗帜 / 4 橄榄球 / 5 铁门 / 6 撑杆。 */
    public int zombieKind(int index) {
        return zombiePlan.charAt(index % zombiePlan.length()) - '0';
    }

    /** 生存关第 waveIndex(0-based) 波的僵尸数量；均匀分配，余数给前几波。 */
    public int waveSize(int waveIndex) {
        if (waveCount <= 0) return totalZombies;
        int base = totalZombies / waveCount, extra = totalZombies % waveCount;
        return base + (waveIndex < extra ? 1 : 0);
    }

    /** 下一关；主线最后一关或生存关返回 null。 */
    public Level next() {
        if (standardIndex < 0 || standardIndex + 1 >= STANDARD_LEVELS.length) return null;
        return STANDARD_LEVELS[standardIndex + 1];
    }

    public String description() {
        return title + "　初始阳光 " + initialSun + "，共 " + totalZombies
                + " 只僵尸，最多带 " + maxSeeds + " 张卡"
                + (night ? "；夜晚天上不掉阳光" : "");
    }

    @Override public String toString() { return code + " " + title; }
}