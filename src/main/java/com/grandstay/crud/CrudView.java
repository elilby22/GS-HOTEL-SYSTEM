package com.grandstay.crud;

import com.grandstay.db.Dao;
import com.grandstay.model.Employee;
import com.grandstay.model.Role;
import com.grandstay.service.HousekeepingService;
import com.grandstay.service.MessageService;
import com.grandstay.service.Passwords;
import com.grandstay.service.Session;
import com.grandstay.service.WhatsAppService;
import com.grandstay.ui.Anim;
import com.grandstay.ui.I18n;
import com.grandstay.ui.Icons;
import com.grandstay.ui.Ui;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Generic screen for any EntityDef: page header, stat cards, search + status filter, card-style table with
 * status pills and icon buttons, add / edit / delete dialogs. Database work runs off the UI thread and the list
 * refreshes by itself when another computer changes the data (live sync).
 */
public class CrudView extends VBox {

    private record Lookup(Object id, String label) {
        @Override public String toString() { return label; }
    }

    private interface DbAction { void run() throws Exception; }

    private final EntityDef def;
    private final List<FieldDef> fields;
    private final ObservableList<Map<String, Object>> data = FXCollections.observableArrayList();
    private final FilteredList<Map<String, Object>> filtered = new FilteredList<>(data, r -> true);
    private final TableView<Map<String, Object>> table = new TableView<>();
    private final HBox stats = new HBox(16);
    private final Label message = new Label();
    private final Label footer = Ui.lbl("", "muted");
    private final TextField search = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final FieldDef statusField;
    /** Employees screen: the admin manages everybody, the manager only his own (STAFF) records. */
    private final boolean employeesScreen;
    private final boolean manageAll, manageStaffOnly;
    /** Housekeeping and maintenance rows can be sent to a worker's WhatsApp. */
    private final boolean whatsapp;

    public CrudView(EntityDef def, Runnable onBack) {
        this.def = def;
        this.fields = def.fields.stream().filter(f -> !f.col.equals(def.fixedCol)).toList();
        this.statusField = fields.stream().filter(f -> f.type == FieldDef.Type.CHOICE
            && (f.col.equals("status") || f.col.equals("priority") || f.col.equals("role"))).findFirst().orElse(null);
        Role me = Session.get() == null ? null : Session.get().role();
        this.employeesScreen = "employees".equals(def.table);
        this.manageAll = me == Role.SUPER_ADMIN;
        this.manageStaffOnly = me == Role.HR_MANAGER;
        this.whatsapp = "housekeeping_tasks".equals(def.table) || "maintenance_requests".equals(def.table);
        setSpacing(22);
        setPadding(new Insets(24, 36, 36, 36));

        search.setPromptText(I18n.tr("Search…", "بحث…"));
        search.getStyleClass().add("field");
        search.textProperty().addListener((o, a, q) -> applyFilter());

        HBox filters = new HBox(14, Ui.field(I18n.tr("Search", "بحث"), search, false));
        HBox.setHgrow(filters.getChildren().get(0), Priority.ALWAYS);
        if (statusField != null) {
            List<String> vals = new ArrayList<>();
            vals.add("");
            vals.addAll(Arrays.asList(statusField.choices));
            ComboBox<String> cb = Ui.choice(vals, "");
            statusFilter.setItems(cb.getItems());
            statusFilter.setConverter(cb.getConverter());
            statusFilter.getStyleClass().add("field-combo");
            statusFilter.setPrefWidth(200);
            statusFilter.setValue("");
            statusFilter.valueProperty().addListener((o, a, b) -> applyFilter());
            filters.getChildren().add(Ui.field(label(statusField), statusFilter, false));
        }
        Button clear = Ui.button(I18n.tr("Clear Filters", "مسح الفلاتر"), "btn-outline", () -> { search.clear(); statusFilter.setValue(""); });
        Button refresh = Ui.button(Icons.UNDO, I18n.tr("Refresh", "تحديث"), "btn-outline", this::load);
        filters.getChildren().addAll(new VBox(Ui.lbl(" ", "field-label"), clear), new VBox(Ui.lbl(" ", "field-label"), refresh));
        filters.setAlignment(Pos.BOTTOM_LEFT);
        filters.setPadding(new Insets(10, 22, 16, 22));

        message.getStyleClass().add("muted");
        buildColumns();
        table.setItems(filtered);
        Ui.autoHeight(table, filtered, 54);
        table.setPlaceholder(new Label(I18n.tr("No records", "لا توجد سجلات")));
        table.setRowFactory(tv -> {
            TableRow<Map<String, Object>> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) openForm(row.getItem()); });
            return row;
        });

        VBox foot = new VBox(6, footer, message);
        foot.getStyleClass().add("table-foot");
        VBox title = new VBox(Ui.lbl(I18n.tr("All records", "كل السجلات"), "card-title"));
        title.setPadding(new Insets(18, 22, 4, 22));

        Button add = Ui.button(Icons.PLUS, I18n.tr("Add New", "إضافة جديد"), "btn-navy", () -> openForm(null));
        Node[] headActions = canAdd() ? new Node[]{add} : new Node[0];
        getChildren().addAll(Ui.pageHeader(I18n.tr(def.titleEn, def.titleAr), I18n.tr(def.subEn, def.subAr), headActions),
            stats, Ui.box(title, filters, table, foot));
        Anim.fadeUp(this, 0);
        load();
        // live sync: reload when another device changed this table
        Ui.autoRefresh(this, this::fetch, this::load, 5);
    }

    private List<Map<String, Object>> fetch() throws Exception {
        return def.fixedCol == null ? Dao.query(def.selectSql()) : Dao.query(def.selectSql(), def.fixedVal);
    }

    private void applyFilter() {
        String q = search.getText().trim().toLowerCase();
        String st = statusFilter.getValue();
        filtered.setPredicate(r -> {
            if (statusField != null && st != null && !st.isEmpty() && !st.equals(String.valueOf(r.get(statusField.col)))) return false;
            return q.isEmpty() || r.values().stream().anyMatch(v -> v != null && v.toString().toLowerCase().contains(q));
        });
        int c = filtered.size();
        footer.setText(I18n.tr("Showing " + c + " of " + data.size() + " records", "عرض " + c + " من " + data.size() + " سجل"));
    }

    private void buildStats() {
        List<Node> cards = new ArrayList<>();
        String icon = def.icon == null ? Icons.INFO : def.icon;
        cards.add(Ui.statCard(I18n.tr("Total records", "إجمالي السجلات"), String.valueOf(data.size()), "", icon, true));
        if (statusField != null && statusField.col.equals("role")) {
            long staff = data.stream().filter(r -> "STAFF".equals(r.get("role"))).count();
            cards.add(Ui.statCard(I18n.tr("System users", "مستخدمو النظام"), String.valueOf(data.size() - staff), I18n.tr("can sign in", "يمكنهم الدخول"), Icons.LOCK, false));
            cards.add(Ui.statCard(I18n.tr("Staff (no login)", "موظفون (بدون دخول)"), String.valueOf(staff), I18n.tr("cleaners and others", "عمال نظافة وغيرهم"), Icons.GUEST, false));
        } else if (statusField != null) {
            // the 3 most common status values
            Map<String, Long> counts = new LinkedHashMap<>();
            for (Map<String, Object> r : data) counts.merge(String.valueOf(r.get(statusField.col)), 1L, Long::sum);
            counts.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(def.sumCol != null || def.lowStockQty != null ? 2 : 3)
                .forEach(e -> cards.add(Ui.statCard(I18n.val(e.getKey()), String.valueOf(e.getValue()), label(statusField), Icons.CHECK, false)));
        }
        if (def.lowStockQty != null) {
            long low = data.stream().filter(r -> Ui.num(r.get(def.lowStockQty)) <= Ui.num(r.get(def.lowStockMin))).count();
            cards.add(Ui.statCard(I18n.tr("Low stock", "مخزون منخفض"), String.valueOf(low), I18n.tr("at or below the minimum", "عند الحد الأدنى أو أقل"), Icons.BELL, false));
        }
        if (def.sumCol != null) {
            BigDecimal total = data.stream().map(r -> Ui.dec(r.get(def.sumCol))).reduce(BigDecimal.ZERO, BigDecimal::add);
            cards.add(Ui.statCard(I18n.tr(def.sumLabelEn, def.sumLabelAr), I18n.money(total), "", Icons.WALLET, false));
        }
        while (cards.size() > 4) cards.remove(cards.size() - 1);
        stats.getChildren().setAll(cards);
    }

    private Button btn(String text, String styleClass) {
        Button b = new Button(text);
        b.getStyleClass().add(styleClass);
        return b;
    }

    private String label(FieldDef f) { return I18n.tr(f.en, f.ar); }

    // ---------- table ----------
    @SuppressWarnings("unchecked")
    private void buildColumns() {
        TableColumn<Map<String, Object>, String> id = new TableColumn<>("#");
        id.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get(def.pk))));
        id.setMaxWidth(80);
        table.getColumns().add(id);
        for (FieldDef f : fields) {
            if (!f.inTable) continue;
            if (f.type == FieldDef.Type.CHOICE) {
                table.getColumns().add(Ui.<Map<String, Object>>nodeCol(label(f), r -> {
                    Object v = r.get(f.col);
                    return v == null ? Ui.lbl("-", "cell-small") : Ui.pill(v.toString());
                }));
            } else {
                TableColumn<Map<String, Object>, String> c = new TableColumn<>(label(f));
                c.setCellValueFactory(d -> new SimpleStringProperty(display(d.getValue(), f)));
                table.getColumns().add(c);
            }
        }
        int buttons = 2 + (whatsapp ? 1 : 0) + ("housekeeping_tasks".equals(def.table) ? 2 : 0);
        TableColumn<Map<String, Object>, Node> actions =
            Ui.<Map<String, Object>>nodeCol(I18n.tr("Actions", "الإجراءات"), r -> {
            HBox h = new HBox(6);
            if (whatsapp) h.getChildren().add(Ui.iconButton(Icons.CHAT, "icon-wa",
                I18n.tr("Send on WhatsApp", "إرسال على واتساب"), () -> sendWhatsApp(r)));
            if ("housekeeping_tasks".equals(def.table)) {
                h.getChildren().add(Ui.iconButton(Icons.BELL, "icon-plain",
                    I18n.tr("Send a bell message to the worker", "إرسال إشعار في الجرس للموظف"), () -> sendBell(r)));
                h.getChildren().add(Ui.iconButton(Icons.CLOCK, "icon-plain",
                    I18n.tr("Set the task status", "تغيير حالة المهمة"), () -> changeTaskStatus(r)));
            }
            if (canEditRow(r)) {
                h.getChildren().addAll(
                    Ui.iconButton(Icons.PEN, "icon-plain", I18n.tr("Edit", "تعديل"), () -> openForm(r)),
                    Ui.iconButton(Icons.TRASH, "icon-danger", I18n.tr("Delete", "حذف"), () -> delete(r)));
            } else {
                h.getChildren().add(Ui.lbl("-", "cell-small"));
            }
            h.setAlignment(Pos.CENTER_LEFT);
            return h;
        });
        double need = 32.0 * buttons + 6.0 * (buttons - 1) + 16;   // the icons must never be cut off
        actions.setMinWidth(need);
        actions.setPrefWidth(need);
        table.getColumns().add(actions);
    }

    private String display(Map<String, Object> row, FieldDef f) {
        Object v = row.containsKey(f.col + "__label") ? row.get(f.col + "__label") : row.get(f.col);
        if (v == null) return "-";
        if (v instanceof BigDecimal b) return b.stripTrailingZeros().scale() < 0 ? b.toPlainString() : b.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        String s = v.toString();
        if (f.type == FieldDef.Type.CHOICE) return I18n.val(s);
        return s.endsWith(".0") && f.type == FieldDef.Type.TEXT ? s.substring(0, s.length() - 2) : s;
    }

    // ---------- database ----------
    private void load() {
        Task<List<Map<String, Object>>> t = new Task<>() {
            @Override protected List<Map<String, Object>> call() throws Exception { return fetch(); }
        };
        t.setOnSucceeded(e -> { data.setAll(t.getValue()); buildStats(); applyFilter(); show("", true, false); });
        t.setOnFailed(e -> show(I18n.tr("Database error: ", "خطأ في قاعدة البيانات: ") + t.getException().getMessage(), false, true));
        start(t);
    }

    private void run(DbAction a, String okMsg) {
        Task<Void> t = new Task<>() {
            @Override protected Void call() throws Exception { a.run(); return null; }
        };
        t.setOnSucceeded(e -> { load(); show(okMsg, true, true); });
        t.setOnFailed(e -> show(I18n.tr("Error: ", "خطأ: ") + t.getException().getMessage(), false, true));
        start(t);
    }

    private void start(Task<?> t) {
        Thread th = new Thread(t);
        th.setDaemon(true);
        th.start();
    }

    private void show(String text, boolean ok, boolean colored) {
        message.setText(text);
        message.setStyle(colored ? "-fx-font-weight: bold; -fx-text-fill: " + (ok ? "#2E9D72" : "#D9534F") + ";" : "");
    }

    private void delete(Map<String, Object> row) {
        if (row == null) return;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, I18n.tr("Delete this record?", "هل تريد حذف هذا السجل؟"), ButtonType.YES, ButtonType.NO);
        a.getDialogPane().setNodeOrientation(I18n.orientation());
        a.setHeaderText(null);
        if (a.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        Object pk = row.get(def.pk);
        run(() -> Dao.update("DELETE FROM `" + def.table + "` WHERE `" + def.pk + "` = ?", pk), I18n.tr("Deleted.", "تم الحذف."));
    }

    // ---------- form ----------
    private void openForm(Map<String, Object> row) {
        boolean edit = row != null;
        if (!canEditRow(row)) {
            show(I18n.tr("You can only edit your own staff records.", "تقدر تعدّل سجلات موظفينك بس."), false, true);
            return;
        }
        Map<String, List<Lookup>> lookups = new HashMap<>();
        try {
            for (FieldDef f : fields) {
                if (f.type == FieldDef.Type.LOOKUP) {
                    lookups.put(f.col, Dao.queryRows(f.lookupSql).stream()
                            .map(r -> new Lookup(r[0], String.valueOf(r[1]))).collect(Collectors.toList()));
                }
            }
        } catch (Exception ex) {
            show(I18n.tr("Database error: ", "خطأ في قاعدة البيانات: ") + ex.getMessage(), false, true);
            return;
        }

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(I18n.tr(def.titleEn, def.titleAr));
        DialogPane dp = d.getDialogPane();
        dp.getStylesheets().add(CrudView.class.getResource("/css/grandstay.css").toExternalForm());
        dp.getStyleClass().add(I18n.isArabic() ? "ar" : "en");
        dp.setNodeOrientation(I18n.orientation());
        ButtonType okType = new ButtonType(I18n.tr("Save", "حفظ"), ButtonBar.ButtonData.OK_DONE);
        dp.getButtonTypes().addAll(okType, new ButtonType(I18n.tr("Cancel", "إلغاء"), ButtonBar.ButtonData.CANCEL_CLOSE));

        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(12);
        g.setPadding(new Insets(20));
        Map<FieldDef, Node> controls = new LinkedHashMap<>();
        int i = 0;
        for (FieldDef f : fields) {
            if (!f.inForm) continue;
            if (lockedPhone(f, row)) {
                Label l = new Label(label(f));
                Object cur = row == null ? null : row.get(f.col);
                Node shown = new VBox(2,
                    Ui.lbl(cur == null ? "-" : String.valueOf(cur), "cell-main"),
                    Ui.lbl(I18n.tr("You cannot change this employee's phone.",
                        "مش مسموحلك تعدّل رقم التليفون للموظف ده."), "cell-small"));
                g.add(l, 0, i);
                g.add(shown, 1, i++);
                continue;
            }
            boolean req = f.required && !(f.type == FieldDef.Type.PASSWORD && edit);
            Label l = new Label(label(f) + (req ? " *" : ""));
            Node c = control(f, row, lookups.get(f.col));
            controls.put(f, c);
            g.add(l, 0, i);
            g.add(c, 1, i++);
        }
        Label err = new Label();
        err.setStyle("-fx-text-fill: #D9534F; -fx-font-weight: bold;");
        g.add(err, 0, i, 2, 1);
        dp.setContent(g);

        if (employeesScreen && !edit && manageStaffOnly) {      // the manager adds staff only, never system logins
            FieldDef roleField = fields.stream().filter(f -> "role".equals(f.col)).findFirst().orElse(null);
            Node roleControl = roleField == null ? null : controls.get(roleField);
            if (roleControl instanceof ComboBox<?> cb) {
                @SuppressWarnings("unchecked") ComboBox<String> roleBox = (ComboBox<String>) cb;
                roleBox.setValue(Role.STAFF.name());
                roleBox.setDisable(true);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        Button ok = (Button) dp.lookupButton(okType);
        ok.getStyleClass().add("btn-gold");
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                result.clear();
                for (Map.Entry<FieldDef, Node> e : controls.entrySet()) {
                    result.put(e.getKey().col, read(e.getKey(), e.getValue(), edit));
                }
                if (def.validator != null) {
                    String problem = def.validator.apply(result, edit);
                    if (problem != null) throw new IllegalArgumentException(problem);
                }
            } catch (IllegalArgumentException ex) {
                err.setText(ex.getMessage());
                ev.consume();
            }
        });

        if (d.showAndWait().filter(b -> b == okType).isPresent()) save(result, row);
    }

    /** Who may add records on this screen. */
    private boolean canAdd() {
        return !employeesScreen || manageAll || manageStaffOnly;
    }

    /** Who may edit / delete this record. On the employees screen the manager only touches his own staff. */
    private boolean canEditRow(Map<String, Object> row) {
        if (!employeesScreen) return true;
        if (manageAll) return true;
        if (!manageStaffOnly) return false;
        return row == null || "STAFF".equals(String.valueOf(row.get("role")));
    }

    /** The phone travels with whoever may edit that employee: the admin anybody, the manager his own staff. */
    private boolean lockedPhone(FieldDef f, Map<String, Object> row) {
        return employeesScreen && "phone".equals(f.col) && !canEditRow(row);
    }

    // ---------- WhatsApp (click-to-send, nothing goes out by itself) ----------
    private record WaPerson(int id, String name, String phone) {
        @Override public String toString() { return phone == null || phone.isBlank() ? name : name + "  ·  " + phone; }
    }

    private void sendWhatsApp(Map<String, Object> row) {
        List<WaPerson> people = new ArrayList<>();
        try {
            // SELECT * on purpose: an older database may not have every column, and this must still work
            for (Map<String, Object> p : Dao.query("SELECT * FROM employees")) {
                Object phone = p.get("phone");
                if (phone == null || String.valueOf(phone).isBlank()) continue;
                Object ar = p.get("full_name_ar");
                String name = I18n.isArabic() && ar != null && !String.valueOf(ar).isBlank()
                        ? String.valueOf(ar) : String.valueOf(p.get("full_name_en"));
                Object job = p.get("job_title");
                if (job != null && !String.valueOf(job).isBlank()) name = name + " - " + job;
                people.add(new WaPerson(Ui.num(p.get("employee_id")), name, String.valueOf(phone)));
            }
            people.sort(Comparator.comparing(WaPerson::name));
        } catch (Exception ex) {
            show(I18n.tr("Database error: ", "خطأ في قاعدة البيانات: ") + ex.getMessage(), false, true);
            return;
        }
        Object assignedWorker = row.get("assigned_to");
        boolean assignedHasPhone = assignedWorker != null && people.stream().anyMatch(p -> p.id() == Ui.num(assignedWorker));
        if (people.isEmpty() || (assignedWorker != null && !assignedHasPhone)) {
            Ui.toast(I18n.tr("This worker has no phone yet. Add it in Employees Management.",
                "العامل ده لسه مفيش رقم تليفون. ضيفه من إدارة الموظفين."), true);
            return;
        }

        ComboBox<WaPerson> who = new ComboBox<>(FXCollections.observableArrayList(people));
        who.setPrefWidth(320);
        Object assigned = row.get("assigned_to");
        if (assigned != null) people.stream().filter(p -> p.id() == Ui.num(assigned)).findFirst().ifPresent(who::setValue);
        if (who.getValue() == null) who.getSelectionModel().selectFirst();

        TextArea text = new TextArea(whatsAppText(row, who.getValue()));
        text.setWrapText(true);
        text.setPrefRowCount(7);
        text.setPrefWidth(360);
        who.valueProperty().addListener((o, a, b) -> text.setText(whatsAppText(row, b)));

        Label err = new Label();
        err.getStyleClass().add("error-label");
        err.setWrapText(true);

        VBox form = new VBox(10, Ui.field(I18n.tr("Send to", "إرسال إلى"), who, true),
            Ui.field(I18n.tr("Message (you can edit it)", "الرسالة (تقدر تعدّلها)"), text, true), err);
        form.setPrefWidth(470);

        boolean ok = Ui.form(I18n.tr("Send on WhatsApp", "إرسال على واتساب"),
            I18n.tr("WhatsApp opens with this message ready - you press Send there.",
                "هيفتح واتساب والرسالة جاهزة - انت بس تدوس إرسال."),
            form, I18n.tr("Open WhatsApp", "افتح واتساب"), "btn-gold",
            () -> {
                WaPerson p = who.getValue();
                if (p == null) { err.setText(I18n.tr("Pick who receives it.", "اختار مين هيستلم.")); return false; }
                if (WhatsAppService.normalize(p.phone()) == null) {
                    err.setText(I18n.tr("This phone number looks wrong: ", "الرقم ده شكله غلط: ") + p.phone()
                        + I18n.tr(" - fix it in Employees Management.", " - عدّله من إدارة الموظفين."));
                    return false;
                }
                if (text.getText() == null || text.getText().isBlank()) {
                    err.setText(I18n.tr("The message is empty.", "الرسالة فاضية."));
                    return false;
                }
                return true;
            });
        if (!ok) return;

        WaPerson person = who.getValue();
        String phone = WhatsAppService.normalize(person.phone());
        String body = text.getText().trim();
        if (WhatsAppService.open(phone, body)) {
            show(I18n.tr("WhatsApp opened for ", "اتفتح واتساب لـ ") + person.name()
                + I18n.tr(" - press Send there.", " - دوس إرسال هناك."), true, true);
        } else {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(body);
            Clipboard.getSystemClipboard().setContent(cc);
            Ui.info(I18n.tr("No browser to open WhatsApp", "مفيش برنامج يفتح واتساب"),
                I18n.tr("The message was copied. Send it to ", "الرسالة اتنسخت. ابعتها لـ ") + person.name()
                    + " (" + phone + ") " + I18n.tr("from WhatsApp or from the phone.", "من واتساب أو من التليفون."),
                new VBox(8, Ui.lbl(I18n.tr("Message", "الرسالة"), "field-label"), Ui.lbl(body, "cell-main")),
                I18n.tr("Copy again", "انسخ تاني"),
                () -> {
                    ClipboardContent c2 = new ClipboardContent();
                    c2.putString(body);
                    Clipboard.getSystemClipboard().setContent(c2);
                });
        }
    }

    /**
     * The manager sets "جاري العمل" / "تم الانتهاء" for the worker, from the housekeeping screen itself.
     * The room follows the task, so the dashboard and the reports stay right.
     */
    private void changeTaskStatus(Map<String, Object> row) {
        Object id = row.get("task_id");
        if (id == null) return;
        String current = String.valueOf(row.get("status"));
        ComboBox<String> pick = new ComboBox<>(FXCollections.observableArrayList(
                HousekeepingService.PENDING, HousekeepingService.WORKING, HousekeepingService.DONE));
        pick.getStyleClass().add("field-combo");
        pick.setMaxWidth(Double.MAX_VALUE);
        pick.setConverter(new javafx.util.StringConverter<String>() {
            @Override public String toString(String v) { return v == null ? "" : I18n.val(v); }
            @Override public String fromString(String v) { return v; }
        });
        pick.setValue(current);

        VBox form = new VBox(10, Ui.field(I18n.tr("Status", "الحالة"), pick, true));
        form.setPrefWidth(380);

        boolean ok = Ui.form(I18n.tr("Task status", "حالة المهمة"),
                I18n.tr("Done frees the room, anything else marks it as cleaning.",
                        "تم الانتهاء تخلي الغرفة متاحة، وأي حالة تانية تخليها تحت التنظيف."),
                form, I18n.tr("Save", "حفظ"), "btn-gold",
                () -> pick.getValue() != null);
        if (!ok) return;

        String status = pick.getValue();
        int taskId = Ui.num(id);
        run(() -> HousekeepingService.setStatus(taskId, status),
            I18n.tr("Task moved to ", "حالة المهمة بقت ") + I18n.val(status));
    }

    /**
     * Sends the task to the assigned worker's bell. The message carries the task, so when the worker
     * answers "جاري العمل" / "تم الانتهاء" the task and its room move with it.
     */
    private void sendBell(Map<String, Object> row) {
        Employee me = Session.get();
        Object assigned = row.get("assigned_to");
        if (assigned == null) {
            Ui.toast(I18n.tr("Pick the worker on the task first.", "اختار العامل في المهمة الأول."), true);
            return;
        }
        String email;
        try {
            List<Map<String, Object>> who = Dao.query(
                "SELECT email, full_name_en FROM employees WHERE employee_id = ?", Ui.num(assigned));
            Object e = who.isEmpty() ? null : who.get(0).get("email");
            if (e == null || String.valueOf(e).isBlank()) {
                Ui.toast(I18n.tr("This worker has no login, so the bell cannot reach him. Use WhatsApp.",
                    "العامل ده مش بيدخل النظام، فالإشعارات مش بتوصله. استخدم واتساب."), true);
                return;
            }
            email = String.valueOf(e);
        } catch (Exception ex) {
            show(I18n.tr("Database error: ", "خطأ في قاعدة البيانات: ") + ex.getMessage(), false, true);
            return;
        }
        String subject = whatsAppText(row, null).lines().findFirst().orElse(I18n.tr("Cleaning task", "مهمة تنظيف"));
        String body = whatsAppText(row, null);
        Integer taskId = row.get("task_id") == null ? null : Ui.num(row.get("task_id"));
        run(() -> MessageService.send(me == null ? "" : me.email(), subject, body,
                MessageService.EMPLOYEE, email, taskId),
            I18n.tr("Notification sent to ", "تم إرسال الإشعار لـ ") + email);
    }

    /** The message the worker receives: the job, the room, who goes, and the notes. */
    private String whatsAppText(Map<String, Object> row, WaPerson person) {
        boolean housekeeping = "housekeeping_tasks".equals(def.table);
        StringBuilder b = new StringBuilder();
        String room = String.valueOf(row.get("room_id__label") == null ? row.get("room_id") : row.get("room_id__label"));
        if (housekeeping) {
            b.append(I18n.tr("Cleaning task", "مهمة تنظيف")).append(" - ")
             .append(I18n.tr("Room", "غرفة")).append(" ").append(room).append("\n");
            if (row.get("due_date") != null)
                b.append(I18n.tr("Due date: ", "تاريخ الاستحقاق: ")).append(I18n.date(toDate(row.get("due_date")))).append("\n");
            if (row.get("notes") != null && !String.valueOf(row.get("notes")).isBlank())
                b.append(I18n.tr("Notes: ", "ملاحظات: ")).append(row.get("notes")).append("\n");
        } else {
            b.append(I18n.tr("Maintenance request", "بلاغ صيانة")).append(" - ")
             .append(I18n.tr("Room", "غرفة")).append(" ").append(room).append("\n");
            if (row.get("issue") != null)
                b.append(I18n.tr("Fault: ", "العطل: ")).append(row.get("issue")).append("\n");
            if (row.get("priority") != null)
                b.append(I18n.tr("Priority: ", "الأولوية: ")).append(I18n.val(String.valueOf(row.get("priority")))).append("\n");
        }
        if (row.get("status") != null)
            b.append(I18n.tr("Status: ", "الحالة: ")).append(I18n.val(String.valueOf(row.get("status")))).append("\n");
        if (person != null) b.append(I18n.tr("Assigned to: ", "المكلّف: ")).append(person.name()).append("\n");
        b.append("- GrandStay");
        return b.toString();
    }

    private Node control(FieldDef f, Map<String, Object> row, List<Lookup> lookups) {
        Object cur = row == null ? null : row.get(f.col);
        switch (f.type) {
            case TEXTAREA: {
                TextArea ta = new TextArea(cur == null ? "" : cur.toString());
                ta.setPrefRowCount(3);
                ta.setPrefWidth(320);
                return ta;
            }
            case DATE: {
                DatePicker dp = new DatePicker(cur == null ? null : toDate(cur));
                dp.setPrefWidth(320);
                return dp;
            }
            case CHOICE: {
                ComboBox<String> cb = new ComboBox<>(FXCollections.observableArrayList(f.choices));
                cb.setPrefWidth(320);
                cb.setConverter(new javafx.util.StringConverter<String>() {
                    @Override public String toString(String v) { return v == null ? "" : I18n.val(v); }
                    @Override public String fromString(String v) { return v; }
                });
                if (cur != null) cb.setValue(cur.toString());
                return cb;
            }
            case LOOKUP: {
                ComboBox<Lookup> cb = new ComboBox<>(FXCollections.observableArrayList(lookups));
                cb.setPrefWidth(320);
                if (cur != null) lookups.stream().filter(x -> String.valueOf(x.id()).equals(String.valueOf(cur))).findFirst().ifPresent(cb::setValue);
                return cb;
            }
            case PASSWORD: {
                com.grandstay.ui.SecretField pf = new com.grandstay.ui.SecretField(true);
                pf.setPrefWidth(320);
                if (row != null) pf.setPromptText(I18n.tr("Leave empty to keep", "اتركه فارغًا للإبقاء عليها"));
                return pf;
            }
            default: {
                TextField tf = new TextField(cur == null ? "" : cur.toString());
                tf.setPrefWidth(320);
                return tf;
            }
        }
    }

    private LocalDate toDate(Object v) {
        if (v instanceof java.sql.Date sd) return sd.toLocalDate();
        if (v instanceof LocalDate ld) return ld;
        return LocalDate.parse(v.toString().substring(0, 10));
    }

    /** Reads + validates one control. Throws IllegalArgumentException with a user message. */
    private Object read(FieldDef f, Node n, boolean edit) {
        boolean req = f.required && !(f.type == FieldDef.Type.PASSWORD && edit);
        String missing = I18n.tr("Required: ", "مطلوب: ") + label(f);
        Object v;
        switch (f.type) {
            case DATE -> v = ((DatePicker) n).getValue();
            case CHOICE -> v = ((ComboBox<?>) n).getValue();
            case LOOKUP -> { Lookup l = (Lookup) ((ComboBox<?>) n).getValue(); v = l == null ? null : l.id(); }
            case TEXTAREA -> { String s = ((TextArea) n).getText().trim(); v = s.isEmpty() ? null : s; }
            case PASSWORD -> { String s = ((com.grandstay.ui.SecretField) n).getText(); v = s.isEmpty() ? null : s; }
            default -> { String s = ((TextField) n).getText().trim(); v = s.isEmpty() ? null : s; }
        }
        if (v == null) {
            if (req) throw new IllegalArgumentException(missing);
            return null;
        }
        try {
            if (f.type == FieldDef.Type.INT) return Integer.valueOf(v.toString());
            if (f.type == FieldDef.Type.DECIMAL) return new BigDecimal(v.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(I18n.tr("Invalid number: ", "رقم غير صحيح: ") + label(f));
        }
        return v;
    }

    private void save(Map<String, Object> vals, Map<String, Object> row) {
        boolean edit = row != null;
        List<String> cols = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        for (Map.Entry<String, Object> e : vals.entrySet()) {
            FieldDef f = fields.stream().filter(x -> x.col.equals(e.getKey())).findFirst().orElseThrow();
            Object v = e.getValue();
            if (f.type == FieldDef.Type.PASSWORD) {
                if (v == null) continue;                 // keep the old password
                v = Passwords.sha256(v.toString());
            }
            cols.add(e.getKey());
            params.add(v);
        }
        if (!edit && def.fixedCol != null) { cols.add(def.fixedCol); params.add(def.fixedVal); }

        String sql;
        if (edit) {
            sql = "UPDATE `" + def.table + "` SET " + cols.stream().map(c -> "`" + c + "` = ?").collect(Collectors.joining(", "))
                + " WHERE `" + def.pk + "` = ?";
            params.add(row.get(def.pk));
        } else {
            sql = "INSERT INTO `" + def.table + "` (" + cols.stream().map(c -> "`" + c + "`").collect(Collectors.joining(", "))
                + ") VALUES (" + "?, ".repeat(cols.size() - 1) + "?)";
        }
        Object[] p = params.toArray();
        String sqlFinal = sql;
        run(() -> Dao.update(sqlFinal, p), edit ? I18n.tr("Saved.", "تم الحفظ.") : I18n.tr("Added.", "تمت الإضافة."));
    }
}
