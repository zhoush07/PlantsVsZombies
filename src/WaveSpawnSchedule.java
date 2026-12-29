/** 生存模式：按 WaveSize 分批生成，每波生成完后休整，不要求上一波已清场。 */
final class WaveSpawnSchedule implements SpawnSchedule {
    private final Level level;
    private int spawnTime;
    int waveIndex, waveSpawned, waveGapLeft;

    WaveSpawnSchedule(Level level) {
        this.level = level;
    }

    @Override public void tick(GameModel game, int elapsedMs) {
        if (game.spawnedCount >= level.totalZombies) return;

        if (waveGapLeft > 0) {
            waveGapLeft -= elapsedMs;
            if (waveGapLeft <= 0) {
                waveGapLeft = 0;
                // 休整结束直接开始下一波第一只，不再额外等一个普通出怪间隔。
                spawnTime = level.spawnDelay(game.spawnedCount);
                game.tip = "第 " + (waveIndex + 1) + " / " + level.waveCount + " 波来袭！";
                game.playSound(SoundEffect.WAVE);
            }
            return;
        }

        spawnTime += elapsedMs;
        if (spawnTime >= level.spawnDelay(game.spawnedCount)) {
            game.spawnZombie();
            waveSpawned++;
            spawnTime = 0;

            if (waveSpawned >= level.waveSize(waveIndex)) {
                if (waveIndex + 1 < level.waveCount) {
                    int finished = waveIndex + 1;
                    waveIndex++;
                    waveSpawned = 0;
                    waveGapLeft = level.waveGapMs;
                    game.tip = "第 " + finished + " 波僵尸全部出现，休整 "
                            + (level.waveGapMs / 1000f) + " 秒…";
                } else {
                    game.playSound(SoundEffect.FINAL_WAVE);
                    game.tip = "最后一波僵尸来了！";
                }
            }
        }
    }

    @Override public int currentWaveNumber() { return waveIndex + 1; }
    @Override public int waveGapLeft() { return waveGapLeft; }
}
