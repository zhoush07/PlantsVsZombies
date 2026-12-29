/** 游戏内可播放的音效提示；与具体播放实现（SoundManager）解耦。 */
public enum SoundEffect {
    CLICK("buttonclick"),
    CARD_LIFT("seedlift"),
    PLANT("plant1"),
    COFFEE("coffee"),
    SHOVEL("shovel"),
    SHOOT("shoop"),
    SPLAT("splat1"),
    BITE("chomp"),
    BOOM("explosion"),
    CHERRY("cherrybomb"),
    JALAPENO("jalapeno"),
    POTATO("potato_mine"),
    FREEZE("frozen"),
    ARMOR_HIT("shieldhit"),
    LAWNMOWER("lawnmower"),
    VAULT("polevault"),
    WAVE("hugewave"),
    FINAL_WAVE("finalwave"),
    READY("readysetplant"),
    DAVE1("crazydaveshort1"),
    DAVE2("crazydaveshort2"),
    DAVE3("crazydaveshort3"),
    PAUSE("pause"),
    SQUASH("squash_hmm"),
    WIN("winmusic"),
    LOSE("losemusic"),
    SUN("points");

    final String file;

    SoundEffect(String file) {
        this.file = file;
    }

    String path() {
        return "graphics/audio/" + file + ".mp3";
    }
}
