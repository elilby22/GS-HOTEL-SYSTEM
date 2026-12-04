package com.grandstay.controller;

import com.grandstay.model.Department;
import com.grandstay.model.Employee;
import com.grandstay.model.Role;
import com.grandstay.model.Stat;
import com.grandstay.service.MessageService;
import com.grandstay.service.NotifService;
import com.grandstay.service.Session;
import com.grandstay.service.StatService;
import com.grandstay.ui.*;
import javafx.animation.FadeTransition;
import javafx.collections.FXCollections;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.scene.Cursor;
import javafx.scene.shape.Circle;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {

    @FXML private VBox sidebar;
    @FXML private Label welcome, dateLabel, userName, userRole, avatarText, sectionTitle, toast;
    @FXML private Button langBtn, logoutBtn;
    @FXML private Circle notifDot;
    @FXML private HBox statsRow;
    @FXML private GridPane grid;
    @FXML private Label searchIcon;
    @FXML private StackPane bellBox;
    @FXML private BorderPane rootPane;

    private ResourceBundle rb;
    private final List<DepartmentCard> cards = new ArrayList<>();
    private final Map<Department, Button> navByDept = new HashMap<>();
    private Button homeBtn;
    private Node homeContent;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.rb = rb;
        Employee emp = Session.get();
        if (emp == null) { SceneManager.showLogin(); return; }   // not logged in
        boolean ar = I18n.isArabic();

        welcome.setText(rb.getString("dash.welcome") + " " + emp.firstName(ar));
        dateLabel.setText(LocalDate.now().format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(I18n.locale()))
                + "  ·  " + rb.getString("dash.sample"));
        userName.setText(emp.displayName(ar));
        userRole.setText(rb.getString(emp.role().labelKey()));
        avatarText.setText(emp.initials());
        langBtn.setGraphic(Icons.of(Icons.GLOBE, 0.75));
        langBtn.setText("EN  |  العربية");
        searchIcon.setGraphic(Icons.of(Icons.SEARCH, 0.7));
        bellBox.getChildren().add(0, Icons.of(Icons.BELL, 0.75));
        bellBox.setCursor(Cursor.HAND);
        bellBox.setOnMouseClicked(e -> showNotifications());       // opens the updates menu
        Tooltip.install(bellBox, new Tooltip(I18n.tr("Notifications", "الإشعارات")));
        notifDot.setVisible(false);            // shown only while there are unread messages
        Anim.pulse(notifDot);
        refreshNotifDot();
        Anim.press(logoutBtn);

        buildSidebar(emp);
        buildStats(emp);
        buildCards(emp);
        homeContent = rootPane.getCenter();
    }

    private void buildSidebar(Employee emp) {
        StackPane mark = new StackPane(new Label("G"));
        mark.getStyleClass().add("logo-mark-small");
        Label brandName = new Label("GrandStay");
        brandName.getStyleClass().add("sidebar-brand");
        HBox brand = new HBox(10, mark, brandName);
        brand.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(brand, new Insets(0, 0, 14, 6));
        Label section = new Label(rb.getString("dash.workspace"));
        section.getStyleClass().add("section-label");
        sidebar.getChildren().addAll(brand, section);

        homeBtn = navButton(Icons.HOME, rb.getString("dash.home"), true, null);
        homeBtn.setOnAction(e -> showHome());
        sidebar.getChildren().add(homeBtn);
        for (Department d : emp.role().departments()) {
            Button nb = navButton(d.icon(), rb.getString(d.nameKey()), false, d);
            navByDept.put(d, nb);
            sidebar.getChildren().add(nb);
        }
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button out = navButton(Icons.LOGOUT, rb.getString("dash.logout"), false, null);
        out.getStyleClass().add("nav-logout");
        out.setOnAction(e -> onLogout());
        sidebar.getChildren().addAll(spacer, out);
    }

    private Button navButton(String icon, String label, boolean active, Department d) {
        Button b = new Button(label);
        b.setGraphic(Icons.of(icon, 0.92));
        b.setGraphicTextGap(12);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setMaxWidth(Double.MAX_VALUE);
        b.getStyleClass().add("nav-btn");
        if (active) b.getStyleClass().add("active");
        if (d != null) b.setOnAction(e -> openDepartment(d));
        return b;
    }

    private void buildStats(Employee emp) {
        Map<Stat, Label> values = new HashMap<>();
        List<Label> trends = new ArrayList<>();
        int i = 0;
        for (Stat s : emp.role().stats()) {
            Label title = new Label(rb.getString(s.labelKey()));
            title.getStyleClass().add("stat-title");
            Label value = new Label(s.value());
            value.getStyleClass().add("stat-value");
            Label trend = new Label(s.delta().isEmpty() ? rb.getString("stat.fixed")
                    : s.delta() + " " + rb.getString(s.periodKey()));
            trend.getStyleClass().add("stat-trend");
            values.put(s, value);
            trends.add(trend);
            VBox box = new VBox(2, title, value, trend);
            box.getStyleClass().add("stat-card");
            box.setMaxWidth(210);
            HBox.setHgrow(box, Priority.ALWAYS);
            statsRow.getChildren().add(box);
            Anim.fadeUp(box, i++ * 50);
        }
        // Replace the sample numbers with live MySQL numbers when the database is reachable.
        Task<Map<Stat, String>> t = new Task<>() {
            @Override protected Map<Stat, String> call() throws Exception { return StatService.load(); }
        };
        t.setOnSucceeded(e -> {
            t.getValue().forEach((k, v) -> { Label l = values.get(k); if (l != null) l.setText(v); });
            trends.forEach(l -> l.setText(""));
        });
        t.setOnFailed(e -> {
            Label l = new Label(I18n.tr("Database not connected — numbers above are sample data. Use the login screen to create / check the database.",
                "قاعدة البيانات غير متصلة — الأرقام أعلاه تجريبية. استخدم شاشة الدخول لإنشاء / فحص القاعدة."));
            l.setWrapText(true);
            l.getStyleClass().add("db-status");
            l.setMaxWidth(Double.MAX_VALUE);
            // Own line under the cards. Inside statsRow it stole the whole width and squeezed
            // the seven cards down to a few pixels, so their numbers never showed.
            if (statsRow.getParent() instanceof Pane parent) {
                int at = parent.getChildren().indexOf(statsRow);
                if (at >= 0) { parent.getChildren().add(at + 1, l); return; }
            }
            statsRow.getChildren().add(l);
        });
        Thread th = new Thread(t);
        th.setDaemon(true);
        th.start();
    }

    private void buildCards(Employee emp) {
        sectionTitle.setText(rb.getString("dash.departments") + "  ·  " + emp.role().departments().size());
        for (int c = 0; c < 4; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }
        int i = 0;
        for (Department d : emp.role().departments()) {
            DepartmentCard card = new DepartmentCard(d, rb);
            card.setOnMouseClicked(e -> { select(card); openDepartment(d); });
            cards.add(card);
            grid.add(card, i % 4, i / 4);
            GridPane.setFillWidth(card, true);
            Anim.fadeUp(card, 150 + i * 70);
            i++;
        }
    }

    private void select(DepartmentCard picked) {
        cards.forEach(c -> c.setSelected(c == picked));
    }

    /** Opens the department's screen in the centre area. */
    private void openDepartment(Department d) {
        Node page;
        try {
            page = Screens.create(d, rb, this::showHome);
        } catch (Throwable ex) {                      // never fail silently: show why the section did not open
            ex.printStackTrace();
            Label l = new Label(I18n.tr("Could not open this section: ", "تعذر فتح هذا القسم: ") + ex);
            l.setWrapText(true);
            l.getStyleClass().add("error-label");
            VBox v = new VBox(l);
            v.setPadding(new Insets(30));
            page = v;
        }
        showPage(page, d);
    }

    /** Shows a department screen in the centre area (sidebar and header logic stay). */
    private void showPage(Node page, Department d) {
        rootPane.setCenter(page);
        setActive(navByDept.get(d));
    }

    private void showHome() {
        rootPane.setCenter(homeContent);
        setActive(homeBtn);
    }

    private void setActive(Button active) {
        homeBtn.getStyleClass().remove("active");
        navByDept.values().forEach(b -> b.getStyleClass().remove("active"));
        if (active != null) active.getStyleClass().add("active");
    }

    /** The bell button: my messages plus what is waiting in the database. */
    private void showNotifications() {
        if (notifDot != null) notifDot.setVisible(false);
        Employee me = Session.get();
        String email = me == null ? "" : me.email();
        String roleName = me == null ? "" : me.role().name();
        boolean admin = me != null && me.role() == Role.SUPER_ADMIN;
        boolean manager = me != null && me.role() == Role.HR_MANAGER;   // "المسؤول"

        VBox panel = new VBox(0);
        panel.getStyleClass().add("notif-panel");
        panel.getStyleClass().add(I18n.isArabic() ? "ar" : "en");     // same font rules as the page
        panel.setNodeOrientation(I18n.orientation());
        panel.getStylesheets().add(getClass().getResource("/css/grandstay.css").toExternalForm());
        if (bellBox.getScene() != null) panel.getStylesheets().addAll(bellBox.getScene().getStylesheets());

        Label title = new Label(I18n.tr("Notifications", "الإشعارات"));
        title.getStyleClass().add("notif-title");
        HBox head = new HBox(8, title);
        head.setAlignment(Pos.CENTER_LEFT);
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        head.getChildren().add(gap);
        if (admin || manager) {                       // the system admin and the manager send messages
            Button compose = new Button(I18n.tr("+ New message", "+ رسالة جديدة"));
            compose.getStyleClass().add("notif-new-btn");
            compose.setOnAction(e -> composeMessage());
            head.getChildren().add(compose);
        }
        panel.getChildren().add(head);

        VBox body = new VBox(0);
        Label wait = new Label(I18n.tr("Checking for updates…", "بيدوّر على تحديثات…"));
        wait.getStyleClass().add("notif-empty");
        wait.setWrapText(true);
        wait.setMaxWidth(Double.MAX_VALUE);
        body.getChildren().add(wait);

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(380);
        scroll.getStyleClass().add("clear-scroll");
        panel.getChildren().add(scroll);

        Popup pop = new Popup();
        pop.setAutoHide(true);
        pop.getContent().add(panel);

        Bounds b = bellBox.localToScreen(bellBox.getBoundsInLocal());
        if (b != null) {
            double w = 340;
            double x = b.getMaxX() - w;                       // right edges aligned with the bell
            double y = b.getMaxY() + 8;
            javafx.geometry.Rectangle2D vb = Screen.getPrimary().getVisualBounds();
            if (x + w > vb.getMaxX() - 8) x = vb.getMaxX() - w - 8;
            if (x < vb.getMinX() + 8) x = vb.getMinX() + 8;
            pop.show(bellBox, x, y);
        }

        Task<Object[]> task = new Task<>() {
            @Override protected Object[] call() throws Exception {
                List<MessageService.Msg> msgs = MessageService.inbox(email, roleName);
                MessageService.markRead(email, msgs);     // opening the panel counts as reading them
                List<NotifService.Note> notes = NotifService.load();
                return new Object[]{msgs, notes};
            }
        };
        task.setOnSucceeded(e -> {
            @SuppressWarnings("unchecked")
            List<MessageService.Msg> msgs = (List<MessageService.Msg>) task.getValue()[0];
            @SuppressWarnings("unchecked")
            List<NotifService.Note> notes = (List<NotifService.Note>) task.getValue()[1];

            body.getChildren().setAll(sectionLabel(I18n.tr("Messages", "الرسائل")));
            if (msgs.isEmpty()) {
                body.getChildren().add(emptyLabel(I18n.tr("No messages yet.", "مفيش رسائل.")));
            } else {
                for (MessageService.Msg m : msgs) body.getChildren().add(messageItem(m));
            }

            body.getChildren().add(sectionLabel(I18n.tr("Updates", "تحديثات")));
            boolean any = false;
            for (NotifService.Note n : notes) {
                if (n.count() <= 0) continue;
                any = true;
                body.getChildren().add(noteLine(n));
            }
            if (!any) body.getChildren().add(emptyLabel(I18n.tr("No new updates. Everything is up to date.",
                    "مفيش تحديثات جديدة، كل حاجة محدّثة.")));
            body.getChildren().add(footLabel());
        });
        task.setOnFailed(e -> {
            body.getChildren().setAll(emptyLabel(I18n.tr(
                    "Database not connected, so there are no live updates yet.",
                    "قاعدة البيانات مش متصلة، فمفيش تحديثات مباشرة دلوقتي.")));
            body.getChildren().add(footLabel());
        });
        Thread th = new Thread(task);
        th.setDaemon(true);
        th.start();
    }

    /** One message in the bell menu. Unread ones carry a gold bar and a dot. */
    private Node messageItem(MessageService.Msg m) {
        String preview = m.body().length() > 200 ? m.body().substring(0, 200) + "…" : m.body();
        Label subject = new Label((m.read() ? "" : "● ") + m.subject());
        subject.getStyleClass().add(m.read() ? "msg-subject" : "msg-subject-unread");
        subject.setWrapText(true);
        subject.setMaxWidth(Double.MAX_VALUE);
        Label text = new Label(preview);
        text.getStyleClass().add("msg-body");
        text.setWrapText(true);
        text.setMaxWidth(Double.MAX_VALUE);
        Label meta = new Label(m.from() + "  ·  " + m.when());
        meta.getStyleClass().add("msg-meta");
        VBox box = new VBox(2, subject, text, meta);
        box.getStyleClass().add("msg-item");
        if (!m.read()) box.getStyleClass().add("unread");

        // the employee answers with the state of the task; it goes to the admin and the manager
        Button working = new Button(I18n.tr("In progress", "جاري العمل"));
        working.getStyleClass().add("btn-outline-sm");
        working.setOnAction(e -> reportStatus(m, MessageService.WORKING, working));
        Button done = new Button(I18n.tr("Done", "تم الانتهاء"));
        done.getStyleClass().add("btn-navy-sm");
        done.setOnAction(e -> reportStatus(m, MessageService.DONE, done));
        HBox reply = new HBox(6, working, done);
        reply.setPadding(new Insets(4, 0, 0, 0));
        box.getChildren().add(reply);
        return box;
    }

    /** Sends "جاري العمل" / "تم الانتهاء" for one message, to the system admin and the manager. */
    private void reportStatus(MessageService.Msg m, String status, Button pressed) {
        Employee me = Session.get();
        if (me == null) return;
        pressed.setDisable(true);
        Task<Void> t = new Task<>() {
            @Override protected Void call() throws Exception {
                MessageService.sendStatus(me.email(), me.displayName(I18n.isArabic()), m, status);
                return null;
            }
        };
        t.setOnSucceeded(e -> Ui.toast(I18n.tr("Status sent: ", "تم إرسال الحالة: ") + MessageService.statusLabel(status), false));
        t.setOnFailed(e -> { pressed.setDisable(false); Ui.toast(Ui.dbError(t.getException()), true); });
        Thread th = new Thread(t);
        th.setDaemon(true);
        th.start();
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("notif-section");
        return l;
    }

    private Label emptyLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("notif-empty");
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private Label footLabel() {
        return sectionLabel(I18n.tr("Click outside to close", "اضغط في أي مكان تاني عشان تقفل"));
    }

    /** Red dot on the bell: only while the logged-in employee has unread messages. */
    private void refreshNotifDot() {
        Employee me = Session.get();
        if (me == null || notifDot == null) return;
        Task<Integer> t = new Task<>() {
            @Override protected Integer call() throws Exception {
                return MessageService.unread(me.email(), me.role().name());
            }
        };
        t.setOnSucceeded(e -> { boolean on = t.getValue() != null && t.getValue() > 0; notifDot.setVisible(on); });
        t.setOnFailed(e -> notifDot.setVisible(false));      // no database: no unread marker
        Thread th = new Thread(t);
        th.setDaemon(true);
        th.start();
    }

    /** System admin: write a message to everyone, to a role, or to one employee. */
    private void composeMessage() {
        Employee me = Session.get();
        if (me == null) return;

        List<Ui.Item> targets = new ArrayList<>();
        targets.add(new Ui.Item(MessageService.ALL, I18n.tr("All employees", "كل الموظفين"), null));
        for (Role r : Role.values()) {
            if (!r.canLogin()) continue;
            targets.add(new Ui.Item(MessageService.ROLE + ":" + r.name(),
                    I18n.tr("Everyone with the role: ", "كل اللي دوره: ") + rb.getString(r.labelKey()), null));
        }
        try {
            for (MessageService.Person p : MessageService.loggablePeople()) {
                String name = I18n.isArabic() && !p.nameAr().isBlank() ? p.nameAr() : p.nameEn();
                targets.add(new Ui.Item(MessageService.EMPLOYEE + ":" + p.email(), name + "  ·  " + p.email(), null));
            }
        } catch (Exception ex) {
            Ui.toast(Ui.dbError(ex), true);      // listing people needs the database
            return;
        }

        ComboBox<Ui.Item> who = new ComboBox<>(FXCollections.observableArrayList(targets));
        who.getStyleClass().add("field-combo");
        who.setMaxWidth(Double.MAX_VALUE);
        who.getSelectionModel().selectFirst();

        TextField subject = new TextField();
        subject.getStyleClass().add("field");
        TextArea text = new TextArea();
        text.getStyleClass().add("field-like");
        text.setWrapText(true);
        text.setPrefRowCount(5);

        Label err = new Label();
        err.getStyleClass().add("error-label");
        err.setWrapText(true);

        VBox form = new VBox(10,
                Ui.field(I18n.tr("To", "إلى"), who, true),
                Ui.field(I18n.tr("Subject", "الموضوع"), subject, true),
                Ui.field(I18n.tr("Message", "الرسالة"), text, true),
                err);
        form.setPrefWidth(470);

        boolean ok = Ui.form(I18n.tr("Send a message", "إرسال رسالة"),
                I18n.tr("It appears in the employee's bell menu.", "هتظهر في قائمة الإشعارات عند الموظف."),
                form, I18n.tr("Send", "إرسال"), "btn-gold",
                () -> {
                    if (subject.getText() == null || subject.getText().isBlank()
                            || text.getText() == null || text.getText().isBlank()) {
                        err.setText(I18n.tr("Write a subject and a message first.", "اكتب الموضوع والرسالة الأول."));
                        return false;
                    }
                    return true;
                });
        if (!ok) return;

        String target = String.valueOf(who.getValue().id());
        String type = MessageService.ALL;
        String value = "";
        if (target.startsWith(MessageService.ROLE + ":")) {
            type = MessageService.ROLE;
            value = target.substring(MessageService.ROLE.length() + 1);
        } else if (target.startsWith(MessageService.EMPLOYEE + ":")) {
            type = MessageService.EMPLOYEE;
            value = target.substring(MessageService.EMPLOYEE.length() + 1);
        }
        try {
            MessageService.send(me.email(), subject.getText().trim(), text.getText().trim(), type, value);
            Ui.toast(I18n.tr("Message sent.", "تم إرسال الرسالة."), false);
        } catch (Exception ex) {
            Ui.toast(Ui.dbError(ex), true);
        }
    }

    private Label noteLine(NotifService.Note n) {
        String text = switch (n.key()) {
            case "unpaid"      -> I18n.tr(n.count() + " unpaid invoice" + (n.count() == 1 ? "" : "s"),
                                          "فواتير غير مدفوعة: " + n.count());
            case "arrivals"    -> I18n.tr(n.count() + " arrival" + (n.count() == 1 ? "" : "s") + " today",
                                          "وصول اليوم: " + n.count());
            case "cleaning"    -> I18n.tr(n.count() + " room" + (n.count() == 1 ? "" : "s") + " to clean",
                                          "غرف محتاجة تنظيف: " + n.count());
            case "maintenance" -> I18n.tr(n.count() + " open maintenance request" + (n.count() == 1 ? "" : "s"),
                                          "طلبات صيانة مفتوحة: " + n.count());
            case "lowstock"    -> I18n.tr(n.count() + " item" + (n.count() == 1 ? "" : "s") + " below minimum stock",
                                          "أصناف تحت الحد الأدنى: " + n.count());
            default -> "";
        };
        Label l = new Label("•  " + text);
        l.getStyleClass().add("notif-item");
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);   // full-width row, so the separators line up
        return l;
    }

    @FXML
    private void onToggleLang() {
        I18n.toggle();
        SceneManager.reload();
    }

    @FXML
    private void onLogout() {
        Session.clear();
        SceneManager.showLogin();
    }
}
