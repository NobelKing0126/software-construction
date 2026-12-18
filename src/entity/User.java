package entity;

import enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "password")
public class User {
    private String username;
    private String password;
    private UserRole role;
    private LocalDateTime registerTime;

    public boolean matchesPassword(String candidate) {
        return candidate != null && candidate.equals(password);
    }
}
