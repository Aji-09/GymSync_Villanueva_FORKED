package com.group3.gymsync;

import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.net.URL;

/**
 * Custom dark frameless window wrapper providing a compact drag bar,
 * minimize/maximize/close buttons, and 8-direction edge/corner resizing.
 */
public class WindowChrome extends BorderPane {
    public static final double TITLE_BAR_HEIGHT = 34;
    private static final double RESIZE_MARGIN = 6;

    private enum ResizeDirection {
        NONE(Cursor.DEFAULT, false, false, false, false),
        N(Cursor.N_RESIZE, true, false, false, false),
        S(Cursor.S_RESIZE, false, true, false, false),
        W(Cursor.W_RESIZE, false, false, true, false),
        E(Cursor.E_RESIZE, false, false, false, true),
        NW(Cursor.NW_RESIZE, true, false, true, false),
        NE(Cursor.NE_RESIZE, true, false, false, true),
        SW(Cursor.SW_RESIZE, false, true, true, false),
        SE(Cursor.SE_RESIZE, false, true, false, true);

        final Cursor cursor;
        final boolean north;
        final boolean south;
        final boolean west;
        final boolean east;

        ResizeDirection(Cursor cursor, boolean north, boolean south, boolean west, boolean east) {
            this.cursor = cursor;
            this.north = north;
            this.south = south;
            this.west = west;
            this.east = east;
        }
    }

    private final Stage stage;
    private final Label titleLabel;
    private final Button minimizeButton;
    private final Button maximizeButton;
    private final Button closeButton;

    private boolean maximized;
    private Rectangle2D savedBounds;

    private double dragOffsetX;
    private double dragOffsetY;
    private boolean dragging;

    private ResizeDirection activeResize = ResizeDirection.NONE;
    private boolean cursorOverridden;
    private double pressScreenX;
    private double pressScreenY;
    private double startStageX;
    private double startStageY;
    private double startStageWidth;
    private double startStageHeight;

    public WindowChrome(Stage stage) {
        this.stage = stage;
        getStyleClass().add("window-chrome");
        URL cssUrl = getClass().getResource("/css/window-chrome.css");
        if (cssUrl != null) {
            getStylesheets().add(cssUrl.toExternalForm());
        }

        Label brandLabel = new Label("prism fit");
        brandLabel.getStyleClass().add("window-brand");

        Label separatorLabel = new Label("·");
        separatorLabel.getStyleClass().add("window-separator");

        this.titleLabel = new Label("GymSync");
        this.titleLabel.getStyleClass().add("window-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        this.minimizeButton = createWindowButton("windowMinimizeButton", "—", "Minimize");
        minimizeButton.setOnAction(event -> stage.setIconified(true));

        this.maximizeButton = createWindowButton("windowMaximizeButton", "□", "Maximize");
        maximizeButton.setOnAction(event -> toggleMaximize());

        this.closeButton = createWindowButton("windowCloseButton", "✕", "Close");
        closeButton.getStyleClass().add("window-btn-close");
        closeButton.setOnAction(event -> stage.close());

        HBox titleBar = new HBox(8, brandLabel, separatorLabel, titleLabel, spacer,
                minimizeButton, maximizeButton, closeButton);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.getStyleClass().add("window-titlebar");
        configureTitleBarDrag(titleBar);

        setTop(titleBar);
    }

    public void setContent(Parent content, String windowTitle) {
        this.titleLabel.setText(windowTitle != null ? windowTitle : "GymSync");
        setCenter(content);
    }

    public boolean isWindowMaximized() {
        return maximized;
    }

    public void toggleMaximize() {
        if (!maximized) {
            double currentX = Double.isNaN(stage.getX()) ? 0 : stage.getX();
            double currentY = Double.isNaN(stage.getY()) ? 0 : stage.getY();
            double currentW = Double.isNaN(stage.getWidth())
                    ? (getScene() != null ? getScene().getWidth() : GymSyncApp.DEFAULT_WINDOW_WIDTH)
                    : stage.getWidth();
            double currentH = Double.isNaN(stage.getHeight())
                    ? (getScene() != null ? getScene().getHeight() : GymSyncApp.DEFAULT_WINDOW_HEIGHT)
                    : stage.getHeight();
            savedBounds = new Rectangle2D(currentX, currentY, currentW, currentH);
            Rectangle2D targetBounds = resolveCurrentScreenBounds();
            stage.setX(targetBounds.getMinX());
            stage.setY(targetBounds.getMinY());
            stage.setWidth(targetBounds.getWidth());
            stage.setHeight(targetBounds.getHeight());
            maximized = true;
            maximizeButton.setText("❐");
            maximizeButton.setTooltip(new Tooltip("Restore"));
            getStyleClass().setAll("window-chrome-maximized");
        } else {
            if (savedBounds != null) {
                stage.setX(savedBounds.getMinX());
                stage.setY(savedBounds.getMinY());
                stage.setWidth(savedBounds.getWidth());
                stage.setHeight(savedBounds.getHeight());
            }
            maximized = false;
            maximizeButton.setText("□");
            maximizeButton.setTooltip(new Tooltip("Maximize"));
            getStyleClass().setAll("window-chrome");
        }
    }

    public void attachResizeHandlers(Scene scene) {
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, event -> updateResizeCursor(scene, event));
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> beginResizeIfEdge(scene, event));
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, this::performResize);
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, this::endResize);
    }

    private static Button createWindowButton(String id, String text, String tooltipText) {
        Button button = new Button(text);
        button.setId(id);
        button.setFocusTraversable(false);
        button.getStyleClass().add("window-btn");
        button.setTooltip(new Tooltip(tooltipText));
        return button;
    }

    private void configureTitleBarDrag(HBox titleBar) {
        titleBar.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY || activeResize != ResizeDirection.NONE) {
                return;
            }
            if (event.getSceneY() < RESIZE_MARGIN && !maximized) {
                return;
            }
            dragging = true;
            dragOffsetX = event.getScreenX() - stage.getX();
            dragOffsetY = event.getScreenY() - stage.getY();
        });

        titleBar.setOnMouseDragged(event -> {
            if (!dragging || event.getButton() != MouseButton.PRIMARY || activeResize != ResizeDirection.NONE) {
                return;
            }
            if (maximized && savedBounds != null) {
                double ratio = stage.getWidth() > 0 ? dragOffsetX / stage.getWidth() : 0.5;
                toggleMaximize();
                dragOffsetX = savedBounds.getWidth() * ratio;
                dragOffsetY = Math.min(dragOffsetY, TITLE_BAR_HEIGHT - 4);
            }
            stage.setX(event.getScreenX() - dragOffsetX);
            stage.setY(event.getScreenY() - dragOffsetY);
        });

        titleBar.setOnMouseReleased(event -> dragging = false);

        titleBar.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2
                    && activeResize == ResizeDirection.NONE) {
                toggleMaximize();
            }
        });
    }

    private void updateResizeCursor(Scene scene, MouseEvent event) {
        if (maximized || activeResize != ResizeDirection.NONE) {
            if (cursorOverridden) {
                scene.setCursor(Cursor.DEFAULT);
                cursorOverridden = false;
            }
            return;
        }

        ResizeDirection direction = detectResizeDirection(scene, event.getSceneX(), event.getSceneY());
        if (direction != ResizeDirection.NONE) {
            scene.setCursor(direction.cursor);
            cursorOverridden = true;
        } else if (cursorOverridden) {
            scene.setCursor(Cursor.DEFAULT);
            cursorOverridden = false;
        }
    }

    private void beginResizeIfEdge(Scene scene, MouseEvent event) {
        if (maximized || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        ResizeDirection direction = detectResizeDirection(scene, event.getSceneX(), event.getSceneY());
        if (direction == ResizeDirection.NONE) {
            return;
        }
        activeResize = direction;
        dragging = false;
        pressScreenX = event.getScreenX();
        pressScreenY = event.getScreenY();
        startStageX = stage.getX();
        startStageY = stage.getY();
        startStageWidth = stage.getWidth();
        startStageHeight = stage.getHeight();
        event.consume();
    }

    private void performResize(MouseEvent event) {
        if (activeResize == ResizeDirection.NONE) {
            return;
        }
        double dx = event.getScreenX() - pressScreenX;
        double dy = event.getScreenY() - pressScreenY;
        double minWidth = Math.max(200, stage.getMinWidth());
        double minHeight = Math.max(150, stage.getMinHeight());

        if (activeResize.east) {
            stage.setWidth(Math.max(minWidth, startStageWidth + dx));
        } else if (activeResize.west) {
            double newWidth = Math.max(minWidth, startStageWidth - dx);
            stage.setX(startStageX + (startStageWidth - newWidth));
            stage.setWidth(newWidth);
        }

        if (activeResize.south) {
            stage.setHeight(Math.max(minHeight, startStageHeight + dy));
        } else if (activeResize.north) {
            double newHeight = Math.max(minHeight, startStageHeight - dy);
            stage.setY(startStageY + (startStageHeight - newHeight));
            stage.setHeight(newHeight);
        }
        event.consume();
    }

    private void endResize(MouseEvent event) {
        if (activeResize != ResizeDirection.NONE) {
            activeResize = ResizeDirection.NONE;
            event.consume();
        }
    }

    private ResizeDirection detectResizeDirection(Scene scene, double x, double y) {
        double width = scene.getWidth();
        double height = scene.getHeight();
        boolean nearWest = x >= 0 && x < RESIZE_MARGIN;
        boolean nearEast = x <= width && x > width - RESIZE_MARGIN;
        boolean nearNorth = y >= 0 && y < RESIZE_MARGIN;
        boolean nearSouth = y <= height && y > height - RESIZE_MARGIN;

        if (nearNorth && nearWest) return ResizeDirection.NW;
        if (nearNorth && nearEast) return ResizeDirection.NE;
        if (nearSouth && nearWest) return ResizeDirection.SW;
        if (nearSouth && nearEast) return ResizeDirection.SE;
        if (nearNorth) return ResizeDirection.N;
        if (nearSouth) return ResizeDirection.S;
        if (nearWest) return ResizeDirection.W;
        if (nearEast) return ResizeDirection.E;
        return ResizeDirection.NONE;
    }

    private Rectangle2D resolveCurrentScreenBounds() {
        if (Double.isNaN(stage.getX()) || Double.isNaN(stage.getY())
                || Double.isNaN(stage.getWidth()) || Double.isNaN(stage.getHeight())) {
            return Screen.getPrimary().getVisualBounds();
        }
        ObservableList<Screen> screens = Screen.getScreensForRectangle(
                stage.getX(), stage.getY(), Math.max(1, stage.getWidth()), Math.max(1, stage.getHeight()));
        Screen activeScreen = screens.isEmpty() ? Screen.getPrimary() : screens.getFirst();
        return activeScreen.getVisualBounds();
    }
}
