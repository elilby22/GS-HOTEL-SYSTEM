package com.grandstay.ui;

import com.grandstay.model.Department;
import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ResourceBundle;

/** A large clickable department card: lifts, scales and glows gold on hover. */
public class DepartmentCard extends VBox {
    private final StackPane iconBox = new StackPane();
    private final Label open = new Label();

    public DepartmentCard(Department dept, ResourceBundle rb) {
        getStyleClass().add("dept-card");
        setAlignment(Pos.TOP_LEFT);
        setSpacing(6);
        setFocusTraversable(true);
        setMaxWidth(Double.MAX_VALUE);
        setMinHeight(210);

        iconBox.getStyleClass().add("dept-icon");
        iconBox.getChildren().add(Icons.of(dept.icon(), 1.4));
        iconBox.setMinSize(68, 68);
        iconBox.setMaxSize(68, 68);
        VBox.setMargin(iconBox, new javafx.geometry.Insets(0, 0, 12, 0));

        Label name = new Label(rb.getString(dept.nameKey()));
        name.getStyleClass().add("dept-name");
        Label desc = new Label(rb.getString(dept.descKey()));
        desc.getStyleClass().add("dept-desc");
        desc.setWrapText(true);

        open.setText(rb.getString("dash.open") + (I18n.isArabic() ? "  ←" : "  →"));
        open.getStyleClass().add("dept-open");
        open.setOpacity(0);

        getChildren().addAll(iconBox, name, desc, open);

        setOnMouseEntered(e -> animate(1.03, -6, -6, 1));
        setOnMouseExited(e -> animate(1.0, 0, 0, 0));
        setOnMousePressed(e -> { setScaleX(0.98); setScaleY(0.98); });
        setOnMouseReleased(e -> { setScaleX(1.03); setScaleY(1.03); });
    }

    public void setSelected(boolean on) {
        if (on) { if (!getStyleClass().contains("selected")) getStyleClass().add("selected"); }
        else getStyleClass().remove("selected");
    }

    private void animate(double scale, double y, double iconAngle, double openOpacity) {
        ScaleTransition st = new ScaleTransition(Duration.millis(220), this);
        st.setToX(scale);
        st.setToY(scale);
        TranslateTransition tt = new TranslateTransition(Duration.millis(220), this);
        tt.setToY(y);
        RotateTransition rt = new RotateTransition(Duration.millis(260), iconBox);
        rt.setToAngle(iconAngle == 0 ? 0 : iconAngle);
        FadeTransition ft = new FadeTransition(Duration.millis(220), open);
        ft.setToValue(openOpacity);
        new ParallelTransition(st, tt, rt, ft).play();
    }
}
