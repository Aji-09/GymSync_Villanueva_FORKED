package com.group3.gymsync.model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;

public class Membership {
    public static final String STATUS_ACTIVE = "Active";
    public static final String STATUS_EXPIRED = "Expired";
    public static final String STATUS_SUSPENDED = "Suspended";
    public static final String STATUS_CANCELLED = "Cancelled";

    private static final Set<String> VALID_STATUSES = Set.of(
            STATUS_ACTIVE, STATUS_EXPIRED, STATUS_SUSPENDED, STATUS_CANCELLED
    );

    private int membershipId;
    private String membershipCode;
    private int memberId;
    private int planId;
    private String startDate;
    private String endDate;
    private int baseFee;
    private int customFee;
    private int totalFee;
    private String status;

    public Membership() {
        this.status = STATUS_ACTIVE;
    }

    public Membership(int membershipId, String membershipCode, int memberId, int planId,
                      String startDate, String endDate, int baseFee, int customFee, String status) {
        this.membershipId = membershipId;
        this.membershipCode = membershipCode;
        this.memberId = memberId;
        this.planId = planId;
        this.startDate = startDate;
        setEndDate(endDate);
        setBaseFee(baseFee);
        setCustomFee(customFee);
        setStatus(status != null ? status : STATUS_ACTIVE);
    }

    public Membership(int membershipId, String membershipCode, int memberId, int planId,
                      String startDate, String endDate, int baseFee, int customFee, int totalFee, String status) {
        this(membershipId, membershipCode, memberId, planId, startDate, endDate, baseFee, customFee, status);
        if (totalFee != this.totalFee) {
            throw new IllegalArgumentException("total_fee must equal base_fee + custom_fee.");
        }
    }

    public int calculateTotalFee() {
        int computed = baseFee + customFee;
        if (computed < 0) {
            throw new IllegalArgumentException("Total fee cannot be negative.");
        }
        this.totalFee = computed;
        return this.totalFee;
    }

    public boolean checkExpiration() {
        if (endDate == null || endDate.isBlank()) {
            return STATUS_EXPIRED.equals(this.status);
        }
        try {
            LocalDate expiration = LocalDate.parse(endDate);
            boolean expired = LocalDate.now().isAfter(expiration);
            if (expired && STATUS_ACTIVE.equals(this.status)) {
                this.status = STATUS_EXPIRED;
            }
            return expired;
        } catch (DateTimeParseException e) {
            return STATUS_EXPIRED.equals(this.status);
        }
    }

    public void renewMembership(int durationDays) {
        if (durationDays <= 0) {
            throw new IllegalArgumentException("Duration days must be greater than zero.");
        }
        LocalDate today = LocalDate.now();
        LocalDate baseDate = today;
        if (endDate != null && !endDate.isBlank()) {
            try {
                LocalDate parsedEnd = LocalDate.parse(endDate);
                if (!parsedEnd.isBefore(today)) {
                    baseDate = parsedEnd;
                }
            } catch (DateTimeParseException ignored) {
            }
        }
        this.startDate = today.toString();
        this.endDate = baseDate.plusDays(durationDays).toString();
        this.status = STATUS_ACTIVE;
        calculateTotalFee();
    }

    public int getMembershipId() {
        return membershipId;
    }

    public void setMembershipId(int membershipId) {
        this.membershipId = membershipId;
    }

    public String getMembershipCode() {
        return membershipCode;
    }

    public void setMembershipCode(String membershipCode) {
        this.membershipCode = membershipCode;
    }

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public int getPlanId() {
        return planId;
    }

    public void setPlanId(int planId) {
        this.planId = planId;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        validateDateOrder(startDate, this.endDate);
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        validateDateOrder(this.startDate, endDate);
        this.endDate = endDate;
    }

    public int getBaseFee() {
        return baseFee;
    }

    public void setBaseFee(int baseFee) {
        if (baseFee < 0) {
            throw new IllegalArgumentException("Base fee cannot be negative.");
        }
        this.baseFee = baseFee;
        calculateTotalFee();
    }

    public int getCustomFee() {
        return customFee;
    }

    public void setCustomFee(int customFee) {
        this.customFee = customFee;
        calculateTotalFee();
    }

    public int getTotalFee() {
        return totalFee;
    }

    public void setTotalFee(int totalFee) {
        if (totalFee < 0) {
            throw new IllegalArgumentException("Total fee cannot be negative.");
        }
        this.totalFee = totalFee;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Invalid membership status: " + status);
        }
        this.status = status;
    }

    private static void validateDateOrder(String startDate, String endDate) {
        if (startDate == null || startDate.isBlank() || endDate == null || endDate.isBlank()) {
            return;
        }
        try {
            if (LocalDate.parse(endDate).isBefore(LocalDate.parse(startDate))) {
                throw new IllegalArgumentException("End date cannot be before start date.");
            }
        } catch (DateTimeParseException ignored) {
        }
    }
}
