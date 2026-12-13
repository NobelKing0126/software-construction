package utils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public final class FileUtil {
    private FileUtil() {
    }
    public static List<String> readLines(String fileName) throws IOException {
        Path file = Paths.get(fileName);
        if (!Files.exists(file)) {
            Files.createFile(file);
        }
        List<String> lines = new ArrayList<String>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }
    public static void writeLines(String fileName, List<String> lines) throws IOException {
        Path target = Paths.get(fileName).toAbsolutePath();
        // 原子替换也必须尊重目标文件的只读属性。
        if (Files.exists(target) && !Files.isWritable(target)) {
            throw new AccessDeniedException(target.toString());
        }
        Path temporary = Files.createTempFile(target.getParent(), target.getFileName() + ".", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            // 不支持原子移动时直接失败，不能退回会破坏原文件的覆盖写入。
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }
    public static void appendLine(String fileName, String line) throws IOException {
        Path file = Paths.get(fileName);
        if (Files.notExists(file)) {
            Files.createFile(file);
        }
        boolean separate = Files.size(file) > 0 && !endsWithLineBreak(file);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.APPEND)) {
            if (separate) {
                writer.newLine();
            }
            writer.write(line);
            writer.newLine();
        }
    }
    public static boolean endsWithLineBreak(Path file) throws IOException {
        try (java.nio.channels.SeekableByteChannel channel =
                Files.newByteChannel(file, java.nio.file.StandardOpenOption.READ)) {
            if (channel.size() == 0) {
                return false;
            }
            java.nio.ByteBuffer last = java.nio.ByteBuffer.allocate(1);
            channel.position(channel.size() - 1);
            channel.read(last);
            return last.array()[0] == '\n' || last.array()[0] == '\r';
        }
    }
}
