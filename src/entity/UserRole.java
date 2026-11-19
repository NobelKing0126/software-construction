package entity;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public enum UserRole {
    ADMIN("admin"),
    STUDENT("student");

    private final String code;

    UserRole(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static UserRole fromCode(String code) {
        for (UserRole role : values()) {
            if (role.code.equals(code)) {
                return role;
            }
        }
        throw new IllegalArgumentException("未知用户角色：" + code);
    }
}
