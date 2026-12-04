package com.group3.gymsync.controller;

import com.group3.gymsync.GymSyncApp;
import com.group3.gymsync.WindowChrome;
import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.input.Clipboard;
import javafx.scene.shape.SVGPath;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FxmlViewLoadingTest {

    @TempDir
    Path tempDir;

    private AppContext appContext;
    private Member seededMember;

    @BeforeAll
    static void initJavaFxToolkit() throws InterruptedException, IOException {
        Path cacheDir = Files.createDirectories(Path.of("target", "jfx-cache").toAbsolutePath());
        System.setProperty("javafx.cachedir", cacheDir.toString());
        System.setProperty("prism.order", "sw");
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
            assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX toolkit failed to start");
        } catch (IllegalStateException alreadyStarted) {
            // Toolkit already initialized in this JVM
        }
    }

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseConnection connection = new DatabaseConnection(tempDir.resolve("fxml-test.db"));
        appContext = AppContext.initialize(connection);

        seededMember = appContext.getMemberService().registerMember("Maya Chen", "+1 415 555 0142", "maya@example.com");
        MembershipPlan plan = appContext.getMembershipService().createPlan("Monthly", 30, 49, "Monthly plan");
        Membership membership = appContext.getMembershipService()
                .assignMembership(seededMember.getMemberId(), plan.getPlanId(), LocalDate.now().toString(), 0);
        appContext.getPaymentService().recordCardPayment(membership.getMembershipId(), 49);
        appContext.getAttendanceService().checkInByMemberId(seededMember.getMemberId());
        appContext.setSelectedMember(seededMember);
    }

    @Test
    void everyViewRouteLoadsFxmlAndStylesheetsCleanly() throws Throwable {
        for (ViewRoute route : ViewRoute.values()) {
            LoadedView view = loadRouteOnFxThread(route, ignored -> {});
            assertNotNull(view.root(), "Loaded root was null for " + route);
            assertFalse(view.root().getStylesheets().isEmpty(), "Missing stylesheet on " + route);
            Region rootRegion = assertInstanceOf(Region.class, view.root(), "Expected Region root for " + route);
            assertEquals(GymSyncApp.DEFAULT_WINDOW_WIDTH, rootRegion.getPrefWidth(),
                    "Inconsistent prefWidth on " + route);
            assertEquals(GymSyncApp.DEFAULT_WINDOW_HEIGHT, rootRegion.getPrefHeight(),
                    "Inconsistent prefHeight on " + route);
        }
    }

    @Test
    void primaryStageUsesFramelessChromeWithWindowControlsAndConsistentSceneSize() throws Throwable {
        Admin admin = appContext.getAuthenticationService().findByUsername("admin").orElseThrow();
        runOnFxThread(() -> {
            Stage stage = new Stage();
            GymSyncApp app = new GymSyncApp();
            app.configurePrimaryStage(stage, appContext);
            app.navigateTo(ViewRoute.LOGIN);

            assertEquals(StageStyle.UNDECORATED, stage.getStyle());
            assertTrue(stage.isResizable());

            Scene initialScene = stage.getScene();
            assertNotNull(initialScene);
            WindowChrome chrome = assertInstanceOf(WindowChrome.class, initialScene.getRoot());
            assertNotNull(assertInstanceOf(Button.class, chrome.lookup("#windowMinimizeButton")));
            assertNotNull(assertInstanceOf(Button.class, chrome.lookup("#windowMaximizeButton")));
            assertNotNull(assertInstanceOf(Button.class, chrome.lookup("#windowCloseButton")));
            assertNull(chrome.lookup("#windowSettingsButton"));
            assertNull(chrome.lookup("#settingsButton"));

            double expectedWidth = initialScene.getWidth();
            double expectedHeight = initialScene.getHeight();
            assertTrue(expectedWidth >= stage.getMinWidth());
            assertTrue(expectedHeight >= stage.getMinHeight());

            appContext.setCurrentAdmin(admin);
            app.navigateTo(ViewRoute.DASHBOARD);
            Button settingsButton = assertInstanceOf(Button.class, chrome.lookup("#settingsButton"));
            assertTrue(settingsButton.isVisible());
            assertNotNull(settingsButton.getOnAction());
            Label welcomeLabel = assertInstanceOf(Label.class, chrome.lookup("#welcomeLabel"));
            HBox topbar = assertInstanceOf(HBox.class, welcomeLabel.getParent().getParent());
            assertEquals(topbar.getChildren().indexOf(welcomeLabel.getParent()) + 1,
                    topbar.getChildren().indexOf(settingsButton));
            assertSame(initialScene, stage.getScene());
            assertEquals(expectedWidth, stage.getScene().getWidth());
            assertEquals(expectedHeight, stage.getScene().getHeight());

            app.navigateTo(ViewRoute.MEMBERS);
            assertNotNull(chrome.lookup("#settingsButton"));
            assertSame(initialScene, stage.getScene());
            assertEquals(expectedWidth, stage.getScene().getWidth());
            assertEquals(expectedHeight, stage.getScene().getHeight());

            assertFalse(chrome.isWindowMaximized());
            chrome.toggleMaximize();
            assertTrue(chrome.isWindowMaximized());
            chrome.toggleMaximize();
            assertFalse(chrome.isWindowMaximized());
        });
    }

    @Test
    void loadedFxmlScreensExecuteControllerActionsAndNavigation() throws Throwable {
        List<ViewRoute> routes = new ArrayList<>();

        // EditMember.fxml saves edited member details and navigates to profile
        LoadedView editView = loadRouteOnFxThread(ViewRoute.EDIT_MEMBER, routes::add);
        runOnFxThread(() -> {
            TextField fullNameField = (TextField) editView.namespace().get("fullNameField");
            assertNotNull(fullNameField);
            assertEquals("Maya Chen", fullNameField.getText());
            fullNameField.setText("Maya Lin");
            ((MemberController) editView.controller()).handleSaveChanges();
        });
        assertEquals("Maya Lin",
                appContext.getMemberService().getMemberById(seededMember.getMemberId()).orElseThrow().getFullName());
        assertEquals(List.of(ViewRoute.MEMBER_PROFILE), routes);

        // Attendance.fxml verifies and checks in a member by contact number
        appContext.getMemberService().registerMember("Leo Cruz", "+1 415 555 0999", null);
        LoadedView attendanceView = loadRouteOnFxThread(ViewRoute.ATTENDANCE, routes::add);
        runOnFxThread(() -> {
            TextField lookupField = (TextField) attendanceView.namespace().get("lookupField");
            Label previewNameLabel = (Label) attendanceView.namespace().get("previewNameLabel");
            assertNotNull(lookupField);
            lookupField.setText("+1 415 555 0999");
            assertEquals("Leo Cruz", previewNameLabel.getText());
            ((AttendanceController) attendanceView.controller()).handleVerifyAndCheckIn();
        });
        assertEquals(2, appContext.getAttendanceService().getAllAttendance().size());

        // Reports.fxml populates summary labels from database records
        LoadedView reportsView = loadRouteOnFxThread(ViewRoute.REPORTS, routes::add);
        runOnFxThread(() -> {
            Label weeklyVisitsLabel = (Label) reportsView.namespace().get("weeklyVisitsLabel");
            Label paidRevenueLabel = (Label) reportsView.namespace().get("paidRevenueLabel");
            assertEquals("1", weeklyVisitsLabel.getText());
            assertEquals("₱49", paidRevenueLabel.getText());
        });

        // dashboard.fxml counts active members regardless of whether they have an active membership
        Member inactiveMember = appContext.getMemberService().registerMember("Bea Santos", null, null);
        appContext.getMemberService().deactivateMember(inactiveMember.getMemberId());
        LoadedView dashboardView = loadRouteOnFxThread(ViewRoute.DASHBOARD, routes::add);
        runOnFxThread(() -> {
            Label activeMembersLabel = (Label) dashboardView.namespace().get("activeMembersLabel");
            Label totalMembersLabel = (Label) dashboardView.namespace().get("totalMembersLabel");
            assertNotNull(activeMembersLabel);
            assertNotNull(totalMembersLabel);
            assertEquals("2", activeMembersLabel.getText());
            assertEquals("3", totalMembersLabel.getText());
        });
    }

    @Test
    void dialogStylerAttachesDarkStylesheetAndPrimaryButtonClass() throws Throwable {
        runOnFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Assign Daily Membership");
            dialog.setHeaderText("Daily (1 days · ₱100)");
            ButtonType okBtn = new ButtonType("Assign", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(okBtn, ButtonType.CANCEL);

            BaseController.styleDialog(dialog);

            assertTrue(dialog.getDialogPane().getStyleClass().contains("gymsync-dialog"));
            assertTrue(dialog.getDialogPane().getStylesheets().stream()
                    .anyMatch(s -> s.endsWith("/css/window-chrome.css")));
            assertTrue(dialog.getDialogPane().getStylesheets().stream()
                    .anyMatch(s -> s.endsWith("/css/dialogs.css")));
            assertNotNull(dialog.getDialogPane().getHeader());
            assertNotNull(assertInstanceOf(Button.class, dialog.getDialogPane().lookup("#dialogCloseButton")));
            assertNull(dialog.getDialogPane().lookup("#windowMinimizeButton"));
            assertNull(dialog.getDialogPane().lookup("#windowMaximizeButton"));
            assertTrue(dialog.getDialogPane().lookupButton(okBtn).getStyleClass()
                    .contains("dialog-btn-primary"));
            assertFalse(dialog.getDialogPane().lookupButton(ButtonType.CANCEL).getStyleClass()
                    .contains("dialog-btn-primary"));
        });
    }

    @Test
    void memberProfileAndMembersTabCopyButtonsCopyIdAndContact() throws Throwable {
        LoadedView profileView = loadRouteOnFxThread(ViewRoute.MEMBER_PROFILE, ignored -> {});
        runOnFxThread(() -> {
            Button copyContactButton = (Button) profileView.namespace().get("copyContactButton");
            Button copyMemberIdButton = (Button) profileView.namespace().get("copyMemberIdButton");
            SVGPath copyContactIcon = (SVGPath) profileView.namespace().get("copyContactIcon");
            SVGPath copyMemberIdIcon = (SVGPath) profileView.namespace().get("copyMemberIdIcon");
            Label feedbackLabel = (Label) profileView.namespace().get("feedbackLabel");
            assertNotNull(copyContactButton);
            assertNotNull(copyMemberIdButton);
            assertTrue(copyContactButton.isVisible());
            assertTrue(copyMemberIdButton.isVisible());

            MemberController controller = (MemberController) profileView.controller();
            controller.handleCopyContact();
            assertEquals("Copied Contact number: " + seededMember.getContactNumber(), feedbackLabel.getText());
            assertEquals("M20 6L9 17l-5-5", copyContactIcon.getContent());
            assertTrue(copyContactButton.getStyleClass().contains("copy-icon-btn-copied"));
            String clipboardContact = Clipboard.getSystemClipboard().getString();
            if (clipboardContact != null) {
                assertEquals(seededMember.getContactNumber(), clipboardContact);
            }

            controller.handleCopyMemberId();
            assertEquals("Copied Member ID: " + seededMember.getMemberCode(), feedbackLabel.getText());
            assertEquals("M20 6L9 17l-5-5", copyMemberIdIcon.getContent());
            assertTrue(copyMemberIdButton.getStyleClass().contains("copy-icon-btn-copied"));
            String clipboardCode = Clipboard.getSystemClipboard().getString();
            if (clipboardCode != null) {
                assertEquals(seededMember.getMemberCode(), clipboardCode);
            }
        });

        LoadedView membersView = loadRouteOnFxThread(ViewRoute.MEMBERS, ignored -> {});
        assertNotNull(membersView.namespace().get("colMemberId"));
        assertNotNull(membersView.namespace().get("colContact"));
    }

    private LoadedView loadRouteOnFxThread(ViewRoute route, ViewNavigator navigator) throws Throwable {
        URL resource = getClass().getResource(route.getFxmlPath());
        assertNotNull(resource, "Missing FXML resource for " + route);

        AtomicReference<LoadedView> loaded = new AtomicReference<>();
        runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(resource);
                loader.setControllerFactory(type -> {
                    try {
                        Object controller = type.getConstructor(AppContext.class).newInstance(appContext);
                        if (controller instanceof BaseController base) {
                            base.setNavigator(navigator);
                        }
                        return controller;
                    } catch (ReflectiveOperationException e) {
                        throw new RuntimeException(e);
                    }
                });
                Parent root = loader.load();
                loaded.set(new LoadedView(root, loader.getController(), loader.getNamespace()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        return loaded.get();
    }

    private static void runOnFxThread(Runnable action) throws Throwable {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(10, TimeUnit.SECONDS), "Timed out waiting for FX thread");
        if (failure.get() != null) {
            throw failure.get();
        }
    }

    private record LoadedView(Parent root, Object controller, java.util.Map<String, Object> namespace) {
    }
}
