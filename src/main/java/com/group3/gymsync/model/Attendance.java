package com.group3.gymsync.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Attendance {
    public static final String ACCESS_GRANTED = "Granted";
    public static final String ACCESS_DENIED = "Denied";

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int attendanceId;
    private int memberId;
    private Integer membershipId;
    private String checkIn;
    private String checkOut;
    private String accessResult;
    private String denialReason;

    public Attendance() {
    }

    public Attendance(int attendanceId, int memberId, Integer membershipId, String checkIn,
                      String checkOut, String accessResult, String denialReason) {
        this.attendanceId = attendanceId;
        this.memberId = memberId;
        this.membershipId = membershipId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        setAccessResult(accessResult);
        this.denialReason = denialReason;
    }

    public boolean evaluateMembership(Membership membership) {
        if (this.checkIn == null || this.checkIn.isBlank()) {
            this.checkIn = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        }
        if (membership == null) {
            this.membershipId = null;
            this.accessResult = ACCESS_DENIED;
            this.denialReason = "No active membership found.";
            return false;
        }
        this.membershipId = membership.getMembershipId();
        boolean expired = membership.checkExpiration();
        if (!expired && Membership.STATUS_ACTIVE.equals(membership.getStatus())) {
            this.accessResult = ACCESS_GRANTED;
            this.denialReason = null;
            return true;
        }
        this.accessResult = ACCESS_DENIED;
        this.denialReason = "Membership is " + membership.getStatus() + ".";
        return false;
    }

    public void recordCheckOut() {
        if (this.checkOut == null || this.checkOut.isBlank()) {
            this.checkOut = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        }
    }

    public String getAttendanceDetails() {
        return "Attendance ID: " + attendanceId +
               " | Member ID: " + memberId +
               " | Membership ID: " + membershipId +
               " | Check-in: " + checkIn +
               " | Check-out: " + (checkOut != null ? checkOut : "N/A") +
               " | Result: " + accessResult +
               (denialReason != null ? " | Denial Reason: " + denialReason : "");
    }

    public int getAttendanceId() {
        return attendanceId;
    }

    public void setAttendanceId(int attendanceId) {
        this.attendanceId = attendanceId;
    }

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public Integer getMembershipId() {
        return membershipId;
    }

    public void setMembershipId(Integer membershipId) {
        this.membershipId = membershipId;
    }

    public String getCheckIn() {
        return checkIn;
    }

    public void setCheckIn(String checkIn) {
        this.checkIn = checkIn;
    }

    public String getCheckOut() {
        return checkOut;
    }

    public void setCheckOut(String checkOut) {
        this.checkOut = checkOut;
    }

    public String getAccessResult() {
        return accessResult;
    }

    public void setAccessResult(String accessResult) {
        if (!ACCESS_GRANTED.equals(accessResult) && !ACCESS_DENIED.equals(accessResult)) {
            throw new IllegalArgumentException("Access result must be 'Granted' or 'Denied'.");
        }
        this.accessResult = accessResult;
    }

    public String getDenialReason() {
        return denialReason;
    }

    public void setDenialReason(String denialReason) {
        this.denialReason = denialReason;
    }
}
