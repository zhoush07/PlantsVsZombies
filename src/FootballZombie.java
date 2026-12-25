public class FootballZombie extends Zombie {
    private final GifAnimation helmetLostWalk =
            GifAnimation.load("graphics/Zombies/FootballZombie/FootballZombieOrnLost.gif");
    private final GifAnimation helmetLostAttack =
            GifAnimation.load("graphics/Zombies/FootballZombie/FootballZombieOrnLostAttack.gif");

    public FootballZombie(int x, int y) {
        super(x, y, 1670, "graphics/Zombies/FootballZombie/0.gif");
    }

    @Override protected double baseSpeed() {
        return GameModel.CELL_W / 2.5;
    }

    @Override protected GifAnimation armorLostWalk() {
        return helmetLostWalk;
    }

    @Override protected GifAnimation armorLostAttack() {
        return helmetLostAttack;
    }

    @Override protected String deathAnimationPath() {
        return isExploded()
                ? "graphics/Zombies/FootballZombie/BoomDie.gif"
                : "graphics/Zombies/FootballZombie/Die.gif";
    }
}
