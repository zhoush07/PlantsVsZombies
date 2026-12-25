import java.util.function.BiFunction;

/** 僵尸类型注册表：编号顺序与 Level.zombieKind 的 0..6 兼容。 */
public enum ZombieType {
    NORMAL("普通僵尸", 1, NormalZombie::new),
    CONEHEAD("路障僵尸", 2, ConeheadZombie::new),
    BUCKETHEAD("铁桶僵尸", 4, BucketheadZombie::new),
    FLAG("旗帜僵尸", 2, FlagZombie::new),
    FOOTBALL("橄榄球僵尸", 5, FootballZombie::new),
    SCREENDOOR("铁门僵尸", 3, ScreenDoorZombie::new),
    POLEVAULTING("撑杆跳僵尸", 3, PoleVaultingZombie::new);

    public final String displayName;
    /** 相对威胁值，用于生存模式的难度奖励折算。 */
    public final int threat;
    private final BiFunction<Integer, Integer, Zombie> factory;

    ZombieType(String displayName, int threat, BiFunction<Integer, Integer, Zombie> factory) {
        this.displayName = displayName;
        this.threat = threat;
        this.factory = factory;
    }

    public Zombie create(int x, int y) {
        return factory.apply(x, y);
    }

    /** 关卡出怪序列里的数字编号 → 具体僵尸类型；越界时回落普通僵尸。 */
    public static ZombieType fromCode(int code) {
        ZombieType[] types = values();
        return code >= 0 && code < types.length ? types[code] : NORMAL;
    }
}
