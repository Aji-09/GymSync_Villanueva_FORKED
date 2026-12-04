package com.group3.gymsync.model;

import java.math.BigDecimal;
import java.util.List;

public class ReportData {
    private int totalMembers;
    private int activeMembers;
    private int activeMemberships;
    private int expiredMemberships;
    private int dailyAttendance;
    private BigDecimal totalPayments;

    public ReportData() {
        this.totalPayments = BigDecimal.ZERO;
    }

    public void calculateStatistics(List<Member> members, List<Membership> memberships,
                                    List<Attendance> attendances, List<Payment> payments) {
        this.totalMembers = members != null ? members.size() : 0;

        int activeMemberCount = 0;
        if (members != null) {
            for (Member member : members) {
                if (Member.STATUS_ACTIVE.equalsIgnoreCase(member.getStatus())) {
                    activeMemberCount++;
                }
            }
        }
        this.activeMembers = activeMemberCount;

        int activeCount = 0;
        int expiredCount = 0;

        if (memberships != null) {
            for (Membership m : memberships) {
                if (m.checkExpiration() || Membership.STATUS_EXPIRED.equalsIgnoreCase(m.getStatus())) {
                    expiredCount++;
                } else if (Membership.STATUS_ACTIVE.equalsIgnoreCase(m.getStatus())) {
                    activeCount++;
                }
            }
        }
        this.activeMemberships = activeCount;
        this.expiredMemberships = expiredCount;
        this.dailyAttendance = attendances != null ? (int) attendances.stream()
                .filter(a -> Attendance.ACCESS_GRANTED.equalsIgnoreCase(a.getAccessResult()))
                .count() : 0;

        long paidSum = 0;
        if (payments != null) {
            for (Payment p : payments) {
                if (Payment.STATUS_PAID.equalsIgnoreCase(p.getStatus())) {
                    paidSum += p.getAmount();
                }
            }
        }

        this.totalPayments = BigDecimal.valueOf(paidSum);
    }

    public void calculateStatistics() {
        if (totalPayments == null) {
            totalPayments = BigDecimal.ZERO;
        }
    }

    public String generateSummary() {
        return "GymSync Summary -> Total Members: " + totalMembers +
               ", Active Memberships: " + activeMemberships +
               ", Expired Memberships: " + expiredMemberships +
               ", Daily Check-ins: " + dailyAttendance +
               ", Total Payments: " + totalPayments;
    }

    public String getReportDetails() {
        return "=== GymSync Administrative Report ===\n" +
               "Total Members        : " + totalMembers + "\n" +
               "Active Memberships   : " + activeMemberships + "\n" +
               "Expired Memberships  : " + expiredMemberships + "\n" +
               "Daily Attendance     : " + dailyAttendance + "\n" +
               "Total Payments       : " + totalPayments;
    }

    public int getTotalMembers() {
        return totalMembers;
    }

    public void setTotalMembers(int totalMembers) {
        this.totalMembers = totalMembers;
    }

    public int getActiveMembers() {
        return activeMembers;
    }

    public void setActiveMembers(int activeMembers) {
        this.activeMembers = activeMembers;
    }

    public int getActiveMemberships() {
        return activeMemberships;
    }

    public void setActiveMemberships(int activeMemberships) {
        this.activeMemberships = activeMemberships;
    }

    public int getExpiredMemberships() {
        return expiredMemberships;
    }

    public void setExpiredMemberships(int expiredMemberships) {
        this.expiredMemberships = expiredMemberships;
    }

    public int getDailyAttendance() {
        return dailyAttendance;
    }

    public void setDailyAttendance(int dailyAttendance) {
        this.dailyAttendance = dailyAttendance;
    }

    public BigDecimal getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(BigDecimal totalPayments) {
        this.totalPayments = totalPayments;
    }
}
