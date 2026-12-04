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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static com.grandstay.ui.I18n.tr;
import static com.grandstay.ui.Ui.*;

/** Reservations: stats, filters, table with view / edit / delete, add + edit form with live room availability. */
public class ReservationsView extends VBox {
    static final String SQL = "SELECT r.*, g.full_name, g.email, g.phone, rm.room_number, rm.type AS room_type, rm.price_per_night "
        + "FROM reservations r JOIN guests g ON g.guest_id = r.guest_id JOIN rooms rm ON rm.room_id = r.room_id "
        + "ORDER BY r.reservation_id DESC";
    static final List<String> STATUSES = List.of("Pending", "Confirmed", "Checked-in", "Checked-out", "Cancelled");

    private final ObservableList<Map<String, Object>> data = FXCollections.observableArrayList();
    private final FilteredList<Map<String, Object>> filtered = new FilteredList<>(data, r -> true);
    private final TableView<Map<String, Object>> table = new TableView<>();
    private final HBox stats = new HBox(16);
    private final Label footer = lbl("", "muted");
    private final TextField search = new TextField();
    private final ComboBox<String> status = choice(List.of("", "Confirmed", "Pending", "Checked-in", "Checked-out", "Cancelled"), "");
    private final DatePicker fIn = new DatePicker(), fOut = new DatePicker();

    public ReservationsView() {
        setSpacing(22);
        setPadding(new Insets(24, 36, 36, 36));

        Button add = button(Icons.PLUS, tr("Add New Reservation", "إضافة حجز جديد"), "btn-navy", () -> openForm(null));

        search.setPromptText(tr("Reservation ID or Guest Name", "رقم الحجز أو اسم النزيل"));
        search.getStyleClass().add("field");
        fIn.getStyleClass().add("field-combo");
        fOut.getStyleClass().add("field-combo");
        Runnable apply = this::applyFilter;
        search.textProperty().addListener((o, a, b) -> apply.run());
        status.valueProperty().addListener((o, a, b) -> apply.run());
        fIn.valueProperty().addListener((o, a, b) -> apply.run());
        fOut.valueProperty().addListener((o, a, b) -> apply.run());
        Button clear = button(tr("Clear Filters", "مسح الفلاتر"), "btn-outline", () -> {
            search.clear(); status.setValue(""); fIn.setValue(null); fOut.setValue(null);
        });
        HBox filters = new HBox(14, field(tr("Search reservations", "بحث في الحجوزات"), search, false),
            field(tr("Status", "الحالة"), status, false), field(tr("Check-in Date", "تاريخ الوصول"), fIn, false),
            field(tr("Check-out Date", "تاريخ المغادرة"), fOut, false), new VBox(lbl(" ", "field-label"), clear));
        filters.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(filters.getChildren().get(0), Priority.ALWAYS);
        filters.setPadding(new Insets(10, 22, 16, 22));

        buildTable();
        VBox foot = new VBox(footer);
        foot.getStyleClass().add("table-foot");
        VBox box = box(new VBox(lbl(tr("All reservations", "كل الحجوزات"), "card-title")) {{ setPadding(new Insets(18, 22, 4, 22)); }},
            filters, table, foot);

        getChildren().addAll(pageHeader(tr("Reservations", "الحجوزات"),
            tr("Manage hotel reservations and booking details", "إدارة حجوزات الفندق وتفاصيلها"), add), stats, box);
        load();
        autoRefresh(this, () -> Dao.query(SQL), this::load, 6);
    }

    static String code(Map<String, Object> r) { return "GS-" + (1000 + num(r.get("reservation_id"))); }

    private void applyFilter() {
        String q = search.getText().trim().toLowerCase();
        filtered.setPredicate(r -> {
            if (!q.isEmpty() && !(code(r) + " " + str(r.get("full_name"))).toLowerCase().contains(q)) return false;
            String st = status.getValue();
            if (st != null && !st.isEmpty() && !st.equals(r.get("status"))) return false;
            if (fIn.getValue() != null && !fIn.getValue().equals(date(r.get("check_in_date")))) return false;
            if (fOut.getValue() != null && !fOut.getValue().equals(date(r.get("check_out_date")))) return false;
            return true;
        });
        updateFooter();
    }

    private void updateFooter() {
        int n = filtered.size();
        footer.setText(tr("Showing " + (n == 0 ? 0 : 1) + "–" + n + " of " + n + " reservations",
            "عرض " + (n == 0 ? 0 : 1) + "–" + n + " من " + n + " حجز"));
    }

    private void load() {
        async(() -> Dao.query(SQL), rows -> {
            data.setAll(rows);
            long c = rows.stream().filter(r -> "Confirmed".equals(r.get("status"))).count();
            long p = rows.stream().filter(r -> "Pending".equals(r.get("status"))).count();
            long i = rows.stream().filter(r -> "Checked-in".equals(r.get("status"))).count();
            stats.getChildren().setAll(
                statCard(tr("Total Reservations", "إجمالي الحجوزات"), String.valueOf(rows.size()), "", Icons.CAL, false),
                statCard(tr("Confirmed", "مؤكدة"), String.valueOf(c), "", Icons.CHECK, false),
                statCard(tr("Pending", "قيد الانتظار"), String.valueOf(p), "", Icons.CLOCK, false),
                statCard(tr("Checked-in", "تم الدخول"), String.valueOf(i), "", Icons.EXIT, false));
            updateFooter();
        }, e -> toast(dbError(e), true));
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        autoHeight(table, filtered, 54);
        table.setItems(filtered);
        table.setPlaceholder(new Label(tr("No reservations found", "لا توجد حجوزات")));
        table.getColumns().addAll(
            textCol(tr("Res. ID", "رقم الحجز"), ReservationsView::code),
            nodeCol(tr("Guest Name", "اسم النزيل"), r -> lbl(str(r.get("full_name")), "cell-main")),
            textCol(tr("Room Number", "رقم الغرفة"), r -> str(r.get("room_number"))),
            textCol(tr("Check-in", "الوصول"), r -> I18n.dateTable(date(r.get("check_in_date")))),
            textCol(tr("Check-out", "المغادرة"), r -> I18n.dateTable(date(r.get("check_out_date")))),
            textCol(tr("Guests", "الأفراد"), r -> String.valueOf(num(r.get("adults")) + num(r.get("children")))),
            textCol(tr("Booked", "تاريخ الحجز"), r -> I18n.dateTable(date(r.get("reservation_date")))),
            textCol(tr("Price", "السعر"), r -> I18n.money(dec(r.get("price")))),
            nodeCol(tr("Status", "الحالة"), r -> pill(str(r.get("status")))),
            nodeCol(tr("Actions", "الإجراءات"), r -> {
                HBox h = new HBox(6,
                    iconButton(Icons.EYE, "icon-plain", tr("View", "عرض"), () -> showDetails(r)),
                    iconButton(Icons.PEN, "icon-plain", tr("Edit", "تعديل"), () -> openForm(r)),
                    iconButton(Icons.TRASH, "icon-danger", tr("Delete", "حذف"), () -> delete(r)));
                h.setAlignment(Pos.CENTER_LEFT);
                return h;
            }));
        // column widths tuned so the status pill and the three action icons always fit on screen
        double[] widths = {78, 118, 66, 110, 112, 62, 104, 100, 92, 124};
        for (int i = 0; i < widths.length && i < table.getColumns().size(); i++)
            table.getColumns().get(i).setPrefWidth(widths[i]);
        table.setRowFactory(tv -> {
            TableRow<Map<String, Object>> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) showDetails(row.getItem()); });
            return row;
        });
    }

    // ---------- details ----------
    private static Node kv(String k, Node v) {
        return new VBox(3, lbl(k, "cell-small"), v);
    }
    private static Node kv(String k, String v) { return kv(k, lbl(v, "cell-main")); }

    private void showDetails(Map<String, Object> r) {
        GridPane g = grid();
        add(g, new HBox(10, kv(tr("Reservation ID", "رقم الحجز"), code(r)), pill(str(r.get("status")))), 0, 0, 2);
        add(g, kv(tr("Guest Name", "اسم النزيل"), str(r.get("full_name"))), 0, 1, 1);
        add(g, kv(tr("Creation Date", "تاريخ الإنشاء"), I18n.date(date(r.get("reservation_date")))), 1, 1, 1);
        add(g, kv(tr("Email Address", "البريد الإلكتروني"), str(r.get("email"))), 0, 2, 1);
        add(g, kv(tr("Phone Number", "رقم الهاتف"), str(r.get("phone"))), 1, 2, 1);
        add(g, kv(tr("Room Number & Room Type", "رقم الغرفة ونوعها"), str(r.get("room_number")) + " · " + I18n.val(str(r.get("room_type")))), 0, 3, 1);
        add(g, kv(tr("Adults & Children", "البالغون والأطفال"), tr(num(r.get("adults")) + " adults · " + num(r.get("children")) + " child",
            num(r.get("adults")) + " بالغ · " + num(r.get("children")) + " طفل")), 1, 3, 1);
        add(g, kv(tr("Check-In Date", "تاريخ الوصول"), I18n.date(date(r.get("check_in_date")))), 0, 4, 1);
        add(g, kv(tr("Check-Out Date", "تاريخ المغادرة"), I18n.date(date(r.get("check_out_date")))), 1, 4, 1);
        add(g, kv(tr("Price", "السعر"), I18n.money(dec(r.get("price")))), 0, 5, 1);
        Label notes = lbl(str(r.get("notes")).isEmpty() ? "-" : str(r.get("notes")), "cell-main");
        notes.setWrapText(true);
        VBox nb = new VBox(4, lbl(tr("Special Requests / Notes", "طلبات خاصة / ملاحظات"), "cell-small"), notes);
        nb.getStyleClass().add("note-box");
        add(g, nb, 0, 6, 2);
        info(tr("Reservation Details", "تفاصيل الحجز"), tr("Guest information and stay overview", "معلومات النزيل ونظرة عامة على الإقامة"),
            g, tr("Edit Reservation", "تعديل الحجز"), () -> openForm(r));
    }

    // ---------- delete ----------
    private void delete(Map<String, Object> r) {
        if (!confirm(tr("Delete Reservation?", "حذف الحجز؟"),
            tr("Are you sure you want to delete reservation " + code(r) + " for " + r.get("full_name") + "?\nThis cannot be undone.",
               "هل أنت متأكد من حذف الحجز " + code(r) + " للنزيل " + r.get("full_name") + "؟\nلا يمكن التراجع."),
            tr("Delete Reservation", "حذف الحجز"))) return;
        Object id = r.get("reservation_id");
        async(() -> Dao.update("DELETE FROM reservations WHERE reservation_id = ?", id), n -> {
            toast(tr("Reservation deleted.", "تم حذف الحجز."), false);
            load();
        }, e -> toast(dbError(e), true));
    }

    // ---------- add / edit ----------
    private record Lists(List<Map<String, Object>> guests, List<Map<String, Object>> rooms) { }

    private void openForm(Map<String, Object> row) {
        async(() -> new Lists(Dao.query("SELECT guest_id, full_name FROM guests ORDER BY full_name"),
                Dao.query("SELECT room_id, room_number, type, price_per_night FROM rooms ORDER BY room_number")),
            l -> showForm(row, l), e -> toast(dbError(e), true));
    }

    private void showForm(Map<String, Object> row, Lists l) {
        boolean edit = row != null;
        ComboBox<Item> guest = new ComboBox<>();
        for (Map<String, Object> g : l.guests()) guest.getItems().add(new Item(g.get("guest_id"), str(g.get("full_name"))));
        ComboBox<Item> room = new ComboBox<>();
        for (Map<String, Object> r : l.rooms())
            room.getItems().add(new Item(r.get("room_id"), r.get("room_number") + " — " + I18n.val(str(r.get("type"))), r.get("price_per_night")));
        guest.setMaxWidth(Double.MAX_VALUE);
        room.setMaxWidth(Double.MAX_VALUE);
        guest.getStyleClass().add("field-combo");
        room.getStyleClass().add("field-combo");
        if (edit) {
            guest.getItems().stream().filter(i -> num(i.id()) == num(row.get("guest_id"))).findFirst().ifPresent(guest::setValue);
            room.getItems().stream().filter(i -> num(i.id()) == num(row.get("room_id"))).findFirst().ifPresent(room::setValue);
        }
        DatePicker dIn = new DatePicker(edit ? date(row.get("check_in_date")) : null);
        DatePicker dOut = new DatePicker(edit ? date(row.get("check_out_date")) : null);
        DatePicker dRes = new DatePicker(edit ? date(row.get("reservation_date")) : LocalDate.now());
        for (DatePicker d : List.of(dIn, dOut, dRes)) { d.getStyleClass().add("field-combo"); d.setMaxWidth(Double.MAX_VALUE); }
        TextField adults = new TextField(edit ? String.valueOf(num(row.get("adults"))) : "2");
        TextField children = new TextField(edit ? String.valueOf(num(row.get("children"))) : "0");
        ComboBox<String> st = choice(STATUSES, edit ? str(row.get("status")) : "Pending");
        TextField price = new TextField(edit ? dec(row.get("price")).stripTrailingZeros().toPlainString() : "");
        TextArea notes = new TextArea(edit ? str(row.get("notes")) : "");
        notes.setPrefRowCount(3);
        for (TextInputControl t : List.of(adults, children, price, notes)) t.getStyleClass().add("field");
        boolean[] manual = {edit};
        price.setOnKeyTyped(e -> manual[0] = true);

        Label availMsg = new Label();
        availMsg.setWrapText(true);
        VBox avail = new VBox(availMsg);
        avail.getStyleClass().add("avail-box");
        Object ignore = edit ? row.get("reservation_id") : -1;
        boolean[] free = {false};
        Runnable check = () -> {
            Item rm = room.getValue();
            LocalDate a = dIn.getValue(), b = dOut.getValue();
            avail.getStyleClass().removeAll("avail-ok", "avail-bad");
            free[0] = false;
            if (rm == null || a == null || b == null) {
                availMsg.setText(tr("Select room and dates to check availability.", "اختر الغرفة والتواريخ للتحقق من التوفر."));
                return;
            }
            if (!b.isAfter(a)) {
                availMsg.setText(tr("Check-out must follow check-in.", "يجب أن يكون تاريخ المغادرة بعد الوصول."));
                avail.getStyleClass().add("avail-bad");
                return;
            }
            long nights = ChronoUnit.DAYS.between(a, b);
            if (!manual[0]) price.setText(dec(rm.data()).multiply(BigDecimal.valueOf(nights)).stripTrailingZeros().toPlainString());
            try {
                List<Map<String, Object>> c = Dao.query("SELECT reservation_id FROM reservations WHERE room_id = ? AND status <> 'Cancelled' "
                    + "AND check_in_date < ? AND check_out_date > ? AND reservation_id <> ? LIMIT 1", rm.id(), b, a, ignore);
                if (c.isEmpty()) {
                    availMsg.setText(tr("Room available — dates are valid\n", "الغرفة متاحة — التواريخ صحيحة\n")
                        + tr("Room " + rm.label().split(" ")[0] + " is available for " + I18n.range(a, b) + ". No conflict with another reservation.",
                             "الغرفة " + rm.label().split(" ")[0] + " متاحة " + I18n.range(a, b) + ". لا يوجد تعارض مع حجز آخر."));
                    avail.getStyleClass().add("avail-ok");
                    free[0] = true;
                } else {
                    availMsg.setText(tr("This room is already booked for part of these dates (", "هذه الغرفة محجوزة في جزء من هذه التواريخ (")
                        + "GS-" + (1000 + num(c.get(0).get("reservation_id"))) + ").");
                    avail.getStyleClass().add("avail-bad");
                }
            } catch (Exception ex) {
                availMsg.setText(dbError(ex));
            }
        };
        room.valueProperty().addListener((o, a, b) -> check.run());
        dIn.valueProperty().addListener((o, a, b) -> check.run());
        dOut.valueProperty().addListener((o, a, b) -> check.run());

        Label err = lbl("", "error-label");
        GridPane g = grid();
        add(g, field(tr("Guest Selection", "اختيار النزيل"), guest, true), 0, 0, 1);
        add(g, field(tr("Room Selection", "اختيار الغرفة"), room, true), 1, 0, 1);
        add(g, field(tr("Check-in Date", "تاريخ الوصول"), dIn, true), 0, 1, 1);
        add(g, field(tr("Check-out Date", "تاريخ المغادرة"), dOut, true), 1, 1, 1);
        add(g, field(tr("Number of Adults", "عدد البالغين"), adults, true), 0, 2, 1);
        add(g, field(tr("Number of Children", "عدد الأطفال"), children, false), 1, 2, 1);
        add(g, field(tr("Reservation Date", "تاريخ الحجز"), dRes, true), 0, 3, 1);
        add(g, field(tr("Reservation Status", "حالة الحجز"), st, true), 1, 3, 1);
        add(g, field(tr("Price (EGP)", "السعر (جنيه)"), price, true), 0, 4, 1);
        add(g, field(tr("Special Requests / Notes", "طلبات خاصة / ملاحظات"), notes, false), 0, 5, 2);
        add(g, avail, 0, 6, 2);
        add(g, err, 0, 7, 2);
        check.run();

        Object[] out = new Object[10];
        boolean ok = form(edit ? tr("Edit Reservation", "تعديل الحجز") : tr("Add New Reservation", "إضافة حجز جديد"),
            edit ? code(row) + " · " + row.get("full_name") : tr("Fill in the booking details", "أدخل بيانات الحجز"),
            g, tr("Save Reservation", "حفظ الحجز"), "btn-navy", () -> {
                try {
                    if (guest.getValue() == null || room.getValue() == null || dIn.getValue() == null || dOut.getValue() == null)
                        throw new IllegalArgumentException(tr("Please fill in guest, room and dates.", "من فضلك أدخل النزيل والغرفة والتواريخ."));
                    if (!dOut.getValue().isAfter(dIn.getValue()))
                        throw new IllegalArgumentException(tr("Check-out must follow check-in.", "يجب أن يكون تاريخ المغادرة بعد الوصول."));
                    int ad = Integer.parseInt(adults.getText().trim());
                    int ch = children.getText().isBlank() ? 0 : Integer.parseInt(children.getText().trim());
                    if (ad < 1) throw new IllegalArgumentException(tr("At least one adult is required.", "مطلوب بالغ واحد على الأقل."));
                    BigDecimal pr = new BigDecimal(price.getText().trim());
                    if (!free[0]) throw new IllegalArgumentException(tr("This room is not available for the selected dates.", "هذه الغرفة غير متاحة في التواريخ المحددة."));
                    out[0] = guest.getValue().id(); out[1] = room.getValue().id(); out[2] = dIn.getValue(); out[3] = dOut.getValue();
                    out[4] = ad; out[5] = ch; out[6] = dRes.getValue() == null ? LocalDate.now() : dRes.getValue();
                    out[7] = st.getValue(); out[8] = pr; out[9] = notes.getText().trim();
                    return true;
                } catch (NumberFormatException ex) {
                    err.setText(tr("Please enter valid numbers.", "من فضلك أدخل أرقامًا صحيحة."));
                } catch (IllegalArgumentException ex) {
                    err.setText(ex.getMessage());
                }
                return false;
            });
        if (!ok) return;
        Object id = edit ? row.get("reservation_id") : null;
        async(() -> {
            if (edit) {
                return Dao.update("UPDATE reservations SET guest_id=?, room_id=?, check_in_date=?, check_out_date=?, adults=?, children=?, "
                    + "reservation_date=?, status=?, price=?, notes=? WHERE reservation_id=?",
                    out[0], out[1], out[2], out[3], out[4], out[5], out[6], out[7], out[8], out[9], id);
            }
            return Dao.update("INSERT INTO reservations (guest_id, room_id, check_in_date, check_out_date, adults, children, reservation_date, "
                + "status, price, notes) VALUES (?,?,?,?,?,?,?,?,?,?)", out);
        }, n -> {
            toast(edit ? tr("Reservation updated.", "تم تحديث الحجز.") : tr("Reservation added.", "تمت إضافة الحجز."), false);
            load();
        }, e -> toast(dbError(e), true));
    }
}
