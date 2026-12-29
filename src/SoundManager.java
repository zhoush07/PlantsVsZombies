import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.player.AudioDevice;
import javazoom.jl.player.JavaSoundAudioDevice;
import javazoom.jl.player.Player;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 音效：启动时把 mp3 一次性解码成 PCM 存进 Clip，播放时零延迟、不占线程、可叠加。
 * 音乐：仍然用 JLayer 流式播放（解码成 PCM 太占内存）。
 */
public final class SoundManager {
    public static final String MUSIC_DAY = "graphics/audio/Loonboon.mp3";
    public static final String MUSIC_NIGHT = "graphics/audio/Watery Graves.mp3";

    /** 每个音效对应一组 Clip（短音效有 3 个"声部"，可以真的叠着响）。 */
    private static final Map<SoundEffect, Clip[]> POOL = new ConcurrentHashMap<>();
    private static final Map<SoundEffect, Integer> NEXT_VOICE = new ConcurrentHashMap<>();
    private static final Map<SoundEffect, Long> LAST_PLAYED = new ConcurrentHashMap<>();

    private static volatile boolean muted, paused, musicEnabled = true;
    private static volatile float musicVolume = 0.70f;
    private static volatile float sfxVolume = 0.65f;
    private static volatile String wantedTrack;
    private static MusicLoop loop;
    private static String currentTrack;
    private static Player musicPlayer;
    /** 每次启动/停止音乐递增；旧线程即使醒来也不能再向声卡写一帧。 */
    private static volatile long musicGeneration;

    private SoundManager() { }

    public static boolean isMuted() { return muted; }
    public static void setMuted(boolean value) {
        muted = value;
        if (value) stopVoiceClips();
        syncMusic();
    }
    public static void setPaused(boolean value) { paused = value; syncMusic(); }
    public static void setMusicEnabled(boolean value) { musicEnabled = value; syncMusic(); }
    public static float getMusicVolume() { return musicVolume; }
    public static float getSfxVolume() { return sfxVolume; }

    public static void setMusicVolume(float value) {
        musicVolume = clampVolume(value);
        syncMusic();
    }

    public static void setSfxVolume(float value) {
        sfxVolume = clampVolume(value);
        for (Clip[] voices : POOL.values()) {
            if (voices == null) continue;
            for (Clip clip : voices) setVolume(clip, 0.65f * sfxVolume);
        }
    }

    /** 静音立即生效：正在播放的短音效 / 配音 / 胜负音乐也一起掐掉。 */
    private static void stopVoiceClips() {
        for (Clip[] voices : POOL.values()) {
            if (voices == null) continue;
            for (Clip clip : voices) {
                try {
                    if (clip != null) clip.stop();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static float clampVolume(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    public static void setMusic(String track) {
        wantedTrack = track;
        syncMusic();
    }

    /** 在后台把全部音效解码好，让第一次播放也不卡。开机调用一次即可。 */
    public static void preload() {
        Thread thread = new Thread(() -> {
            for (SoundEffect sound : SoundEffect.values()) {
                try {
                    POOL.computeIfAbsent(sound, SoundManager::loadVoices);
                } catch (Exception ignored) {
                }
            }
        }, "game-audio-preload");
        thread.setDaemon(true);
        thread.start();
    }

    public static void play(SoundEffect sound) {
        if (muted || paused || sound == null || sfxVolume <= 0.0001f) {
            return;
        }
        long now = System.nanoTime();
        Long last = LAST_PLAYED.put(sound, now);
        // 同一音效 45 毫秒内只触发一次，防止彻底糊成一片
        if (last != null && now - last < 45_000_000L) {
            return;
        }

        Clip[] voices = POOL.computeIfAbsent(sound, SoundManager::loadVoices);
        if (voices == null) {
            return;
        }

        // 轮流用不同的声部，同一个音效就能重叠
        int slot = Math.abs(NEXT_VOICE.merge(sound, 1, Integer::sum));
        Clip clip = voices[slot % voices.length];
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    // ---------------- 预解码 ----------------

    /** 一个解码好的音效：PCM 数据 + 格式 + 时长。 */
    private static final class Pcm {
        final byte[] data;
        final AudioFormat format;
        final int durationMs;

        Pcm(byte[] data, AudioFormat format, int durationMs) {
            this.data = data;
            this.format = format;
            this.durationMs = durationMs;
        }
    }

    /** 短音效给 3 个声部（能叠着响），长音效 1 个就够。 */
    private static Clip[] loadVoices(SoundEffect sound) {
        try {
            Pcm pcm = decode(sound);
            if (pcm == null) {
                return null;
            }
            int voices = pcm.durationMs <= 600 ? 3 : 1;
            Clip[] clips = new Clip[voices];
            for (int i = 0; i < voices; i++) {
                clips[i] = AudioSystem.getClip();
                clips[i].open(pcm.format, pcm.data, 0, pcm.data.length);
                setVolume(clips[i], 0.65f * sfxVolume);
            }
            return clips;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 把一个 mp3 整段解码成 PCM。 */
    private static Pcm decode(SoundEffect sound) {
        try (InputStream in = new BufferedInputStream(new FileInputStream(sound.path()))) {
            Bitstream bitstream = new Bitstream(in);
            Decoder decoder = new Decoder();
            ByteArrayOutputStream pcm = new ByteArrayOutputStream();

            int frequency = 44100, channels = 2;
            Header header;
            while ((header = bitstream.readFrame()) != null) {
                SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                frequency = decoder.getOutputFrequency();
                channels = decoder.getOutputChannels();

                short[] buffer = samples.getBuffer();
                int length = samples.getBufferLength();
                for (int i = 0; i < length; i++) {
                    short value = buffer[i];
                    pcm.write(value & 0xFF);
                    pcm.write((value >> 8) & 0xFF);
                }
                bitstream.closeFrame();
            }
            bitstream.close();

            byte[] data = pcm.toByteArray();
            AudioFormat format = new AudioFormat(frequency, 16, channels, true, false);
            int durationMs = (int) (data.length * 1000L / (frequency * channels * 2L));
            return new Pcm(data, format, durationMs);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void setVolume(Clip clip, float volume) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float db = (float) (20 * Math.log10(Math.max(0.0001f, volume)));
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
        }
    }

    // ---------------- 背景音乐（JLayer 流式） ----------------

    private static final class MusicLoop {
        volatile boolean stopping;
    }

    /** JLayer 标准输出设备没有音量接口；在写入声卡前按当前背景音乐音量缩放 PCM。 */
    private static final class VolumeAudioDevice implements AudioDevice {
        private final JavaSoundAudioDevice delegate = new JavaSoundAudioDevice();

        @Override public void open(Decoder decoder) throws JavaLayerException {
            delegate.open(decoder);
        }

        @Override public boolean isOpen() {
            return delegate.isOpen();
        }

        @Override public void write(short[] data, int offset, int length) throws JavaLayerException {
            // 最后一道静音闸门：即使 JLayer 的旧线程 / 已排队帧晚到，也绝不再写声卡。
            if (muted || paused || !musicEnabled || musicVolume <= 0.0001f) return;
            float volume = musicVolume;
            if (volume < 0.999f) {
                int end = Math.min(data.length, offset + length);
                for (int i = offset; i < end; i++) {
                    data[i] = (short) Math.round(data[i] * volume);
                }
            }
            delegate.write(data, offset, length);
        }

        @Override public void close() { delegate.close(); }
        @Override public void flush() { delegate.flush(); }
        @Override public int getPosition() { return delegate.getPosition(); }
    }

    private static synchronized void syncMusic() {
        String track = wantedTrack;
        boolean shouldPlay = musicEnabled && !muted && !paused && track != null && musicVolume > 0.0001f;

        if (!shouldPlay) {
            stopMusic();
            return;
        }
        if (loop != null && !loop.stopping && track.equals(currentTrack)) {
            return;
        }
        stopMusic();

        MusicLoop mine = new MusicLoop();
        loop = mine;
        currentTrack = track;
        long generation = ++musicGeneration;

        Thread thread = new Thread(() -> runMusicLoop(track, mine, generation), "game-music");
        thread.setDaemon(true);
        thread.start();
    }

    /** 这条音乐线程是否仍是当前有效的一轮（没有静音/停止/换曲）。 */
    private static boolean stillCurrent(MusicLoop mine, long generation) {
        return !mine.stopping && generation == musicGeneration
                && !muted && musicEnabled && !paused && wantedTrack != null;
    }

    /**
     * 逐帧 play(1) 而不是整首 play()：每抓一帧前都重新检查静音/代次，
     * 不再只依赖另一个线程 close() 能否及时打断阻塞的整首播放。
     */
    private static void runMusicLoop(String track, MusicLoop mine, long generation) {
        while (stillCurrent(mine, generation)) {
            Player player = null;
            try (InputStream in = new BufferedInputStream(new FileInputStream(track))) {
                player = new Player(in, new VolumeAudioDevice());
                synchronized (SoundManager.class) {
                    if (!stillCurrent(mine, generation)) return;
                    musicPlayer = player;
                }
                while (stillCurrent(mine, generation) && player.play(1)) {
                    // 一帧一帧播；静音会在下一帧前立即跳出。
                }
            } catch (Exception e) {
                e.printStackTrace();
                return;
            } finally {
                if (player != null) {
                    synchronized (SoundManager.class) {
                        if (musicPlayer == player) musicPlayer = null;
                    }
                    try {
                        player.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    private static synchronized void stopMusic() {
        musicGeneration++;
        if (loop != null) {
            loop.stopping = true;
            loop = null;
        }
        currentTrack = null;
        if (musicPlayer != null) {
            try {
                musicPlayer.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
            musicPlayer = null;
        }
    }
}
