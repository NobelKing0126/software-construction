package enums;

public enum StorageType {
    FILE("file"),
    DB("db");
    private final String code;

    StorageType(String code) {
        this.code = code;
    }

    public static StorageType fromCode(String code) {
        if (code != null) {
            String normalized = code.trim();
            for (StorageType type : values()) {
                if (type.code.equalsIgnoreCase(normalized)) {
                    return type;
                }
            }
        }
        return FILE;
    }

    public String getCode() {
        return code;
    }
}
