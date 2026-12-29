/** AudioPort 的默认生产实现；只做转发，播放细节仍集中在 SoundManager。 */
final class SoundManagerAudio implements AudioPort {
    static final SoundManagerAudio INSTANCE = new SoundManagerAudio();

    private SoundManagerAudio() { }

    @Override public void play(SoundEffect cue) {
        SoundManager.play(cue);
    }

    @Override public void setMusicEnabled(boolean enabled) {
        SoundManager.setMusicEnabled(enabled);
    }
}
