public class PoleVaultingZombie extends Zombie {
    // 跳跃用的两段动画（和行走动画同画布尺寸 348×218）
    private final GifAnimation jump1 =
            GifAnimation.load("graphics/Zombies/PoleVaultingZombie/PoleVaultingZombieJump.gif");
    private final GifAnimation jump2 =
            GifAnimation.load("graphics/Zombies/PoleVaultingZombie/PoleVaultingZombieJump2.gif");

    private boolean vaulted;          // 已经跳过（杆子没了）
    public boolean isVaulted() {
        return vaulted;
    }

    public void setVaulted(boolean value) {
        vaulted = value;
    }

    private boolean jumping;          // 正在跳
    private int jumpTime;
    private int jumpDuration;
    private double jumpFromX, jumpToX;

    public PoleVaultingZombie(int x, int y) {
        super(x, y, 500, "graphics/Zombies/PoleVaultingZombie/0.gif");
    }

    @Override protected int drawWidth() {
        return 178;
    }

    @Override protected int drawHeight() {
        return 167;
    }

    @Override protected int drawOffsetX() {
        return -75;
    }

    @Override protected double baseSpeed() {
        return vaulted ? GameModel.CELL_W / 4.7 : GameModel.CELL_W / 2.5;
    }

    @Override protected boolean hasArmor() {
        return false;
    }

    @Override protected String deathAnimationPath() {
        return isExploded()
                ? "graphics/Zombies/PoleVaultingZombie/BoomDie.gif"
                : "graphics/Zombies/PoleVaultingZombie/PoleVaultingZombieDie.gif";
    }

    @Override protected GifAnimation drawAnimation() {
        if (jumping) {
            return jumpTime < jump1.getDuration() ? jump1 : jump2;
        }
        return super.drawAnimation();
    }

    @Override protected long drawAnimationTime() {
        if (jumping) {
            return jumpTime < jump1.getDuration()
                    ? jumpTime
                    : jumpTime - jump1.getDuration();
        }
        return super.drawAnimationTime();
    }

    @Override public void update(Plant plant, int elapsedMs) {
        if (jumping) {
            jumpTime += elapsedMs;
            double progress = Math.min(1.0, jumpTime / (double) jumpDuration);
            jumpTo(jumpFromX + (jumpToX - jumpFromX) * progress);
            if (jumpTime >= jumpDuration) {
                jumping = false;
                vaulted = true;
                jumpTo(jumpToX);
            }
            return;
        }

        if (!vaulted && plant != null && plant.blocksZombies()) {
            jumping = true;
            jumpTime = 0;
            jumpFromX = getX();
            jumpToX = plant.getX() - 90;
            jumpDuration = jump1.getDuration() + jump2.getDuration();
            audio.play(SoundEffect.VAULT);
            return;
        }

        super.update(plant, elapsedMs);
    }
}
