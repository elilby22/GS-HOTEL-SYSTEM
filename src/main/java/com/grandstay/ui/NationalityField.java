package com.grandstay.ui;

import com.grandstay.ui.Nationalities.Nat;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Popup;
import javafx.util.Duration;

import java.util.List;

/** Type a letter -> matching nationalities appear (English + Arabic). Pick one to set the value. */
public class NationalityField extends TextField {
    private final Popup popup = new Popup();
    private final ListView<Nat> list = new ListView<>();
    private String code;
    private boolean updating;

    public NationalityField(String initialCode) {
        getStyleClass().add("field");
        setPromptText(I18n.tr("Type to search…", "اكتب للبحث…"));
        list.setPrefHeight(220);
        list.getStyleClass().add("nat-list");
        list.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(Nat n, boolean empty) {
                super.updateItem(n, empty);
                setText(empty || n == null ? null
                    : (I18n.isArabic() ? n.ar() + "  —  " + n.countryAr() : n.en() + "  —  " + n.countryEn()));
            }
        });
        popup.getContent().add(list);
        popup.setAutoHide(false);
        list.setOnMousePressed(e -> {
            Nat n = list.getSelectionModel().getSelectedItem();
            if (n != null) select(n);
        });
        list.getStylesheets().add(NationalityField.class.getResource("/css/grandstay.css").toExternalForm());
        list.setNodeOrientation(I18n.orientation());

        textProperty().addListener((o, a, q) -> { if (!updating) { code = null; refresh(q); } });
        focusedProperty().addListener((o, was, now) -> {
            if (now) refresh(getText());
            else {
                PauseTransition p = new PauseTransition(Duration.millis(150));
                p.setOnFinished(e -> popup.hide());
                p.play();
            }
        });
        setOnAction(e -> {
            if (!list.getItems().isEmpty()) select(list.getItems().get(0));
        });
        if (initialCode != null && Nationalities.of(initialCode) != null) {
            updating = true;
            code = initialCode;
            setText(Nationalities.name(initialCode));
            updating = false;
        }
    }

    private void refresh(String q) {
        List<Nat> found = Nationalities.search(q, 60);
        list.getItems().setAll(found);
        if (found.isEmpty() || getScene() == null) { popup.hide(); return; }
        Bounds b = localToScreen(getBoundsInLocal());
        if (b == null) return;
        list.setPrefWidth(Math.max(260, b.getWidth()));
        if (popup.isShowing()) { popup.setX(b.getMinX()); popup.setY(b.getMaxY()); }
        else popup.show(this, b.getMinX(), b.getMaxY());
    }

    private void select(Nat n) {
        updating = true;
        code = n.code();
        setText(I18n.isArabic() ? n.ar() : n.en());
        updating = false;
        popup.hide();
    }

    /** ISO country code of the chosen nationality, or null if nothing valid was picked. */
    public String getCode() { return code; }
}
