package entity;

import enums.ResourceStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class CampusResource {
    private String id;
    private String name;
    private String type;
    private ResourceStatus status;
    private String location;
    private String description;
}
