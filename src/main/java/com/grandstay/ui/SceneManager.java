package com.grandstay.ui;

import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.ParallelTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

/** Loads FXML screens, applies RTL/LTR and plays a fade + slide transition. */
public final class SceneManager {
    private static Stage stage;
    private static String currentFxml;

    private SceneManager() { }

    public static void init(Stage s) { stage = s; Ui.stage = s; }

    public static void showLogin()     { show("/fxml/login.fxml"); }
    public static void showDashboard() { show("/fxml/dashboard.fxml"); }

    /** Re-renders the current screen (used after the language changes). */
    public static void reload() { show(currentFxml); }

    private static void show(String fxml) {
        currentFxml = fxml;
        try {
            FXMLLoader loader = new FXMLLoader(SceneManager.class.getResource(fxml), I18n.bundle());
            Parent root = loader.load();
            root.setNodeOrientation(I18n.orientation());
            root.getStyleClass().add(I18n.isArabic() ? "ar" : "en");

            Scene scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root, 1440, 900);
                scene.getStylesheets().add(SceneManager.class.getResource("/css/grandstay.css").toExternalForm());
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }

            root.setOpacity(0);
            root.setTranslateY(12);
            FadeTransition f = new FadeTransition(Duration.millis(350), root);
            f.setToValue(1);
            TranslateTransition t = new TranslateTransition(Duration.millis(350), root);
            t.setToY(0);
            new ParallelTransition(f, t).play();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load " + fxml, e);
        }
    }
}
