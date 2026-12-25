import java.io.*;
import java.nio.charset.StandardCharsets;

/** 只记录已解锁到哪一关；progress.txt 里只有一行 unlocked=L1_2。 */
public final class ProgressManager {
    private static final File FILE = new File("progress.txt");

    private ProgressManager() { }

    public static Level loadUnlocked() {
        if (!FILE.isFile()) return Level.L1_1;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                new FileInputStream(FILE), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("unlocked=")) {
                    return Level.valueOf(line.substring("unlocked=".length()).trim());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return Level.L1_1;
    }

    public static void unlock(Level clearedLevel) {
        Level next = clearedLevel.next();
        if (next == null) return;                              // 最后一关没有下一关
        if (next.ordinal() <= loadUnlocked().ordinal()) return; // 进度只增不减

        try (PrintWriter out = new PrintWriter(FILE, StandardCharsets.UTF_8)) {
            out.println("unlocked=" + next.name());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** 清空冒险存档：删除进度文件后 loadUnlocked() 回到 L1_1。 */
    public static void clear() {
        try {
            java.nio.file.Files.deleteIfExists(FILE.toPath());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
