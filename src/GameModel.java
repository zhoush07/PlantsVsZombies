import java.awt.Rectangle;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** 管理游戏规则和场上对象，不负责 Swing 窗口。 */
public class GameModel {
    public static final int WIDTH = 1120, HEIGHT = 480;
    public static final int ROWS = 5, COLS = 9;
    public static final int GRID_X = 210, GRID_Y = 80, CELL_W = 65, CELL_H = 75;
    public static final int STEP = 20;
    /** 僵尸身体中心走到这个 x 就算进屋。数字越小 = 判负越晚。 */
    public static final int HOUSE_X = GRID_X;
    /** 草耙固定放在草坪从右往左第二列、中间一行。 */
    public static final int RAKE_ROW = 2;
    public static final int RAKE_COL = 7;
    public static final int RAKE_X = GRID_X + RAKE_COL * CELL_W;
    public static final int RAKE_Y = plantY(RAKE_ROW);
    public static final int RAKE_DAMAGE = 1800;
    private static final BufferedImage RAKE_IMAGE =
            Assets.load("graphics/Screen/ShopRake.png");
    final Level level;
    /** 音频端口：默认委托 SoundManager，可在测试/其它前端注入假实现。 */
    final AudioPort audio;
    /** 出怪策略：主线连续、生存按波次。 */
    final SpawnSchedule spawnSchedule;
    /** 本局玩家带进场的植物（卡池）。 */
    final PlantType[] allowedPlants;
    /** 开战那一刻生成的只读道具快照；GameModel 从不访问 RunState 或存档。 */
    final BattleModifiers modifiers;
    /** 本局草耙还没被触发（它有图形、也只生效一次）。 */
    boolean rakeActive;
    boolean won;

    public GameModel() { this(Level.L1_1); }
    public GameModel(Level level) { this(level, PlantType.standardValues()); }
    public GameModel(Level level, PlantType[] allowedPlants) {
        this(level, allowedPlants, BattleModifiers.NONE);
    }
    public GameModel(Level level, PlantType[] allowedPlants, BattleModifiers modifiers) {
        this(level, allowedPlants, modifiers, AudioPort.system());
    }
    public GameModel(Level level, PlantType[] allowedPlants, BattleModifiers modifiers,
                     AudioPort audio) {
        this.level = level;
        this.audio = audio == null ? AudioPort.system() : audio;
        this.spawnSchedule = SpawnSchedule.forLevel(level);
        this.allowedPlants = allowedPlants.clone();
        this.modifiers = modifiers == null ? BattleModifiers.NONE : modifiers;
        this.rakeActive = this.modifiers.hasRake();
        sunshine = level.initialSun;
        for (int row = 0; row < ROWS; row++) {
            mowers[row] = new LawnMower(row);
        }
        if (level.challenge) {
            tip = "生存模式 · 第 1 / " + level.waveCount + " 波即将来袭，快布防！";
        }
    }

    final Plant[][] plants = new Plant[ROWS][COLS];
    final List<Enemy> enemies = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final List<Sun> suns = new ArrayList<>();
    final List<Blast> blasts = new ArrayList<>();
    final List<Effect> effects = new ArrayList<>();
    /** 5 台割草机，一行一台。 */
    final LawnMower[] mowers = new LawnMower[ROWS];
    final int[] cooldowns = new int[PlantType.values().length];
    private final Random random = new Random();
    PlantType selectedPlant;
    boolean shovelSelected, gameOver;
    /** spawnedCount 是出怪生成进度；appearedCount 只统计真正进入当前可见视口的僵尸（HUD 的“出场”）。 */
    int sunshine, spawnedCount, appearedCount, defeatedCount;
    /** 当前窗口实际可见的 world-x 区间，由 GamePanel 按缩放后的视口同步。 */
    int visibleLeft, visibleRight = WIDTH;
    int skySunTime;
    String tip = "先选择植物卡片，再点击草坪格子";

    public static int plantY(int row) { return GRID_Y + row * CELL_H + 5; }
    /** 生存模式当前波次（1-based）；主线返回0（不显示波次）。 */
    public int currentWaveNumber() { return spawnSchedule.currentWaveNumber(); }
    /** 当前波间休整剩余毫秒；主线为0。 */
    public int waveGapLeft() { return spawnSchedule.waveGapLeft(); }
    void playSound(SoundEffect cue) { audio.play(cue); }
    public void selectShovel() {
        if (gameOver) return;
        shovelSelected = !shovelSelected;
        selectedPlant = null;
        tip = shovelSelected ? "点击植物将其铲除，不返还阳光" : "已取消铲子";
    }
    public void addShot(int row, Bullet bullet) {
        bullet.attachAudio(audio);
        shots.add(new Shot(row, bullet));
        playSound(SoundEffect.SHOOT);
    }
    public void addSun(int x, int y) { addSun(x, y, 25); }
    public void addSun(int x, int y, int value) { suns.add(new Sun(x, y, value)); }
    public boolean hasTarget(int row, int muzzleX) {
        return enemies.stream().anyMatch(
                e -> e.row == row
                        && !e.zombie.isDead()
                        && isOnScreen(e.zombie)
                        && e.zombie.getBounds().getMaxX() >= muzzleX);
    }

    /** 本行前方 maxDistance 像素内有没有僵尸。小喷菇用它限制射程。 */
    public boolean hasTargetWithin(int row, int muzzleX, int maxDistance) {
        return enemies.stream().anyMatch(
                e -> e.row == row
                        && !e.zombie.isDead()
                        && isOnScreen(e.zombie)
                        && e.zombie.getBounds().getMaxX() >= muzzleX
                        && e.zombie.getBounds().getX() <= muzzleX + maxDistance);
    }

    /**
     * 当前窗口缩放到 cover 后，僵尸是否真的交叠可见视口。
     * 默认整张世界可见；只有 GamePanel 才收窄成真实屏幕边界。
     */
    public boolean isOnScreen(Zombie zombie) {
        Rectangle bounds = zombie.getBounds();
        return bounds.getMaxX() > visibleLeft && bounds.getMinX() < visibleRight;
    }

    void setVisibleWorld(int left, int right) {
        visibleLeft = Math.max(0, Math.min(WIDTH, left));
        visibleRight = Math.max(visibleLeft, Math.min(WIDTH, right));
    }

    /** 找同一行里离 centerX 最近的一只活僵尸，找不到返回 null。 */
    public Zombie enemyNear(int row, int centerX, int range) {
        Zombie found = null;
        double best = Double.MAX_VALUE;
        for (Enemy enemy : enemies) {
            if (enemy.row != row || enemy.zombie.isDead()) {
                continue;
            }
            if (!isOnScreen(enemy.zombie)) {
                continue;
            }
            double distance = Math.abs(enemy.zombie.getBounds().getCenterX() - centerX);
            if (distance <= range && distance < best) {
                best = distance;
                found = enemy.zombie;
            }
        }
        return found;
    }

    public boolean hasNearbyEnemy(int row, int centerX, int range) {
        return enemyNear(row, centerX, range) != null;
    }

    /** 还有割草机在场上冲。 */
    public boolean mowersBusy() {
        for (LawnMower mower : mowers) {
            if (mower.isRunning()) {
                return true;
            }
        }
        return false;
    }

    public void removePlant(Plant plant) {
        if (plants[plant.row][plant.col] == plant) plants[plant.row][plant.col] = null;
    }
    /** 给 GamePanel 画场上的草耙（触发后不再显示）。 */
    void drawRake(Graphics g) {
        if (rakeActive) {
            g.drawImage(RAKE_IMAGE, RAKE_X, RAKE_Y, RAKE_IMAGE.getWidth(), RAKE_IMAGE.getHeight(), null);
        }
    }
    static Rectangle rakeBounds() {
        return new Rectangle(RAKE_X, RAKE_Y, RAKE_IMAGE.getWidth(), RAKE_IMAGE.getHeight());
    }
    /** 当前选中的坚果墙点这个格子时，是否满足“受损且仍为坚果墙”的愈合条件。 */
    boolean isWallnutHealTarget(int row, int col) {
        Plant target = plants[row][col];
        return modifiers.hasWallnutFirstAid()
                && target instanceof WallNut
                && target.getHealth() > 0
                && target.getHealth() < WallNut.FULL_HEALTH;
    }
    public void explode(int row, int centerX, int centerY, int rowRange, int range) {
        for (Enemy enemy : enemies) {
            if (!enemy.zombie.isDead() && isOnScreen(enemy.zombie)
                    && Math.abs(enemy.row - row) <= rowRange
                    && Math.abs(enemy.zombie.getBounds().getCenterX() - centerX) <= range) {
                enemy.zombie.takeDamage(1800);
            }
        }
        blasts.add(new Blast(centerX, centerY, range, rowRange == 0 ? 35 : CELL_H + 35));
    }
    private void finishGame(String message) {
        gameOver = true;
        won = defeatedCount == level.totalZombies;
        audio.setMusicEnabled(false);
        playSound(won ? SoundEffect.WIN : SoundEffect.LOSE);
        selectedPlant = null;
        shovelSelected = false;
        tip = message + " 点击“重新开始”再玩一局，或返回主菜单。";
    }


    public void selectPlant(PlantType type) {
        if (gameOver) {
            return;
        }

        shovelSelected = false;

        if (selectedPlant == type) {
            selectedPlant = null;
            tip = "已取消选择";
        } else if (cooldowns[type.ordinal()] > 0) {
            selectedPlant = null;
            tip = type.displayName + "还在冷却";
        } else if (sunshine < type.cost) {
            selectedPlant = null;
            tip = "阳光不足，需要 " + type.cost + " 阳光";
        } else {
            selectedPlant = type;
            if (type == PlantType.WALLNUT && modifiers.hasWallnutFirstAid()) {
                tip = "已选择坚果墙：点空格种植，或点受损坚果墙使用坚果愈合术";
            } else if (type == PlantType.COFFEEBEAN) {
                tip = "已选择" + type.displayName + "，请点击睡着的蘑菇";
            } else {
                tip = "已选择" + type.displayName + "，请点击空格子";
            }
            playSound(SoundEffect.CARD_LIFT);
        }



    }

    public void handleClick(int x, int y) {
        if (gameOver) {
            return;
        }

        // 无论是否选择了植物或铲子，都可以收集阳光
        Iterator<Sun> sunIterator = suns.iterator();

        while (sunIterator.hasNext()) {
            Sun sun = sunIterator.next();

            if (sun.contains(x, y)) {
                sunshine += sun.value;
                playSound(SoundEffect.SUN);
                sunIterator.remove();
                tip = "阳光 +" + sun.value;
                return;
            }
        }

        Rectangle lawn = new Rectangle(
                GRID_X, GRID_Y, COLS * CELL_W, ROWS * CELL_H);

        if (!lawn.contains(x, y)) {
            selectedPlant = null;
            shovelSelected = false;
            tip = "已取消选择";
            return;
        }

        int row = (y - GRID_Y) / CELL_H;
        int col = (x - GRID_X) / CELL_W;

        if (shovelSelected) {
            if (plants[row][col] == null) {
                tip = "这里没有植物";
            } else {
                plants[row][col] = null;
                shovelSelected = false;
                tip = "植物已移除，不返还阳光";
                playSound(SoundEffect.SHOVEL);
            }
            return;
        }

        if (selectedPlant == null) {
            tip = "请先选择植物卡片";
            return;
        }

        if (selectedPlant == PlantType.COFFEEBEAN) {
            Plant target = plants[row][col];
            if (target == null || target.isDead()
                    || !target.isAsleep(this) || target.isWakingUp()) {
                tip = "咖啡豆只能种在睡着的蘑菇上";
                return;
            }
            if (cooldowns[selectedPlant.ordinal()] > 0) {
                tip = "这张植物卡片还在冷却";
                return;
            }
            if (sunshine < selectedPlant.cost) {
                tip = "阳光不足";
                return;
            }
            target.startWakingUp(1000);
            sunshine -= selectedPlant.cost;
            cooldowns[selectedPlant.ordinal()] = selectedPlant.cooldown;
            effects.add(new AnimationEffect(
                    "graphics/Plants/CoffeeBean/CoffeeBeanCrumble.gif",
                    target.getX() + 14, plantY(row) - 20, 37, 102));
            playSound(SoundEffect.COFFEE);
            tip = "咖啡豆正在唤醒" + (target.type == null ? "蘑菇" : target.type.displayName);
            selectedPlant = null;
            return;
        }

        // 坚果愈合术：用新坚果墙覆盖受损的同格坚果，消耗、冷却、效果与普通种植完全一致。
        if (selectedPlant == PlantType.WALLNUT && isWallnutHealTarget(row, col)) {
            if (cooldowns[selectedPlant.ordinal()] > 0) {
                tip = "这张植物卡片还在冷却";
                return;
            }
            if (sunshine < selectedPlant.cost) {
                tip = "阳光不足";
                return;
            }
            Plant repaired = selectedPlant.create(row, col);
            plants[row][col] = repaired;
            sunshine -= selectedPlant.cost;
            playSound(SoundEffect.PLANT);
            cooldowns[selectedPlant.ordinal()] = selectedPlant.cooldown;
            effects.add(new PlantingEffect(repaired.getX(), plantY(row)));
            selectedPlant = null;
            tip = "坚果愈合术生效：坚果墙已恢复到 4000 生命值";
            return;
        }

        if (plants[row][col] != null) {
            tip = "这个格子已经有植物";
            return;
        }

        if (cooldowns[selectedPlant.ordinal()] > 0) {
            tip = "这张植物卡片还在冷却";
            return;
        }

        if (sunshine < selectedPlant.cost) {
            tip = "阳光不足";
            return;
        }

        PlantType type = selectedPlant;
        Plant plant = type.create(row, col);
        plants[row][col] = plant;
        sunshine -= type.cost;
        playSound(SoundEffect.PLANT);
        cooldowns[type.ordinal()] = type.cooldown;
        effects.add(new PlantingEffect(plant.getX(), plantY(row)));
        selectedPlant = null;

        tip = type.displayName + "种植成功";
    }

    // 只检查同一行，优先寻找右侧遇到的植物
    private Plant findBlockingPlant(Enemy enemy) {
        double zombieX = enemy.zombie.getBounds().getX();

        for (int col = COLS - 1; col >= 0; col--) {
            Plant plant = plants[enemy.row][col];

            if (plant != null
                    && !plant.isDead()
                    && plant.blocksZombies()
                    && zombieX <= plant.getX() + 30
                    && zombieX + 85 >= plant.getX()) {
                return plant;
            }
        }

        return null;
    }

    public void update() {
        effects.removeIf(effect -> { effect.update(STEP); return effect.isFinished(); });
        blasts.removeIf(blast -> { blast.age += STEP; return blast.isFinished(); });
        // 割草机永远要冲完，哪怕这一局已经结束
        for (LawnMower mower : mowers) {
            mower.update(this, STEP);
        }
        if (gameOver) {

            return;
        }

        // 卡片冷却倒计时
        for (int i = 0; i < cooldowns.length; i++) {
            cooldowns[i] = Math.max(0, cooldowns[i] - STEP);
        }

        // 先清理旧阳光
        Iterator<Sun> sunIterator = suns.iterator();
        while (sunIterator.hasNext()) {
            Sun sun = sunIterator.next();
            sun.age += STEP;
            if (sun.age >= 12000) {
                sunIterator.remove();
            }
        }

        // 自然出现的阳光（夜晚不会从天上掉）
        if (!level.night) {
            skySunTime += STEP;
            if (skySunTime >= 10000) {
                suns.add(new Sun(
                        GRID_X + random.nextInt(540),
                        GRID_Y + random.nextInt(320)));
                skySunTime = 0;
            }
        }

        // 出怪节奏由关卡对应的策略负责（主线连续 / 生存分波）。
        spawnSchedule.tick(this, STEP);

        // 出场计数只统计已经真正进入可见视口的僵尸；生成队列仍由 spawnedCount 控制。
        for (Enemy enemy : enemies) {
            if (!enemy.appeared && isOnScreen(enemy.zombie)) {
                enemy.appeared = true;
                appearedCount++;
            }
        }

        // 割草机：僵尸走到草坪最左边就启动
        for (Enemy enemy : enemies) {
            if (!enemy.zombie.isDead()
                    && LawnMower.reachedTrigger(enemy.zombie.getBounds().getX())) {
                mowers[enemy.row].start(audio);
            }
        }

        // 更新每一株植物
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Plant plant = plants[row][col];
                if (plant != null) {
                    plant.advanceAnimation(STEP);
                    plant.update(this, STEP);
                }
            }
        }

        for (Enemy enemy : enemies) {
            if (enemy.zombie.isDead()) {
                continue;
            }

            Plant target = findBlockingPlant(enemy);

            // 找到植物就啃咬，否则向左移动
            enemy.zombie.update(target, STEP);

            // 被吃掉的植物从格子中移除
            if (target != null && target.isDead()) {
                effects.add(target.deathEffect());
                removePlant(target);
            }
        }

        for (Shot shot : shots) {
            shot.bullet.move();
        }

        // 子弹只检测同一行的僵尸
        Iterator<Shot> shotIterator = shots.iterator();

        while (shotIterator.hasNext()) {
            Shot shot = shotIterator.next();

            if (shot.bullet.isOffScreen()) {
                shotIterator.remove();
                continue;
            }

            for (Enemy enemy : enemies) {
                if (enemy.row == shot.row
                        && !enemy.zombie.isDead()
                        && shot.bullet.getBounds().intersects(
                        enemy.zombie.getBounds())) {

                    shot.bullet.hit(enemy.zombie);
                    effects.add(shot.bullet.hitEffect());
                    shotIterator.remove();
                    break;
                }
            }
        }

        // 草耙：任意活僵尸走到这一格、碰到可见草耙时，受到 1800 伤害；草耙立即消失，一局只触发一次。
        if (rakeActive) {
            Rectangle rake = rakeBounds();
            for (Enemy enemy : enemies) {
                if (enemy.row == RAKE_ROW && !enemy.zombie.isDead()
                        && enemy.zombie.getBounds().intersects(rake)) {
                    enemy.zombie.takeDamage(RAKE_DAMAGE);
                    rakeActive = false;
                    tip = "草耙触发！对僵尸造成 1800 点伤害";
                    break;
                }
            }
        }

        Iterator<Enemy> enemyIterator = enemies.iterator();
        while (enemyIterator.hasNext()) {
            Enemy enemy = enemyIterator.next();

            if (enemy.zombie.isDead()) {
                // 被大嘴花吞掉的僵尸直接消失，不留下死亡/灰烬动画。
                if (!enemy.zombie.isEaten()) {
                    effects.add(enemy.zombie.deathEffect());
                }
                enemyIterator.remove();
                defeatedCount++;
            }
        }

        // 只有这一行的割草机已经用掉了，僵尸进屋才算输
        for (Enemy enemy : enemies) {
            if (enemy.zombie.hasReachedHouse() && mowers[enemy.row].used) {
                finishGame("游戏失败！有僵尸进入了房子。");
                return;
            }
        }

        if (spawnedCount == level.totalZombies && enemies.isEmpty() && !mowersBusy()) {
            finishGame("游戏胜利！全部僵尸已消灭。");
        }
    }

    /** 从当前关卡出怪序列取出下一只僵尸并放进随机行；草耙局仍保证第一只走草耙行。 */
    void spawnZombie() {
        int row = random.nextInt(ROWS);
        if (spawnedCount == 0 && rakeActive) {
            row = RAKE_ROW;
        }

        // 僵尸脚底与这一行的植物对齐
        int zombieY = plantY(row) - 45;
        Zombie zombie = ZombieType.fromCode(level.zombieKind(spawnedCount)).create(1000, zombieY);
        zombie.attachAudio(audio);
        enemies.add(new Enemy(row, zombie));
        spawnedCount++;
    }

}
