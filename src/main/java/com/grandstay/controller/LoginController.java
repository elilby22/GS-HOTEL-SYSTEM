package com.grandstay.controller;

import com.grandstay.db.Database;
import com.grandstay.db.SchemaInstaller;
import com.grandstay.model.Employee;
import com.grandstay.service.AuthService;
import com.grandstay.service.Session;
import com.grandstay.ui.*;
import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private VBox card;
    @FXML private VBox accounts;
    @FXML private TextField email;
    @FXML private SecretField password;
    @FXML private Label error;
    @FXML private Button signIn;
    @FXML private Button langBtn;

    private ResourceBundle rb;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.rb = rb;
        langBtn.setGraphic(Icons.of(Icons.GLOBE, 0.75));
        langBtn.setText("EN  |  العربية");
        Anim.press(signIn);
        Anim.fadeUp(card, 0);

        buildDbStatus();
        email.setOnAction(e -> password.requestFocus());
        password.setOnAction(e -> onSignIn());

        int i = 0;
        for (Employee emp : AuthService.all()) {
            Button b = new Button(emp.displayName(I18n.isArabic()) + "   ·   " + rb.getString(emp.role().labelKey()));
            b.getStyleClass().add("account-btn");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> { email.setText(emp.email()); password.clear(); password.requestFocus(); });
            accounts.getChildren().add(b);
            Anim.fadeUp(b, 200 + i++ * 40);
        }
    }

    @FXML
    private void onToggleLang() {
        I18n.toggle();
        SceneManager.reload();
    }

    @FXML
    private void onSignIn() {
        error.setText("");
        signIn.setDisable(true);
        signIn.setText(rb.getString("login.signingIn"));
        String mail = email.getText(), pass = password.getText();

        Task<Optional<Employee>> t = new Task<>() {
            @Override protected Optional<Employee> call() { return AuthService.authenticate(mail, pass); }
        };
        t.setOnSucceeded(e -> {
            Optional<Employee> result = t.getValue();
            if (result.isPresent()) {
                Session.set(result.get());
                SceneManager.showDashboard();
            } else {
                fail();
            }
        });
        t.setOnFailed(e -> fail());
        Thread th = new Thread(t);
        th.setDaemon(true);
        th.start();
    }

    private void fail() {
        signIn.setDisable(false);
        signIn.setText(rb.getString("login.signIn"));
        error.setText(rb.getString("login.error"));
        Anim.shake(card);
    }

    // ---------- database status (so a missing MySQL is obvious, not a silent empty screen) ----------
    private void buildDbStatus() {
        Label msg = new Label(I18n.tr("Checking database…", "جارٍ فحص قاعدة البيانات…"));
        msg.setWrapText(true);
        msg.getStyleClass().add("muted");
        Button action = new Button();
        action.getStyleClass().add("btn-outline");
        action.setVisible(false);
        action.setManaged(false);
        VBox box = new VBox(8, msg, action);
        box.getStyleClass().add("db-status");
        card.getChildren().add(Math.min(2, card.getChildren().size()), box);
        refreshDb(msg, action);
    }

    private void refreshDb(Label msg, Button action) {
        Ui.async(SchemaInstaller::check, r -> {
            msg.getStyleClass().removeAll("muted", "ok-text", "warn-text", "error-label");
            action.setVisible(r.status() != SchemaInstaller.Status.READY);
            action.setManaged(r.status() != SchemaInstaller.Status.READY);
            switch (r.status()) {
                case READY -> {
                    msg.getStyleClass().add("ok-text");
                    msg.setText(I18n.tr("MySQL connected — database is ready.", "MySQL متصل — قاعدة البيانات جاهزة."));
                }
                case NO_DATABASE -> {
                    msg.getStyleClass().add("warn-text");
                    msg.setText(I18n.tr("MySQL is running but the GrandStay database is not created yet.",
                        "MySQL شغال لكن قاعدة بيانات GrandStay لم تُنشأ بعد."));
                    action.setText(I18n.tr("Create the database now", "إنشاء قاعدة البيانات الآن"));
                    action.setOnAction(e -> installDb(msg, action));
                }
                default -> {
                    msg.getStyleClass().add("error-label");
                    msg.setText(I18n.tr("Cannot connect to MySQL. Start MySQL and check db.properties (user / password).\n",
                        "تعذر الاتصال بـ MySQL. شغّل MySQL وراجع ملف db.properties (المستخدم / كلمة المرور).\n")
                        + Database.describe() + "\n" + r.detail());
                    action.setText(I18n.tr("Retry", "إعادة المحاولة"));
                    action.setOnAction(e -> refreshDb(msg, action));
                }
            }
        }, e -> msg.setText(e.toString()));
    }

    private void installDb(Label msg, Button action) {
        if (!Ui.confirm(I18n.tr("Create / reset the database?", "إنشاء / إعادة ضبط قاعدة البيانات؟"),
            I18n.tr("This DROPS the GrandStay database (if it exists) and creates it again with sample data.",
                "سيتم حذف قاعدة GrandStay (إن وُجدت) وإنشاؤها من جديد ببيانات تجريبية."),
            I18n.tr("Create", "إنشاء"))) return;
        action.setDisable(true);
        Ui.async(() -> { SchemaInstaller.install(); return true; }, ok -> {
            action.setDisable(false);
            Ui.toast(I18n.tr("Database created.", "تم إنشاء قاعدة البيانات."), false);
            refreshDb(msg, action);
        }, e -> {
            action.setDisable(false);
            Ui.toast(Ui.dbError(e), true);
        });
    }
}
