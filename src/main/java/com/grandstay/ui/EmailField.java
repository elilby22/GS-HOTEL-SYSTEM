package com.grandstay.ui;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/** "name" + @ + domain. The domain (default gmail.com) is already filled, so only the name is typed. */
public class EmailField extends HBox {
    private final TextField user = new TextField();
    private final ComboBox<String> domain = new ComboBox<>(FXCollections.observableArrayList(
        "gmail.com", "outlook.com", "hotmail.com", "yahoo.com", "icloud.com"));

    public EmailField(String email) {
        super(8);
        setAlignment(Pos.CENTER_LEFT);
        user.getStyleClass().add("field");
        user.setPromptText(I18n.tr("name", "الاسم"));
        domain.setEditable(true);
        domain.getStyleClass().add("field-combo");
        domain.setPrefWidth(170);
        HBox.setHgrow(user, Priority.ALWAYS);
        domain.setValue("gmail.com");
        if (email != null && email.contains("@")) {
            user.setText(email.substring(0, email.indexOf('@')));
            domain.setValue(email.substring(email.indexOf('@') + 1));
        }
        Label at = new Label("@");
        at.getStyleClass().add("muted");
        setNodeOrientation(javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
        getChildren().addAll(user, at, domain);
    }

    public String getEmail() {
        String u = user.getText().trim();
        if (u.isEmpty()) return "";
        if (u.contains("@")) return u;
        String d = domain.getEditor().getText();
        if (d == null || d.isBlank()) d = domain.getValue() == null ? "gmail.com" : domain.getValue();
        return u + "@" + d.trim();
    }

    public boolean isValid() {
        return getEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }
}
