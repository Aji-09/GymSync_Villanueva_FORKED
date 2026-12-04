package com.group3.gymsync.config;

import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.service.AttendanceService;
import com.group3.gymsync.service.AuthenticationService;
import com.group3.gymsync.service.MemberService;
import com.group3.gymsync.service.MembershipService;
import com.group3.gymsync.service.PaymentService;
import com.group3.gymsync.service.ReportService;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Application dependency container holding the shared {@link DatabaseConnection}
 * and initialized service instances.
 */
public final class AppContext {
    private static final Path DEFAULT_DATABASE_PATH = Path.of("gymsync.db");

    private final DatabaseConnection databaseConnection;
    private final AuthenticationService authenticationService;
    private final MemberService memberService;
    private final MembershipService membershipService;
    private final PaymentService paymentService;
    private final AttendanceService attendanceService;
    private final ReportService reportService;
    private Admin currentAdmin;
    private Member selectedMember;
    private String rememberedUsername;

    public AppContext(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(databaseConnection, "databaseConnection");
        this.authenticationService = new AuthenticationService(databaseConnection);
        this.memberService = new MemberService(databaseConnection);
        this.membershipService = new MembershipService(databaseConnection);
        this.paymentService = new PaymentService(databaseConnection);
        this.attendanceService = new AttendanceService(databaseConnection);
        this.reportService = new ReportService(databaseConnection);
    }

    public static DatabaseConnection resolveSharedDatabaseConnection() {
        String configuredPath = System.getProperty(DatabaseConnection.DATABASE_PATH_PROPERTY);
        if (configuredPath == null || configuredPath.isBlank()) {
            Path resolvedPath = DEFAULT_DATABASE_PATH.toAbsolutePath().normalize();
            System.setProperty(DatabaseConnection.DATABASE_PATH_PROPERTY, resolvedPath.toString());
            return new DatabaseConnection(resolvedPath);
        }
        return new DatabaseConnection();
    }

    public static AppContext initialize() throws SQLException {
        return initialize(resolveSharedDatabaseConnection());
    }

    public static AppContext initialize(DatabaseConnection databaseConnection) throws SQLException {
        DatabaseInitializer.initialize(databaseConnection);
        return new AppContext(databaseConnection);
    }

    public DatabaseConnection getDatabaseConnection() {
        return databaseConnection;
    }

    public AuthenticationService getAuthenticationService() {
        return authenticationService;
    }

    public MemberService getMemberService() {
        return memberService;
    }

    public MembershipService getMembershipService() {
        return membershipService;
    }

    public PaymentService getPaymentService() {
        return paymentService;
    }

    public AttendanceService getAttendanceService() {
        return attendanceService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    public Admin getCurrentAdmin() {
        return currentAdmin;
    }

    public void setCurrentAdmin(Admin currentAdmin) {
        this.currentAdmin = currentAdmin;
    }

    public Member getSelectedMember() {
        return selectedMember;
    }

    public void setSelectedMember(Member selectedMember) {
        this.selectedMember = selectedMember;
    }

    public String getRememberedUsername() {
        return rememberedUsername;
    }

    public void setRememberedUsername(String rememberedUsername) {
        this.rememberedUsername = rememberedUsername;
    }

    public void clearSession() {
        this.currentAdmin = null;
        this.selectedMember = null;
    }
}
