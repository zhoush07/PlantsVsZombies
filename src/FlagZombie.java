public class FlagZombie extends Zombie {
    public FlagZombie(int x, int y) {
        super(x, y, 270, "graphics/Zombies/FlagZombie/0.gif");
    }

    @Override protected double baseSpeed() {
        return GameModel.CELL_W / 3.7;
    }
}
