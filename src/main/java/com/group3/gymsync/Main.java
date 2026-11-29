package com.group3.gymsync;

import com.group3.gymsync.config.AppContext;
import javafx.application.Application;

/**
 * Application launcher ensuring shared database path configuration before starting JavaFX.
 */
public class Main {
    public static void main(String[] args) {
        AppContext.resolveSharedDatabaseConnection();
        Application.launch(GymSyncApp.class, args);
    }
}
