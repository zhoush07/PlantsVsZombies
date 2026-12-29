/** 规则层看到的音频端口；默认委托给旧静态 SoundManager，测试可注入假实现。 */
public interface AudioPort {
    void play(SoundEffect cue);

    void setMusicEnabled(boolean enabled);

    static AudioPort system() {
        return SoundManagerAudio.INSTANCE;
    }
}
