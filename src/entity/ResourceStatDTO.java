package entity;

public class ResourceStatDTO {
    private String resourceId;
    private String resourceName;
    private long totalApplyCount;
    private long passCount;
    private long rejectCount;
    private long cancelCount;
    private double passRate;

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public long getTotalApplyCount() {
        return totalApplyCount;
    }

    public void setTotalApplyCount(long totalApplyCount) {
        this.totalApplyCount = totalApplyCount;
    }

    public long getPassCount() {
        return passCount;
    }

    public void setPassCount(long passCount) {
        this.passCount = passCount;
    }

    public long getRejectCount() {
        return rejectCount;
    }

    public void setRejectCount(long rejectCount) {
        this.rejectCount = rejectCount;
    }

    public long getCancelCount() {
        return cancelCount;
    }

    public void setCancelCount(long cancelCount) {
        this.cancelCount = cancelCount;
    }

    public double getPassRate() {
        return passRate;
    }

    public void setPassRate(double passRate) {
        this.passRate = passRate;
    }

    @Override
    public  String toString() {
        return "ResourceStatDTO{" + "resourceId=" + resourceId
                + ", resourceName=" + resourceName
                + ", totalApplyCount=" + totalApplyCount
                + ", passCount=" + passCount
                + ", rejectCount=" + rejectCount
                + ", cancelCount=" + cancelCount
                + ", passRate=" + passRate + '}';
    }
}
