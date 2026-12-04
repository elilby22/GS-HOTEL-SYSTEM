package com.grandstay;

import com.grandstay.ui.SceneManager;
import javafx.application.Application;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.InputStream;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            e.printStackTrace();
            javafx.application.Platform.runLater(() -> com.grandstay.ui.Ui.toast("Error: " + e, true));
        });
        loadFonts();
        stage.setTitle("GrandStay – Hotel Management System");
        try (InputStream icon = App.class.getResourceAsStream("/icons/grandstay.png")) {   // hotel icon (title bar + taskbar)
            if (icon != null) stage.getIcons().add(new javafx.scene.image.Image(icon));
        } catch (Exception ignored) { }
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        SceneManager.init(stage);
        SceneManager.showLogin();
        stage.show();
    }

    /** Loads Inter / Cairo if their .ttf files were copied into resources/fonts. */
    private void loadFonts() {
        String[] files = {"Inter-Regular.ttf", "Inter-SemiBold.ttf", "Inter-Bold.ttf",
                          "Cairo-Regular.ttf", "Cairo-SemiBold.ttf", "Cairo-Bold.ttf"};
        for (String f : files) {
            try (InputStream in = App.class.getResourceAsStream("/fonts/" + f)) {
                if (in != null) Font.loadFont(in, 14);
            } catch (Exception ignored) { }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
