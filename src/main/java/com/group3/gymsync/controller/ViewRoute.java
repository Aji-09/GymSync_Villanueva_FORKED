package com.group3.gymsync.controller;

/**
 * Logical screen routes matching upcoming FXML files under {@code /fxml/}.
 */
public enum ViewRoute {
    LOGIN("/fxml/login.fxml", "GymSync - Login"),
    DASHBOARD("/fxml/dashboard.fxml", "GymSync - Dashboard"),
    MEMBERS("/fxml/Members.fxml", "GymSync - Members"),
    ADD_MEMBER("/fxml/AddMember.fxml", "GymSync - Add Member"),
    EDIT_MEMBER("/fxml/EditMember.fxml", "GymSync - Edit Member"),
    MEMBER_PROFILE("/fxml/MemberProfile.fxml", "GymSync - Member Profile"),
    MEMBERSHIPS("/fxml/Memberships.fxml", "GymSync - Memberships"),
    PAYMENTS("/fxml/Payments.fxml", "GymSync - Payments"),
    ATTENDANCE("/fxml/Attendance.fxml", "GymSync - Attendance"),
    REPORTS("/fxml/Reports.fxml", "GymSync - Reports"),
    RECORD_LIST("/fxml/RecordList.fxml", "GymSync - Record List");

    private final String fxmlPath;
    private final String windowTitle;

    ViewRoute(String fxmlPath, String windowTitle) {
        this.fxmlPath = fxmlPath;
        this.windowTitle = windowTitle;
    }

    public String getFxmlPath() {
        return fxmlPath;
    }

    public String getWindowTitle() {
        return windowTitle;
    }
}
