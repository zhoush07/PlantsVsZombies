/** 咖啡豆：一次性植物，种在睡着的蘑菇上把它唤醒后消失；真正使用逻辑在 GameModel.handleClick。 */
public class CoffeeBean extends Plant {
    public CoffeeBean(int row, int col) {
        super(row, col, "graphics/Plants/CoffeeBean/0.gif");
    }

    @Override public void update(GameModel game, int elapsedMs) {
        // 咖啡豆不会留在草坪上。
    }
}
