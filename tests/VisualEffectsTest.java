public class VisualEffectsTest {
    public static void main(String[] args) {
        SoundManager.setMuted(true);
        GameModel game = new GameModel(Level.L1_1);
        game.sunshine = 1000;
        Plant puff = PlantType.PUFFSHROOM.create(0, 0);
        game.plants[0][0] = puff;
        if (!puff.isAsleep(game)) throw new RuntimeException("puff should sleep in day");
        game.selectedPlant = PlantType.COFFEEBEAN;
        int x = GameModel.GRID_X + GameModel.CELL_W / 2;
        int y = GameModel.GRID_Y + GameModel.CELL_H / 2;
        game.handleClick(x, y);
        if (!puff.isWakingUp()) throw new RuntimeException("waking animation not started");
        if (puff.isAwake()) throw new RuntimeException("puff woke immediately");
        if (!puff.isAsleep(game)) throw new RuntimeException("puff should still be asleep while waking");
        if (game.sunshine != 925) throw new RuntimeException("wrong sun: " + game.sunshine);
        if (game.cooldowns[PlantType.COFFEEBEAN.ordinal()] != 7500) throw new RuntimeException("wrong cooldown");
        if (game.effects.isEmpty()) throw new RuntimeException("coffee animation missing");
        boolean coffeeEffect = false;
        for (Effect effect : game.effects) {
            if (effect instanceof AnimationEffect) coffeeEffect = true;
        }
        if (!coffeeEffect) throw new RuntimeException("coffee AnimationEffect missing");
        game.selectedPlant = PlantType.COFFEEBEAN;
        game.handleClick(x, y);
        if (game.sunshine != 925) throw new RuntimeException("waking mushroom accepted a second coffee bean");
        for (int i = 0; i < 50; i++) puff.advanceAnimation(20);
        if (!puff.isAwake()) throw new RuntimeException("puff did not wake after animation");
        if (puff.isAsleep(game)) throw new RuntimeException("puff is still asleep");
        game.sunshine = 1000;
        game.selectedPlant = PlantType.PEA;
        game.handleClick(GameModel.GRID_X + 2 * GameModel.CELL_W + GameModel.CELL_W / 2,
                GameModel.GRID_Y + GameModel.CELL_H + GameModel.CELL_H / 2);
        if (game.plants[1][2] == null) throw new RuntimeException("peashooter not planted");
        boolean plantingEffect = false;
        for (Effect effect : game.effects) {
            if (effect instanceof PlantingEffect) plantingEffect = true;
        }
        if (!plantingEffect) throw new RuntimeException("planting animation missing");
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                300, 300, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        for (Effect effect : game.effects) {
            effect.update(40);
            effect.draw(g);
        }
        g.dispose();
        new EncyclopediaPanel(() -> {});
        new SeedChooserPanel(Level.L1_1, seeds -> {}, () -> {});
        System.out.println("Visual effects smoke test OK");
    }
}


