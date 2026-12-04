package com.grandstay.ui;

import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * A password box with a show / hide eye. The text is masked by default; the eye reveals it and hides it again.
 * Both inputs carry the same text, so nothing typed is lost when the eye is pressed.
 */
public final class SecretField extends HBox {

    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("focused");

    private final PasswordField hidden = new PasswordField();
    private final TextField shown = new TextField();
    private final Button eye = new Button();
    private EventHandler<ActionEvent> onAction;
    private boolean revealed;

    public SecretField() { this(false); }

    /** @param compact true inside a form dialog, where the other fields are the plain small ones. */
    public SecretField(boolean compact) {
        getStyleClass().add("secret-box");
        if (compact) getStyleClass().add("compact");
        for (TextField t : new TextField[]{hidden, shown}) {
            t.getStyleClass().add("secret-input");
            t.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(t, Priority.ALWAYS);
            t.setOnAction(e -> { if (onAction != null) onAction.handle(e); });
        }
        shown.setManaged(false);
        shown.setVisible(false);
        eye.getStyleClass().add("eye-btn");
        eye.setFocusTraversable(false);
        eye.setOnAction(e -> toggle());
        hidden.focusedProperty().addListener((o, a, b) -> refreshFocus());
        shown.focusedProperty().addListener((o, a, b) -> refreshFocus());
        getChildren().addAll(hidden, shown, eye);
        paint();
    }

    private void refreshFocus() {
        pseudoClassStateChanged(FOCUSED, hidden.isFocused() || shown.isFocused());
    }

    /** The input that is on screen right now. */
    private TextField active() { return revealed ? shown : hidden; }

    private void paint() {
        double scale = getStyleClass().contains("compact") ? 0.6 : 0.8;
        eye.setGraphic(Icons.of(revealed ? Icons.EYE_OFF : Icons.EYE, scale));
        Tooltip.install(eye, new Tooltip(revealed
                ? I18n.tr("Hide password", "إخفاء كلمة المرور")
                : I18n.tr("Show password", "إظهار كلمة المرور")));
        eye.setAccessibleText(revealed
                ? I18n.tr("Hide password", "إخفاء كلمة المرور")
                : I18n.tr("Show password", "إظهار كلمة المرور"));
    }

    /** Shows or hides the text, keeping whatever has been typed and the caret at the end. */
    public void toggle() {
        String text = active().getText();
        revealed = !revealed;
        hidden.setVisible(!revealed);
        hidden.setManaged(!revealed);
        shown.setVisible(revealed);
        shown.setManaged(revealed);
        active().setText(text);
        paint();
        active().requestFocus();
        active().positionCaret(text.length());
    }

    public boolean isRevealed() { return revealed; }

    public String getText() { return active().getText(); }

    public void setText(String v) {
        hidden.setText(v == null ? "" : v);
        shown.setText(v == null ? "" : v);
    }

    public void clear() { setText(""); }

    public String getPromptText() { return hidden.getPromptText(); }

    public void setPromptText(String v) { hidden.setPromptText(v); shown.setPromptText(v); }

    public void setOnAction(EventHandler<ActionEvent> h) { this.onAction = h; }

    /** Focus goes to whichever input is showing, so the caret lands where the text is. */
    @Override
    public void requestFocus() { active().requestFocus(); }
}
