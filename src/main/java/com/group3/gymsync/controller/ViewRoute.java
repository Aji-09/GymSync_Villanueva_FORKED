package com.group3.gymsync.controller;

/**
 * Logical screen routes matching upcoming FXML files under {@code /fxml/}.
 */
public enum ViewRoute {
    LOGIN("/fxml/login.fxml", "GymSync - Login"),
    DASHBOARD("/fxml/dashboard.fxml", "GymSync - Dashboard"),
    MEMBERS("/fxml/members.fxml", "GymSync - Members"),
    MEMBERSHIPS("/fxml/memberships.fxml", "GymSync - Memberships"),
    PAYMENTS("/fxml/payments.fxml", "GymSync - Payments"),
    ATTENDANCE("/fxml/attendance.fxml", "GymSync - Attendance"),
    REPORTS("/fxml/reports.fxml", "GymSync - Reports");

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
