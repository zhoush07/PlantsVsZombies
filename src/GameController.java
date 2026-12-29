import javax.swing.*;
import java.awt.*;

/**
 * 管理菜单和游戏之间的切换。
 * 每次重新开始，都创建全新的一局。
 */
public class GameController extends JPanel {
    private GamePanel currentGame;
    /** 本次程序运行内的商店/金币状态；控制器不重建，所以切界面不会丢。 */
    private final RunState runState = new RunState();
    private Level selectedLevel = ProgressManager.loadUnlocked();
    /** 生存模式当前待开战的动态关卡；主线流程时保持 null。 */
    private Level challengeLevel;
    /** 上一次保存的生存配置，重新进入配置界面时继续沿用。 */
    private ChallengeConfig challengeDraft = ChallengeConfig.initial();
    private static final String[] SPEED_LABELS = {"1x", "1.25x", "1.5x", "2x", "4x"};
    private static final double[] SPEED_VALUES = {1, 1.25, 1.5, 2, 4};
    private double gameSpeed = 1;
    private int speedIndex = 0;

    private JToggleButton muteButton() {
        PvzToggleButton mute = new PvzToggleButton("声音：开", UiTheme.Kind.WOOD);
        mute.setSelected(SoundManager.isMuted());
        mute.setText(SoundManager.isMuted() ? "声音：关" : "声音：开");
        mute.addActionListener(e -> {
            SoundManager.setMuted(mute.isSelected());
            mute.setText(mute.isSelected() ? "声音：关" : "声音：开");
        });
        return mute;
    }

    public void showEncyclopedia() {
        closeCurrentGame();
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        add(new EncyclopediaPanel(this::showMenu), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /** 商城的全屏面板与图鉴一样由控制器切换；返回主菜单不会重建 RunState。 */
    public void showShop() {
        // 商店是否开放只看持久进度；未解锁时即使误调这个方法也回主菜单。
        if (!ShopService.isShopUnlocked()) {
            showMenu();
            return;
        }
        closeCurrentGame();
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        add(new ShopPanel(runState, this::showMenu), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    public GameController() {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(1120, 650));
        SoundManager.preload();
        showMenu();
    }

    private void closeCurrentGame() {
        if (currentGame != null) {
            currentGame.stopGame();
            currentGame = null;
        }

        removeAll();
    }

    public void showMenu() {
        closeCurrentGame();
        challengeLevel = null;
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        SoundManager.setMusic(SoundManager.MUSIC_DAY);
        add(new MainMenuPanel(this::showLevelIntro, this::showEncyclopedia, selectedLevel,
                level -> selectedLevel = level, runState, this::showShop,
                this::showChallengeSetup, this::clearSave), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /** 主菜单“清空存档”：同时清掉磁盘进度和本次运行的商店/金币等会话状态。 */
    public void clearSave() {
        ProgressManager.clear();
        runState.reset();
        selectedLevel = Level.L1_1;
        challengeDraft = ChallengeConfig.initial();
        showMenu();
    }

    /** 主菜单“生存模式”入口（与商店同期解锁）。 */
    public void showChallengeSetup() {
        if (!ShopService.isShopUnlocked()) {
            showMenu();
            return;
        }
        closeCurrentGame();
        challengeLevel = null;
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        SoundManager.setMusic(SoundManager.MUSIC_DAY);
        add(new ChallengeSetupPanel(challengeDraft, this::beginChallenge, this::showMenu),
                BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /** 配置确认：保存草稿、生成动态关卡并进入选卡。 */
    public void beginChallenge(ChallengeConfig config) {
        challengeDraft = config;
        challengeLevel = config.toLevel();
        showChooser();
    }

    /**
     * 点“冒险”或通关后的“下一关”：先听戴夫碎碎念，再进选卡。
     */
    public void showLevelIntro() {
        closeCurrentGame();
        challengeLevel = null;
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        SoundManager.setMusic(SoundManager.MUSIC_DAY);
        add(new DaveIntroPanel(selectedLevel, ShopService.effectiveSeedSlotLimit(runState),
                this::showChooser), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /**
     * 戴夫介绍完（或测试直接调用）后，真正进入选卡界面。
     */
    public void showChooser() {
        closeCurrentGame();
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        SoundManager.setMusic(SoundManager.MUSIC_DAY);
        Level chooserLevel = challengeLevel != null ? challengeLevel : selectedLevel;
        add(new SeedChooserPanel(chooserLevel, this::startGame, this::showMenu,
                ShopService.effectiveSeedSlotLimit(runState),
                ShopService.selectablePlants(runState)), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    public void startGame(PlantType[] seeds) {
        Level level = challengeLevel != null ? challengeLevel : selectedLevel;
        startWith(level, seeds, newBattleGame(level, seeds));
    }

    /**
     * 每次新建一局（开战、重新开始、失败重试）都经过这里：
     * 有草耙次数就先扣 1 次并放进本局只读快照；坚果愈合术状态同一时刻快照。
     */
    private GamePanel newBattleGame(Level level, PlantType[] seeds) {
        boolean hasRake = false;
        if (runState.rakeCharges > 0) {
            runState.rakeCharges--;
            hasRake = true;
        }
        BattleModifiers modifiers = new BattleModifiers(hasRake, runState.wallnutFirstAidOwned);
        return new GamePanel(level, seeds, modifiers);
    }


    private void startWith(Level level, PlantType[] seeds, GamePanel game) {
        closeCurrentGame();
        if (level.challenge) challengeLevel = level;
        else selectedLevel = level;
        SoundManager.setPaused(false);
        SoundManager.setMusicEnabled(true);
        SoundManager.setMusic(level.night ? SoundManager.MUSIC_NIGHT : SoundManager.MUSIC_DAY);
        SoundManager.play(SoundEffect.READY);
        game.setSpeed(gameSpeed);
        Level nextLevel = level.next();
        currentGame = game;

        GameOverlay overlay = new GameOverlay(
                () -> startWith(level, seeds, newBattleGame(level, seeds)), this::showMenu);
        overlay.setNextAction(() -> {
            if (nextLevel != null) {
                selectedLevel = nextLevel;
                showLevelIntro();
            }
        });
        overlay.setAlmanacAction(this::showEncyclopedia);
        overlay.setSpeedAction(value -> {
            gameSpeed = value;
            game.setSpeed(value);
        });
        overlay.setContinueAction(() -> {
            game.setPaused(false);
            overlay.hideMenu();
        });

        JButton menuButton = new TombstoneButton("菜单");
        menuButton.addActionListener(e -> {
            if (game.isPaused()) return;
            SoundManager.play(SoundEffect.PAUSE);
            game.setPaused(true);
            // 背景音乐不暂停，拖动音量滑块时能马上听到变化。
            overlay.showOptions(gameSpeed);
        });

        game.setOnFinished(new BattleResultHandler(level, nextLevel, runState, game, overlay, () -> {
            ProgressManager.unlock(level);
            if (nextLevel != null) selectedLevel = nextLevel;
        }));
        JPanel bank = game.getToolbar();
        JLayeredPane stage = new JLayeredPane() {
            @Override
            public void doLayout() {
                game.setBounds(0, 0, getWidth(), getHeight());
                bank.setBounds(GamePanel.HUD_BANK_X, GamePanel.HUD_BANK_Y,
                        GamePanel.HUD_BANK_W, GamePanel.HUD_BANK_H);
                menuButton.setBounds(GamePanel.menuButtonBounds(getWidth()));
                overlay.setBounds(0, 0, getWidth(), getHeight());
            }
        };
        stage.setPreferredSize(new Dimension(GameModel.WIDTH, GameModel.HEIGHT));
        stage.add(game, JLayeredPane.DEFAULT_LAYER);
        stage.add(bank, JLayeredPane.PALETTE_LAYER);
        stage.add(menuButton, JLayeredPane.PALETTE_LAYER);
        stage.add(overlay, JLayeredPane.MODAL_LAYER);
        add(stage, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}
