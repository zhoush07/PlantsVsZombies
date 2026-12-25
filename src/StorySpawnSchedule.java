/** 主线五关：沿用原来的连续出怪节奏与半程/最终警报。 */
final class StorySpawnSchedule implements SpawnSchedule {
    private final Level level;
    private int spawnTime;

    StorySpawnSchedule(Level level) {
        this.level = level;
    }

    @Override public void tick(GameModel game, int elapsedMs) {
        spawnTime += elapsedMs;
        if (spawnTime >= level.spawnDelay(game.spawnedCount)
                && game.spawnedCount < level.totalZombies) {
            game.spawnZombie();
            spawnTime = 0;
            if (game.spawnedCount == level.totalZombies) {
                game.playSound(SoundEffect.FINAL_WAVE);
            } else if (game.spawnedCount == level.totalZombies / 2) {
                game.playSound(SoundEffect.WAVE);
            }
        }
    }

    @Override public int currentWaveNumber() { return 0; }
    @Override public int waveGapLeft() { return 0; }
}
