package entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class ResourceStatDTO {
    private String resourceId;
    private String resourceName;
    private long totalApplyCount;
    private long passCount;
    private long rejectCount;
    private long cancelCount;
    private double passRate;
}
