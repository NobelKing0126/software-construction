package utils;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

// Configuration is read once per JVM from its working directory. Temurin JDK 8.
public final class ConfigUtil {
    private static final Properties CONFIG = load();

    private ConfigUtil() {
    }

    public static String getStorageType() {
        String value = CONFIG.getProperty("storageType", "file").trim();
        if ("db".equals(value)) {
            return "db";
        }
        if (!"file".equals(value)) {
            System.err.println("存储类型配置无效，已使用文件存储。");
        }
        return "file";
    }

    public static String get(String key) {
        return CONFIG.getProperty(key, "");
    }

    private static Properties load() {
        Properties properties = new Properties();
        Path path = Paths.get("application.properties");
        if (Files.notExists(path)) {
            System.err.println("配置文件缺失，已使用文件存储。");
            return properties;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("配置文件读取失败，已使用文件存储。");
            properties.clear();
        }
        return properties;
    }
}
