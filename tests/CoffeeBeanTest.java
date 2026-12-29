public class CoffeeBeanTest {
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
        game.handleClick(x, y); for(int wi=0; wi<50; wi++) puff.advanceAnimation(20);
        if (!puff.isAwake()) throw new RuntimeException("puff was not woken");
        if (puff.isAsleep(game)) throw new RuntimeException("puff is still asleep");
        if (game.sunshine != 925) throw new RuntimeException("wrong sun: " + game.sunshine);
        if (game.cooldowns[PlantType.COFFEEBEAN.ordinal()] != 7500) throw new RuntimeException("wrong cooldown");
        if (game.selectedPlant != null) throw new RuntimeException("selection not cleared");
        if (game.effects.isEmpty()) throw new RuntimeException("coffee bean effect missing");
        game.sunshine = 1000;
        game.selectedPlant = PlantType.COFFEEBEAN;
        game.handleClick(GameModel.GRID_X + GameModel.CELL_W + GameModel.CELL_W / 2, y);
        if (game.sunshine != 1000) throw new RuntimeException("empty tile consumed sun");
        if (game.selectedPlant != PlantType.COFFEEBEAN) throw new RuntimeException("invalid target cleared selection");
        new EncyclopediaPanel(() -> {});
        new SeedChooserPanel(Level.L1_1, seeds -> {}, () -> {});
        if (PlantType.standardValues().length != 17 || PlantType.values().length != 19) throw new RuntimeException("unexpected plant count");
        System.out.println("CoffeeBean smoke test OK");
    }
}
