/**
 * 一次程序运行（一个 GameController 实例）内的商店状态。
 * 不写入任何文件、没有静态可变字段；重新启动程序自然清零。
 */
public class RunState {
    public int coins = 0;
    public boolean extraSlotBought = false;
    /** 当前还剩几次草耙补给；每买一次 +3，每开始一局 -1。 */
    public int rakeCharges = 0;
    public boolean wallnutFirstAidOwned = false;
    /** 商店专属植物：金币买断后，本次运行内选卡界面会出现对应的新卡。 */
    public boolean twinSunflowerOwned = false;
    public boolean gatlingPeaOwned = false;

    /** 清空存档时同时把本次运行的商店状态归零。 */
    public void reset() {
        coins = 0;
        extraSlotBought = false;
        rakeCharges = 0;
        wallnutFirstAidOwned = false;
        twinSunflowerOwned = false;
        gatlingPeaOwned = false;
    }
}
