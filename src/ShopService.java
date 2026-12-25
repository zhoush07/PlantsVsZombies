import java.util.ArrayList;
import java.util.List;

/**
 * 戴夫商店的全部数值和购买规则。这里不依赖 Swing，界面只能调用 buy()，不能自行扣钱。
 * 商店是否开放、解锁进度只读 ProgressManager；金币和已购状态只在 RunState 里。
 */
public final class ShopService {
    /** 每 5 点剩余阳光折算 1 金币（原来的 1/10 偏慢）。基础金币按关卡难度在 Level 表里配置。 */
    public static final int SUNSHINE_PER_COIN = 5;
    public static final int BASE_SEED_SLOTS = 6;
    public static final int MAX_SEED_SLOTS = 7;
    public static final int RAKE_CHARGES_PER_PURCHASE = 3;

    public enum Product {
        EXTRA_SLOT("额外卡槽", 200),
        RAKE("草耙", 80),
        WALLNUT_AID("坚果愈合术", 200),
        TWIN_SUNFLOWER("双胞向日葵", 300),
        GATLING_PEA("机枪射手", 400);

        public final String displayName;
        public final int price;

        Product(String displayName, int price) {
            this.displayName = displayName;
            this.price = price;
        }
    }

    public enum Result {
        SUCCESS,
        LOCKED,
        ALREADY_OWNED,
        RAKE_IN_USE,
        NOT_ENOUGH_COINS
    }

    private ShopService() { }

    /** 商店在最高解锁进度达到 L1_3 后开放；不参考主菜单当前选中的关卡。 */
    public static boolean isShopUnlocked() {
        return ProgressManager.loadUnlocked().ordinal() >= Level.L1_3.ordinal();
    }

    /** 本局金币 = 关卡基础金币 + floor(剩余阳光 / 5)。 */
    public static int victoryCoinReward(Level level, int remainingSunshine) {
        return level.baseCoins + Math.max(0, remainingSunshine) / SUNSHINE_PER_COIN;
    }

    /** 结算时把奖励只发放一次到这份会话状态，并返回实际加上的数值。 */
    public static int grantVictoryReward(RunState run, Level level, int remainingSunshine) {
        int reward = victoryCoinReward(level, remainingSunshine);
        run.coins += reward;
        return reward;
    }

    /** 有效选卡上限：所有关卡基础 6 槽；买额外卡槽后本次运行全部关卡 7 槽。 */
    public static int effectiveSeedSlotLimit(RunState run) {
        return Math.min(MAX_SEED_SLOTS, BASE_SEED_SLOTS + (run.extraSlotBought ? 1 : 0));
    }

    /** 距离能买这件商品还差多少金币；已买或草耙仍有次数时为 0。 */
    public static int missingCoins(RunState run, Product product) {
        if (isOwnedOrInUse(run, product)) return 0;
        return Math.max(0, product.price - run.coins);
    }

    /** 一次性商品已买；草耙有剩余次数也算“当前不能/不用再买”。 */
    public static boolean isOwnedOrInUse(RunState run, Product product) {
        return switch (product) {
            case EXTRA_SLOT -> run.extraSlotBought;
            case WALLNUT_AID -> run.wallnutFirstAidOwned;
            case RAKE -> run.rakeCharges > 0;
            case TWIN_SUNFLOWER -> run.twinSunflowerOwned;
            case GATLING_PEA -> run.gatlingPeaOwned;
        };
    }

    /**
     * 本次运行时可以出现在选卡界面的植物：原版 17 张普通卡 + 已金币买断的商店专属植物。
     * 商店专属植物直接种在空地上，不覆盖/升级母体植物。
     */
    public static PlantType[] selectablePlants(RunState run) {
        List<PlantType> result = new ArrayList<>();
        for (PlantType type : PlantType.values()) {
            if (type.shopOnly && !isShopPlantOwned(run, type)) continue;
            result.add(type);
        }
        return result.toArray(new PlantType[0]);
    }

    private static boolean isShopPlantOwned(RunState run, PlantType type) {
        return switch (type) {
            case TWIN_SUNFLOWER -> run.twinSunflowerOwned;
            case GATLING_PEA -> run.gatlingPeaOwned;
            default -> !type.shopOnly;
        };
    }

    /**
     * 校验并执行一次购买。所有失败分支都在任何写入之前返回，保证状态完全不变。
     * 价格、购买上限和扣款只在这里处理。
     */
    public static Result buy(RunState run, Product product) {
        if (!isShopUnlocked()) return Result.LOCKED;

        if (product == Product.EXTRA_SLOT) {
            if (run.extraSlotBought) return Result.ALREADY_OWNED;
            if (run.coins < product.price) return Result.NOT_ENOUGH_COINS;
            run.coins -= product.price;
            run.extraSlotBought = true;
            return Result.SUCCESS;
        }

        if (product == Product.WALLNUT_AID) {
            if (run.wallnutFirstAidOwned) return Result.ALREADY_OWNED;
            if (run.coins < product.price) return Result.NOT_ENOUGH_COINS;
            run.coins -= product.price;
            run.wallnutFirstAidOwned = true;
            return Result.SUCCESS;
        }

        if (product == Product.TWIN_SUNFLOWER) {
            if (run.twinSunflowerOwned) return Result.ALREADY_OWNED;
            if (run.coins < product.price) return Result.NOT_ENOUGH_COINS;
            run.coins -= product.price;
            run.twinSunflowerOwned = true;
            return Result.SUCCESS;
        }

        if (product == Product.GATLING_PEA) {
            if (run.gatlingPeaOwned) return Result.ALREADY_OWNED;
            if (run.coins < product.price) return Result.NOT_ENOUGH_COINS;
            run.coins -= product.price;
            run.gatlingPeaOwned = true;
            return Result.SUCCESS;
        }

        // 草耙：只有次数为 0 时才能补货，每次固定给 3 次，避免超过上限。
        if (run.rakeCharges > 0) return Result.RAKE_IN_USE;
        if (run.coins < product.price) return Result.NOT_ENOUGH_COINS;
        run.coins -= product.price;
        run.rakeCharges = RAKE_CHARGES_PER_PURCHASE;
        return Result.SUCCESS;
    }
}
