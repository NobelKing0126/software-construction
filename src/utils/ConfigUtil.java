package utils;

import enums.StorageType;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

// Configuration is read once per JVM from its working directory. Temurin JDK 8.
public final class ConfigUtil {
    private static final String CONFIG_FILE = "application.properties";
    private static final Properties CONFIG = load(CONFIG_FILE);

    private ConfigUtil() {
    }

    public static String getStorageType() {
        String value = CONFIG.getProperty("storageType", StorageType.FILE.getCode());
        return StorageType.fromCode(value).getCode();
    }

    public static Properties load(String fileName) {
        return loadProperties(fileName);
    }

    private static Properties loadProperties(String fileName) {
        Properties properties = new Properties();
        Path path = Paths.get(fileName);
        if (Files.notExists(path)) {
            return properties;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            properties.clear();
        }
        return properties;
    }
}
