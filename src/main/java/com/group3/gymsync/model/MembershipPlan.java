package com.group3.gymsync.model;

public class MembershipPlan {
    public static final String STATUS_ACTIVE = "Active";
    public static final String STATUS_INACTIVE = "Inactive";

    private int planId;
    private String planName;
    private int durationDays;
    private int standardFee;
    private String description;
    private String status;

    public MembershipPlan() {
        this.status = STATUS_ACTIVE;
    }

    public MembershipPlan(int planId, String planName, int durationDays, int standardFee,
                          String description, String status) {
        this.planId = planId;
        this.planName = planName;
        setDurationDays(durationDays);
        setStandardFee(standardFee);
        this.description = description;
        setStatus(status != null ? status : STATUS_ACTIVE);
    }

    public String getPlanDetails() {
        return "Plan ID: " + planId +
               " | Name: " + planName +
               " | Duration: " + durationDays + " days" +
               " | Standard Fee: " + standardFee +
               " | Status: " + status;
    }

    public int getPlanId() {
        return planId;
    }

    public void setPlanId(int planId) {
        this.planId = planId;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        if (durationDays <= 0) {
            throw new IllegalArgumentException("Duration days must be greater than zero.");
        }
        this.durationDays = durationDays;
    }

    public int getStandardFee() {
        return standardFee;
    }

    public void setStandardFee(int standardFee) {
        if (standardFee < 0) {
            throw new IllegalArgumentException("Standard fee cannot be negative.");
        }
        this.standardFee = standardFee;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (!STATUS_ACTIVE.equals(status) && !STATUS_INACTIVE.equals(status)) {
            throw new IllegalArgumentException("Status must be 'Active' or 'Inactive'.");
        }
        this.status = status;
    }
}
