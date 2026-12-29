/**
 * 生存模式的可调配置。不可变；界面每次改动都生成一个新配置。
 * 总僵尸数会按统一卡池轮换分配，波数仅决定分批节奏。
 */
public final class ChallengeConfig {
    public static final int MIN_ZOMBIES = 1, MAX_ZOMBIES = 99;
    public static final int MAX_WAVES = 10;
    public static final int MIN_SUN = 0, MAX_SUN = 2000, SUN_STEP = 50;
    public static final int[] SPEED_PERCENTS = {75, 100, 125, 150};
    public static final String[] SPEED_LABELS = {"慢 0.75×", "标准 1×", "快 1.25×", "极快 1.5×"};
    private static final int ALL_ZOMBIE_BITS = (1 << ZombieType.values().length) - 1;
    private static final int DEFAULT_ZOMBIE_MASK = 0b0000111;

    public final boolean night;
    public final int totalZombies;
    public final int waves;
    public final int initialSun;
    public final int speedIndex;
    /** bit i = 是否允许第 i 种僵尸（顺序与 Level.zombieKind 的 0..6 一致）。 */
    public final int zombieMask;

    public ChallengeConfig(boolean night, int totalZombies, int waves, int initialSun,
                           int speedIndex, int zombieMask) {
        this.night = night;
        this.totalZombies = clamp(totalZombies, MIN_ZOMBIES, MAX_ZOMBIES);
        this.waves = clamp(waves, 1, Math.min(MAX_WAVES, this.totalZombies));
        this.initialSun = clamp(initialSun, MIN_SUN, MAX_SUN);
        this.speedIndex = clamp(speedIndex, 0, SPEED_PERCENTS.length - 1);
        this.zombieMask = zombieMask & ALL_ZOMBIE_BITS;
        if (this.zombieMask == 0) throw new IllegalArgumentException("至少选择一种僵尸");
    }

    public static ChallengeConfig initial() {
        return new ChallengeConfig(false, 12, 3, 500, 1, DEFAULT_ZOMBIE_MASK);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public boolean selected(int kind) { return (zombieMask & (1 << kind)) != 0; }

    public ChallengeConfig withNight(boolean value) {
        return new ChallengeConfig(value, totalZombies, waves, initialSun, speedIndex, zombieMask);
    }

    public ChallengeConfig withTotal(int value) {
        int n = clamp(value, MIN_ZOMBIES, MAX_ZOMBIES);
        return new ChallengeConfig(night, n, Math.min(waves, n), initialSun, speedIndex, zombieMask);
    }

    public ChallengeConfig withWaves(int value) {
        return new ChallengeConfig(night, totalZombies, value, initialSun, speedIndex, zombieMask);
    }

    public ChallengeConfig withInitialSun(int value) {
        return new ChallengeConfig(night, totalZombies, waves, value, speedIndex, zombieMask);
    }

    public ChallengeConfig withSpeed(int index) {
        return new ChallengeConfig(night, totalZombies, waves, initialSun, index, zombieMask);
    }

    /** 至少保留一种僵尸；取消最后一种时原样返回。 */
    public ChallengeConfig toggleZombie(int kind) {
        int bit = 1 << kind;
        int next = zombieMask ^ bit;
        if (next == 0) return this;
        return new ChallengeConfig(night, totalZombies, waves, initialSun, speedIndex, next);
    }

    private int[] selectedKinds() {
        int[] tmp = new int[ZombieType.values().length];
        int n = 0;
        for (int i = 0; i < ZombieType.values().length; i++) {
            if (selected(i)) tmp[n++] = i;
        }
        return java.util.Arrays.copyOf(tmp, n);
    }

    /** 统一卡池：按勾选顺序轮换，直到总僵尸数填满。 */
    public String buildPlan() {
        int[] kinds = selectedKinds();
        StringBuilder plan = new StringBuilder(totalZombies);
        for (int i = 0; i < totalZombies; i++) {
            plan.append((char) ('0' + kinds[i % kinds.length]));
        }
        return plan.toString();
    }

    public int threatSum() {
        String plan = buildPlan();
        int sum = 0;
        for (int i = 0; i < plan.length(); i++) {
            sum += ZombieType.fromCode(plan.charAt(i) - '0').threat;
        }
        return sum;
    }

    /** 配置界面用的一句话：各波数量怎么分。 */
    public String waveSummary() {
        if (waves == 1) return "共 1 波，一次来 " + totalZombies + " 只";
        int base = totalZombies / waves, extra = totalZombies % waves;
        if (extra == 0) return "每波 " + base + " 只，共 " + waves + " 波";
        return "前 " + extra + " 波每波 " + (base + 1) + " 只，其余每波 " + base + " 只";
    }

    /** 胜利基础金币（剩余阳光每5点另算，在 ShopService 里加）。 */
    public int baseReward() {
        double multiplier = SPEED_PERCENTS[speedIndex] / 100.0;
        if (night) multiplier *= 1.15;
        multiplier *= Math.max(0.5, Math.min(2.0, 500.0 / Math.max(100, initialSun)));
        return Math.max(1, (int) Math.round((12 + threatSum() * 4) * multiplier));
    }

    public Level toLevel() {
        double speed = SPEED_PERCENTS[speedIndex] / 100.0;
        int firstDelay = (int) Math.round(10000 / speed);
        int startInterval = (int) Math.round(10000 / speed);
        int minimumInterval = (int) Math.round(5000 / speed);
        int waveGap = (int) Math.round(5000 / speed);
        return Level.challenge(night, initialSun, totalZombies, baseReward(), firstDelay,
                startInterval, minimumInterval, waves, waveGap, SPEED_PERCENTS[speedIndex],
                buildPlan());
    }
}
