package com.grandstay.views;

import com.grandstay.db.Dao;
import com.grandstay.ui.*;
import com.grandstay.ui.Ui.Item;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.grandstay.ui.I18n.tr;
import static com.grandstay.ui.Ui.*;

/** Guests Management: stats, filters, table, add / edit form (nationality typeahead + email with domain), details, delete. */
public class GuestsView extends VBox {
    static final String SQL = "SELECT g.*, (SELECT COUNT(*) FROM reservations r WHERE r.guest_id = g.guest_id AND r.status <> 'Cancelled') AS stays, "
        + "(SELECT MAX(r.check_out_date) FROM reservations r WHERE r.guest_id = g.guest_id AND r.status <> 'Cancelled') AS last_stay "
        + "FROM guests g ORDER BY g.guest_id DESC";

    private final ObservableList<Map<String, Object>> data = FXCollections.observableArrayList();
    private final FilteredList<Map<String, Object>> filtered = new FilteredList<>(data, r -> true);
    private final TableView<Map<String, Object>> table = new TableView<>();
    private final HBox stats = new HBox(16);
    private final Label footer = lbl("", "muted");
    private final TextField search = new TextField();
    private final ComboBox<Item> natFilter = new ComboBox<>();

    public GuestsView() {
        setSpacing(22);
        setPadding(new Insets(24, 36, 36, 36));

        search.setPromptText(tr("Name, email, phone or ID number", "الاسم أو البريد أو الهاتف أو رقم الهوية"));
        search.getStyleClass().add("field");
        natFilter.getStyleClass().add("field-combo");
        natFilter.setMaxWidth(Double.MAX_VALUE);
        natFilter.setPrefWidth(220);
        search.textProperty().addListener((o, a, b) -> applyFilter());
        natFilter.valueProperty().addListener((o, a, b) -> applyFilter());
        Button clear = button(tr("Clear Filters", "مسح الفلاتر"), "btn-outline", () -> { search.clear(); natFilter.getSelectionModel().selectFirst(); });
        HBox filters = new HBox(14, field(tr("Search guests", "بحث في النزلاء"), search, false),
            field(tr("Nationality", "الجنسية"), natFilter, false), new VBox(lbl(" ", "field-label"), clear));
        filters.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(filters.getChildren().get(0), Priority.ALWAYS);
        filters.setPadding(new Insets(10, 22, 16, 22));

        buildTable();
        VBox foot = new VBox(footer);
        foot.getStyleClass().add("table-foot");
        VBox title = new VBox(lbl(tr("All guests", "كل النزلاء"), "card-title"));
        title.setPadding(new Insets(18, 22, 4, 22));

        getChildren().addAll(pageHeader(tr("Guests Management", "إدارة النزلاء"),
            tr("Manage guest profiles, contact details and stay history", "إدارة ملفات النزلاء وبيانات التواصل وسجل الإقامات"),
            button(Icons.PLUS, tr("Add New Guest", "إضافة نزيل جديد"), "btn-navy", () -> openForm(null))), stats, box(title, filters, table, foot));
        load();
        autoRefresh(this, () -> Dao.query(SQL), this::load, 6);
    }

    static String code(Map<String, Object> g) { return String.format("GU-%04d", num(g.get("guest_id"))); }

    private void applyFilter() {
        String q = search.getText().trim().toLowerCase();
        Item n = natFilter.getValue();
        filtered.setPredicate(g -> {
            if (!q.isEmpty() && !(str(g.get("full_name")) + str(g.get("email")) + str(g.get("phone")) + str(g.get("id_number"))).toLowerCase().contains(q)) return false;
            return n == null || n.id() == null || n.id().equals(g.get("nationality"));
        });
        int c = filtered.size();
        footer.setText(tr("Showing " + (c == 0 ? 0 : 1) + "–" + c + " of " + c + " guests", "عرض " + (c == 0 ? 0 : 1) + "–" + c + " من " + c + " نزيل"));
    }

    private void load() {
        async(() -> Dao.query(SQL), rows -> {
            data.setAll(rows);
            Set<String> nats = new LinkedHashSet<>();
            for (Map<String, Object> r : rows) nats.add(str(r.get("nationality")));
            List<Item> items = new ArrayList<>();
            items.add(new Item(null, tr("All nationalities", "كل الجنسيات")));
            for (String c : nats) items.add(new Item(c, Nationalities.name(c)));
            Item keep = natFilter.getValue();
            natFilter.getItems().setAll(items);
            natFilter.getSelectionModel().selectFirst();
            long inHouse = rows.stream().filter(g -> num(g.get("stays")) > 0).count();
            stats.getChildren().setAll(
                statCard(tr("Total Guests", "إجمالي النزلاء"), String.valueOf(rows.size()), "", Icons.GUEST, false),
                statCard(tr("Nationalities", "الجنسيات"), String.valueOf(nats.size()), "", Icons.GLOBE, false),
                statCard(tr("Guests with stays", "نزلاء لديهم إقامات"), String.valueOf(inHouse), "", Icons.CAL, false));
            applyFilter();
        }, e -> toast(dbError(e), true));
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        autoHeight(table, filtered, 56);
        table.setItems(filtered);
        table.setPlaceholder(new Label(tr("No guests found", "لا يوجد نزلاء")));
        table.getColumns().addAll(
            textCol(tr("Guest ID", "رقم النزيل"), GuestsView::code),
            nodeCol(tr("Guest Name", "اسم النزيل"), g -> twoLines(str(g.get("full_name")), str(g.get("email")))),
            textCol(tr("Phone Number", "رقم الهاتف"), g -> str(g.get("phone"))),
            textCol(tr("Nationality", "الجنسية"), g -> Nationalities.name(str(g.get("nationality")))),
            nodeCol(tr("ID Document", "وثيقة الهوية"), g -> twoLines(I18n.val(str(g.get("id_type"))), str(g.get("id_number")))),
            textCol(tr("Stays", "الإقامات"), g -> String.valueOf(num(g.get("stays")))),
            textCol(tr("Last Stay", "آخر إقامة"), g -> g.get("last_stay") == null ? "-" : I18n.date(date(g.get("last_stay")))),
            nodeCol(tr("Actions", "الإجراءات"), g -> {
                HBox h = new HBox(6,
                    iconButton(Icons.EYE, "icon-plain", tr("View", "عرض"), () -> showDetails(g)),
                    iconButton(Icons.PEN, "icon-plain", tr("Edit", "تعديل"), () -> openForm(g)),
                    iconButton(Icons.TRASH, "icon-danger", tr("Delete", "حذف"), () -> delete(g)));
                h.setAlignment(Pos.CENTER_LEFT);
                return h;
            }));
        table.setRowFactory(tv -> {
            TableRow<Map<String, Object>> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) showDetails(row.getItem()); });
            return row;
        });
    }

    private static Node kv(String k, String v) { return new VBox(3, lbl(k, "cell-small"), lbl(v, "cell-main")); }

    private void showDetails(Map<String, Object> g) {
        GridPane p = grid();
        add(p, kv(tr("Full Name", "الاسم الكامل"), str(g.get("full_name"))), 0, 0, 1);
        add(p, kv(tr("Nationality", "الجنسية"), Nationalities.name(str(g.get("nationality")))), 1, 0, 1);
        add(p, kv(tr("Email Address", "البريد الإلكتروني"), str(g.get("email"))), 0, 1, 1);
        add(p, kv(tr("Phone Number", "رقم الهاتف"), str(g.get("phone"))), 1, 1, 1);
        add(p, kv(tr("ID Document", "وثيقة الهوية"), I18n.val(str(g.get("id_type"))) + " · " + str(g.get("id_number"))), 0, 2, 1);
        add(p, kv(tr("Total stays", "إجمالي الإقامات"), String.valueOf(num(g.get("stays")))), 1, 2, 1);
        info(tr("Guest Details", "تفاصيل النزيل"), code(g), p, tr("Edit Guest", "تعديل النزيل"), () -> openForm(g));
    }

    private void delete(Map<String, Object> g) {
        if (num(g.get("stays")) > 0) {
            toast(tr("This guest has reservations and cannot be deleted.", "لهذا النزيل حجوزات ولا يمكن حذفه."), true);
            return;
        }
        if (!confirm(tr("Delete Guest?", "حذف النزيل؟"),
            tr("Are you sure you want to delete " + g.get("full_name") + "?", "هل أنت متأكد من حذف " + g.get("full_name") + "؟"),
            tr("Delete Guest", "حذف النزيل"))) return;
        Object id = g.get("guest_id");
        async(() -> Dao.update("DELETE FROM guests WHERE guest_id = ?", id), n -> {
            toast(tr("Guest deleted.", "تم حذف النزيل."), false);
            load();
        }, e -> toast(dbError(e), true));
    }

    private void openForm(Map<String, Object> g) {
        boolean edit = g != null;
        TextField name = new TextField(edit ? str(g.get("full_name")) : "");
        EmailField email = new EmailField(edit ? str(g.get("email")) : "");
        TextField phone = new TextField(edit ? str(g.get("phone")) : "");
        NationalityField nat = new NationalityField(edit ? str(g.get("nationality")) : null);
        ComboBox<String> idType = choice(List.of("Passport", "National ID"), edit ? str(g.get("id_type")) : "Passport");
        TextField idNo = new TextField(edit ? str(g.get("id_number")) : "");
        for (TextField t : List.of(name, phone, idNo)) t.getStyleClass().add("field");
        Label err = lbl("", "error-label");

        GridPane p = grid();
        add(p, field(tr("Full Name", "الاسم الكامل"), name, true), 0, 0, 2);
        add(p, field(tr("Email Address", "البريد الإلكتروني"), email, true), 0, 1, 2);
        add(p, field(tr("Phone Number", "رقم الهاتف"), phone, true), 0, 2, 1);
        add(p, field(tr("Nationality", "الجنسية"), nat, true), 1, 2, 1);
        add(p, field(tr("ID Type", "نوع الهوية"), idType, true), 0, 3, 1);
        add(p, field(tr("Document Number", "رقم الوثيقة"), idNo, true), 1, 3, 1);
        add(p, err, 0, 4, 2);

        boolean ok = form(edit ? tr("Edit Guest", "تعديل النزيل") : tr("Add New Guest", "إضافة نزيل جديد"),
            edit ? code(g) + " · " + g.get("full_name") : tr("Fill in the guest details", "أدخل بيانات النزيل"),
            p, tr("Save Guest", "حفظ النزيل"), "btn-navy", () -> {
                if (name.getText().isBlank()) { err.setText(tr("Required: Full Name", "مطلوب: الاسم الكامل")); return false; }
                if (!email.isValid()) { err.setText(tr("Please enter a valid email.", "من فضلك أدخل بريدًا إلكترونيًا صحيحًا.")); return false; }
                if (phone.getText().isBlank()) { err.setText(tr("Required: Phone Number", "مطلوب: رقم الهاتف")); return false; }
                if (nat.getCode() == null) { err.setText(tr("Choose a nationality from the list.", "اختر الجنسية من القائمة.")); return false; }
                if (idNo.getText().isBlank()) { err.setText(tr("Required: Document Number", "مطلوب: رقم الوثيقة")); return false; }
                return true;
            });
        if (!ok) return;
        Object[] v = {name.getText().trim(), email.getEmail(), phone.getText().trim(), nat.getCode(), idType.getValue(), idNo.getText().trim()};
        Object id = edit ? g.get("guest_id") : null;
        async(() -> edit
            ? Dao.update("UPDATE guests SET full_name=?, email=?, phone=?, nationality=?, id_type=?, id_number=? WHERE guest_id=?",
                v[0], v[1], v[2], v[3], v[4], v[5], id)
            : Dao.update("INSERT INTO guests (full_name, email, phone, nationality, id_type, id_number) VALUES (?,?,?,?,?,?)", v),
            n -> { toast(edit ? tr("Guest updated.", "تم تحديث النزيل.") : tr("Guest added.", "تمت إضافة النزيل."), false); load(); },
            e -> toast(dbError(e), true));
    }
}
