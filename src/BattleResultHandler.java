/** 单场战斗的结算：胜利奖励只发一次，主线推进与生存不改进度在这里区分。 */
final class BattleResultHandler implements Runnable {
    private final Level level;
    private final Level nextLevel;
    private final RunState runState;
    private final GamePanel game;
    private final GameOverlay overlay;
    /** 主线胜利后的进度推进（解锁 + selectedLevel 前移）。 */
    private final Runnable onAdventureWin;
    private boolean settled;
    private int reward;

    BattleResultHandler(Level level, Level nextLevel, RunState runState, GamePanel game,
                        GameOverlay overlay, Runnable onAdventureWin) {
        this.level = level;
        this.nextLevel = nextLevel;
        this.runState = runState;
        this.game = game;
        this.overlay = overlay;
        this.onAdventureWin = onAdventureWin;
    }

    @Override public void run() {
        if (settled) return;
        settled = true;
        if (game.isWon()) {
            boolean wasShopUnlocked = ShopService.isShopUnlocked();
            if (!level.challenge) onAdventureWin.run();
            reward = ShopService.grantVictoryReward(runState, level, game.model().sunshine);
            boolean shopUnlockedNow = !wasShopUnlocked && ShopService.isShopUnlocked();
            overlay.showResult(true, nextLevel != null, game.resultLevelLine(),
                    game.resultScoreLine(),
                    "获得金币 +" + reward + "（剩余阳光 " + game.model().sunshine + "）",
                    shopUnlockedNow ? "戴夫的商店已解锁！回主菜单即可进入。"
                            : level.challenge ? "生存模式奖励已加入商店金币；不会改变冒险解锁进度。" : "");
        } else {
            overlay.showResult(false, nextLevel != null, game.resultLevelLine(),
                    game.resultScoreLine(), "本局未获得金币", "");
        }
    }
}
