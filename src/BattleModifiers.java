/** 开战那一刻从 RunState 生成的道具快照；本局不会反向修改商店状态。 */
public record BattleModifiers(boolean hasRake, boolean hasWallnutFirstAid) {
    public static final BattleModifiers NONE = new BattleModifiers(false, false);
}
