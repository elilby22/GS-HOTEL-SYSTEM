package com.grandstay.ui;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.util.Duration;

/** Small, subtle animations used across the app. */
public final class Anim {
    private Anim() { }

    public static void fadeUp(Node n, double delayMs) {
        n.setOpacity(0);
        n.setTranslateY(16);
        FadeTransition f = new FadeTransition(Duration.millis(450), n);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(450), n);
        t.setToY(0);
        t.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition p = new ParallelTransition(f, t);
        p.setDelay(Duration.millis(delayMs));
        p.play();
    }

    public static void shake(Node n) {
        TranslateTransition t = new TranslateTransition(Duration.millis(60), n);
        t.setFromX(0);
        t.setByX(10);
        t.setCycleCount(6);
        t.setAutoReverse(true);
        t.setOnFinished(e -> n.setTranslateX(0));
        t.play();
    }

    public static void pulse(Node n) {
        ScaleTransition s = new ScaleTransition(Duration.millis(900), n);
        s.setToX(1.5);
        s.setToY(1.5);
        s.setCycleCount(Animation.INDEFINITE);
        s.setAutoReverse(true);
        s.play();
    }

    public static void press(Node n) {
        n.setOnMousePressed(e -> { n.setScaleX(0.96); n.setScaleY(0.96); });
        n.setOnMouseReleased(e -> { n.setScaleX(1); n.setScaleY(1); });
    }
}
