package com.group3.gymsync.model;

public class Member {
    public static final String STATUS_ACTIVE = "Active";
    public static final String STATUS_INACTIVE = "Inactive";

    private int memberId;
    private String memberCode;
    private String fullName;
    private String contactNumber;
    private String email;
    private String dateRegistered;
    private String status;

    public Member() {
        this.status = STATUS_ACTIVE;
    }

    public Member(int memberId, String memberCode, String fullName, String contactNumber,
                  String email, String dateRegistered, String status) {
        this.memberId = memberId;
        this.memberCode = memberCode;
        this.fullName = fullName;
        this.contactNumber = contactNumber;
        this.email = email;
        this.dateRegistered = dateRegistered;
        setStatus(status != null ? status : STATUS_ACTIVE);
    }

    public void updateProfile(String fullName, String contactNumber, String email) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        this.fullName = fullName.trim();
        this.contactNumber = contactNumber;
        this.email = email;
    }

    public String getMemberDetails() {
        return "Member ID: " + memberId +
               " | Code: " + memberCode +
               " | Name: " + fullName +
               " | Contact: " + contactNumber +
               " | Email: " + email +
               " | Status: " + status;
    }

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public String getMemberCode() {
        return memberCode;
    }

    public void setMemberCode(String memberCode) {
        this.memberCode = memberCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDateRegistered() {
        return dateRegistered;
    }

    public void setDateRegistered(String dateRegistered) {
        this.dateRegistered = dateRegistered;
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
