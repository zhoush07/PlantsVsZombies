/** 出怪调度策略：主线连续出怪，生存模式按波次分批出怪。 */
public interface SpawnSchedule {
    /** 按经过毫秒推进调度，满足节奏时通知 GameModel 生成下一只僵尸。 */
    void tick(GameModel game, int elapsedMs);

    /** 当前波次（1-based）；连续模式返回0。 */
    int currentWaveNumber();

    /** 波间休整剩余毫秒；没有生存波次时为0。 */
    int waveGapLeft();

    static SpawnSchedule forLevel(Level level) {
        return level.challenge ? new WaveSpawnSchedule(level) : new StorySpawnSchedule(level);
    }
}
