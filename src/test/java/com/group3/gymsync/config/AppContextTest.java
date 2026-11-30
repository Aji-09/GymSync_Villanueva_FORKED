package com.group3.gymsync.config;

import com.group3.gymsync.model.Member;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AppContextTest {

    @TempDir
    Path tempDir;

    private String previousDbPath;

    @BeforeEach
    void saveProperty() {
        previousDbPath = System.getProperty(DatabaseConnection.DATABASE_PATH_PROPERTY);
    }

    @AfterEach
    void restoreProperty() {
        if (previousDbPath == null) {
            System.clearProperty(DatabaseConnection.DATABASE_PATH_PROPERTY);
        } else {
            System.setProperty(DatabaseConnection.DATABASE_PATH_PROPERTY, previousDbPath);
        }
    }

    @Test
    void resolveSharedDatabaseConnectionUsesConfiguredPropertyOrSetsDefault() {
        System.clearProperty(DatabaseConnection.DATABASE_PATH_PROPERTY);
        DatabaseConnection defaultConn = AppContext.resolveSharedDatabaseConnection();
        assertEquals(Path.of("gymsync.db").toAbsolutePath().normalize(), defaultConn.getDatabasePath());
        assertEquals(defaultConn.getDatabasePath().toString(),
                System.getProperty(DatabaseConnection.DATABASE_PATH_PROPERTY));

        Path customPath = tempDir.resolve("custom.db");
        System.setProperty(DatabaseConnection.DATABASE_PATH_PROPERTY, customPath.toString());
        DatabaseConnection customConn = AppContext.resolveSharedDatabaseConnection();
        assertEquals(customPath, customConn.getDatabasePath());
    }

    @Test
    void initializeWiresAllServicesToSharedDatabase() throws SQLException {
        Path dbPath = tempDir.resolve("app-context.db");
        System.setProperty(DatabaseConnection.DATABASE_PATH_PROPERTY, dbPath.toString());

        AppContext context = AppContext.initialize();
        assertEquals(dbPath, context.getDatabaseConnection().getDatabasePath());
        assertTrue(context.getAuthenticationService().login("admin", "adminpasswd123").isPresent());

        Member member = context.getMemberService().registerMember("Test User", null, null);
        assertEquals(1, context.getReportService().generateReport().getTotalMembers());
        assertEquals(member.getMemberId(),
                context.getMemberService().getMemberByCode(member.getMemberCode()).orElseThrow().getMemberId());
    }
}
