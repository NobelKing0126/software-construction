package entity;

public class UserReserveStatDTO {
    private String applicantUsername;
    private long totalApplyCount;
    private long passCount;
    private long rejectCount;

    public String getApplicantUsername() {
        return applicantUsername;
    }

    public void setApplicantUsername(String applicantUsername) {
        this.applicantUsername = applicantUsername;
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

    @Override
    public String toString() {
        return "UserReserveStatDTO{applicantUsername='" + applicantUsername + '\''
                + ", totalApplyCount=" + totalApplyCount
                + ", passCount=" + passCount
                + ", rejectCount=" + rejectCount + '}';
    }
}
