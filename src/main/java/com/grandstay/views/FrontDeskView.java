package com.grandstay.views;

import com.grandstay.db.Dao;
import com.grandstay.service.Session;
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
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.grandstay.ui.I18n.tr;
import static com.grandstay.ui.Ui.*;

/**
 * Check-in / Check-out module: overview, arrivals, departures, guest check-in (3 steps) and the "complete" page.
 * Arrivals = reservations whose check-in date is today. Check-in marks the reservation "Checked-in" and the room "Occupied".
 */
public class FrontDeskView extends VBox {
    private static final String BASE = "SELECT r.*, g.full_name, g.email, g.phone, g.nationality, g.id_type, g.id_number, "
        + "rm.room_number, rm.type AS room_type, rm.price_per_night, rm.status AS room_status, rm.floor AS room_floor "
        + "FROM reservations r JOIN guests g ON g.guest_id = r.guest_id JOIN rooms rm ON rm.room_id = r.room_id ";
    private static final String ARR_SQL = BASE
        + "WHERE r.check_in_date = CURDATE() AND r.status IN ('Confirmed','Pending','Checked-in') ORDER BY r.eta, r.reservation_id";
    private static final String DEP_SQL = BASE
        + "WHERE (r.status = 'Checked-in' AND r.check_out_date <= CURDATE()) OR (r.status = 'Checked-out' AND r.check_out_date = CURDATE()) "
        + "ORDER BY r.reservation_id";

    private Runnable current;

    public FrontDeskView() {
        setSpacing(22);
        setPadding(new Insets(24, 36, 36, 36));
        showOverview();
    }

    private void page(Runnable reload, Node... nodes) {
        current = reload;
        getChildren().setAll(nodes);
        Anim.fadeUp(this, 0);
    }

    static String code(Map<String, Object> r) { return "GS-" + (1000 + num(r.get("reservation_id"))); }

    static String arrStatus(Map<String, Object> r) {
        if ("Checked-in".equals(r.get("status"))) return "checked";
        if (!"Available".equals(r.get("room_status"))) return "notready";
        if (dec(r.get("deposit")).signum() <= 0) return "deposit";
        return "ready";
    }

    private static long nights(Map<String, Object> r) {
        return Math.max(0, ChronoUnit.DAYS.between(date(r.get("check_in_date")), date(r.get("check_out_date"))));
    }

    private static BigDecimal balance(Map<String, Object> r) {
        return dec(r.get("price")).subtract(dec(r.get("deposit"))).max(BigDecimal.ZERO);
    }

    private static Node labelled(String k, String v) { return new VBox(3, lbl(k, "cell-small"), lbl(v, "cell-main")); }

    private void reload() { if (current != null) current.run(); }

    // ================= overview =================
    private record Pair(List<Map<String, Object>> arr, List<Map<String, Object>> dep, long inHouse, long ready) { }

    private void showOverview() {
        async(() -> new Pair(Dao.query(ARR_SQL), Dao.query(DEP_SQL),
                Dao.count("SELECT COUNT(*) FROM reservations WHERE status = 'Checked-in'"),
                Dao.count("SELECT COUNT(*) FROM rooms WHERE status = 'Available'")),
            this::buildOverview, e -> toast(dbError(e), true));
    }

    private void buildOverview(Pair d) {
        List<Map<String, Object>> arr = d.arr(), dep = d.dep();
        long checked = arr.stream().filter(r -> "checked".equals(arrStatus(r))).count();
        long out = dep.stream().filter(r -> "Checked-out".equals(r.get("status"))).count();
        long notReady = arr.stream().filter(r -> "notready".equals(arrStatus(r))).count();
        long deposit = arr.stream().filter(r -> "deposit".equals(arrStatus(r))).count();
        Map<String, Object> firstReady = arr.stream().filter(r -> "ready".equals(arrStatus(r))).findFirst().orElse(null);

        Button toDep = button(Icons.EXIT, tr("View departures", "عرض المغادرات"), "btn-outline", this::showDepartures);
        Button guestIn = button(Icons.EXIT, tr("Guest check-in", "تسجيل دخول نزيل"), "btn-navy", () -> {
            if (firstReady == null) toast(tr("No arrival is ready for check-in.", "لا يوجد وصول جاهز للتسجيل."), true);
            else showCheckIn(firstReady);
        });
        HBox stats = new HBox(16,
            statCard(tr("Expected arrivals", "الوصول المتوقع"), String.valueOf(arr.size()),
                tr(checked + " checked in · " + (arr.size() - checked) + " remaining", checked + " سُجّل · " + (arr.size() - checked) + " متبقي"), Icons.EXIT, false),
            statCard(tr("Expected departures", "المغادرة المتوقعة"), String.valueOf(dep.size()),
                tr(out + " checked out · " + (dep.size() - out) + " remaining", out + " غادر · " + (dep.size() - out) + " متبقي"), Icons.LOGOUT, false),
            statCard(tr("In-house guests", "النزلاء داخل الفندق"), String.valueOf(d.inHouse()), "", Icons.GUEST, false),
            statCard(tr("Rooms ready", "الغرف الجاهزة"), String.valueOf(d.ready()),
                tr(notReady + " arrivals awaiting housekeeping", notReady + " وصول بانتظار التنظيف"), Icons.CHECK, false));

        ProgressBar pa = new ProgressBar(arr.isEmpty() ? 0 : (double) checked / arr.size());
        ProgressBar pd = new ProgressBar(dep.isEmpty() ? 0 : (double) out / dep.size());
        pa.getStyleClass().add("bar-gold");
        pd.getStyleClass().add("bar-navy");
        pa.setMaxWidth(Double.MAX_VALUE);
        pd.setMaxWidth(Double.MAX_VALUE);
        VBox a = new VBox(6, kv2(tr("Arrivals", "الوصول"), checked + " / " + arr.size()), pa);
        VBox b = new VBox(6, kv2(tr("Departures", "المغادرة"), out + " / " + dep.size()), pd);
        HBox.setHgrow(a, Priority.ALWAYS);
        HBox.setHgrow(b, Priority.ALWAYS);
        VBox movement = card(tr("Today’s movement", "حركة اليوم"), new HBox(26, a, b),
            lbl(I18n.date(LocalDate.now()) + tr(" · Check-in from 14:00 · Check-out by 11:00", " · تسجيل الدخول من 14:00 · الخروج قبل 11:00"), "muted"));

        Hyperlink review = new Hyperlink(tr("Review arrivals →", "مراجعة الوصولات ←"));
        review.setOnAction(e -> showArrivals());
        VBox attention = card(tr("Front desk attention", "تنبيهات الاستقبال"),
            lbl(tr(notReady + " arrival rooms are not ready", notReady + " غرف وصول غير جاهزة"), "attn"),
            lbl(tr(deposit + " reservation needs a deposit", deposit + " حجز يحتاج وديعة"), "attn"), review);
        HBox mid = new HBox(22, movement, attention);
        HBox.setHgrow(movement, Priority.ALWAYS);
        movement.setMaxWidth(Double.MAX_VALUE);
        attention.setPrefWidth(340);

        List<Map<String, Object>> upcoming = new ArrayList<>();
        for (Map<String, Object> r : arr) if (!"checked".equals(arrStatus(r)) && upcoming.size() < 3) upcoming.add(r);
        HBox head = new HBox(12, lbl(tr("Upcoming arrivals", "الوصولات القادمة"), "card-title"), lbl(tr("Next expected guests", "النزلاء المتوقعون"), "muted"));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        head.getChildren().addAll(sp, button(Icons.NEXT, tr("View all arrivals", "عرض كل الوصولات"), "btn-outline", this::showArrivals));
        head.setAlignment(Pos.CENTER_LEFT);
        head.setPadding(new Insets(16, 22, 8, 22));
        VBox foot = new VBox(lbl(tr((arr.size() - checked) + " guests still expected today", (arr.size() - checked) + " نزلاء متوقعون اليوم"), "muted"));
        foot.getStyleClass().add("table-foot");
        VBox upBox = box(head, arrivalsTable(FXCollections.observableArrayList(upcoming)), foot);

        page(this::showOverview, pageHeader(tr("Check-in / Check-out", "تسجيل الدخول / الخروج"),
            tr("Manage guest arrivals and departures.", "إدارة وصول النزلاء ومغادرتهم."), toDep, guestIn), stats, mid, upBox);
    }

    private static HBox kv2(String k, String v) { return kv(k, v, false); }

    // ================= arrivals =================
    @SuppressWarnings("unchecked")
    private TableView<Map<String, Object>> arrivalsTable(ObservableList<Map<String, Object>> items) {
        TableView<Map<String, Object>> t = new TableView<>(items);
        autoHeight(t, items, 62);
        t.setPlaceholder(new Label(tr("No arrivals found", "لا توجد وصولات")));
        t.getColumns().addAll(
            nodeCol(tr("Guest / Reservation", "النزيل / الحجز"), r -> twoLines(str(r.get("full_name")), code(r))),
            nodeCol(tr("Room", "الغرفة"), r -> twoLines(str(r.get("room_number")), I18n.val(str(r.get("room_type"))))),
            nodeCol(tr("Stay", "الإقامة"), r -> twoLines(I18n.range(date(r.get("check_in_date")), date(r.get("check_out_date"))),
                tr(nights(r) + " nights · " + num(r.get("adults")) + " adults", nights(r) + " ليالٍ · " + num(r.get("adults")) + " بالغ"))),
            textCol(tr("ETA", "وقت الوصول"), r -> str(r.get("eta"))),
            nodeCol(tr("Status", "الحالة"), r -> pill(arrStatus(r))),
            nodeCol(tr("Action", "الإجراء"), r -> {
                String s = arrStatus(r);
                if ("ready".equals(s)) return button(tr("Check in", "تسجيل الدخول"), "btn-navy-sm", () -> showCheckIn(r));
                if ("checked".equals(s)) return lbl("-", "muted");
                return button(tr("View booking", "عرض الحجز"), "btn-outline-sm", () -> viewBooking(r));
            }));
        return t;
    }

    private void showArrivals() {
        async(() -> Dao.query(ARR_SQL), this::buildArrivals, e -> toast(dbError(e), true));
    }

    private void buildArrivals(List<Map<String, Object>> rows) {
        ObservableList<Map<String, Object>> data = FXCollections.observableArrayList(rows);
        FilteredList<Map<String, Object>> filtered = new FilteredList<>(data, r -> true);
        long checked = rows.stream().filter(r -> "checked".equals(arrStatus(r))).count();
        TextField search = new TextField();
        search.setPromptText(tr("Search guest, reservation or room…", "ابحث عن نزيل أو حجز أو غرفة…"));
        search.getStyleClass().add("field");
        ComboBox<String> st = choice(List.of("", "ready", "notready", "deposit", "checked"), "");
        ToggleGroup tg = new ToggleGroup();
        ToggleButton all = tab(tg, tr("All arrivals", "كل الوصولات") + "  " + rows.size(), "all");
        ToggleButton exp = tab(tg, tr("Expected", "متوقعة") + "  " + (rows.size() - checked), "exp");
        ToggleButton chk = tab(tg, tr("Checked in", "تم الدخول") + "  " + checked, "chk");
        all.setSelected(true);
        tg.selectedToggleProperty().addListener((o, a, b) -> { if (b == null) a.setSelected(true); else apply(filtered, search, st, tg); });
        search.textProperty().addListener((o, a, b) -> apply(filtered, search, st, tg));
        st.valueProperty().addListener((o, a, b) -> apply(filtered, search, st, tg));

        Label dateBox = lbl(I18n.date(LocalDate.now()), "field-like");
        dateBox.setGraphic(Icons.of(Icons.CAL, 0.65));
        HBox filters = new HBox(14, field(tr("Search", "بحث"), search, false), field(tr("Date", "التاريخ"), dateBox, false),
            field(tr("Status", "الحالة"), st, false),
            new VBox(lbl(" ", "field-label"), button(tr("Reset", "إعادة ضبط"), "btn-outline", () -> { search.clear(); st.setValue(""); all.setSelected(true); })));
        filters.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(filters.getChildren().get(0), Priority.ALWAYS);
        filters.setPadding(new Insets(16, 22, 16, 22));
        Label foot = lbl("", "muted");
        filtered.addListener((javafx.collections.ListChangeListener<Map<String, Object>>) c -> foot.setText(tr("Showing 1–" + filtered.size() + " of " + filtered.size() + " guests",
            "عرض 1–" + filtered.size() + " من " + filtered.size() + " نزيل")));
        foot.setText(tr("Showing 1–" + rows.size() + " of " + rows.size() + " guests", "عرض 1–" + rows.size() + " من " + rows.size() + " نزيل"));
        VBox footBox = new VBox(foot);
        footBox.getStyleClass().add("table-foot");
        TableView<Map<String, Object>> table = arrivalsTable(FXCollections.observableArrayList());
        table.setItems(filtered);
        autoHeight(table, filtered, 62);

        Button back = button(Icons.BACK, tr("Overview", "نظرة عامة"), "btn-outline", this::showOverview);
        page(this::showArrivals, pageHeader(tr("Arrivals", "الوصولات"), tr("Welcome today’s guests and get every stay off to a smooth start.", "رحّب بنزلاء اليوم وابدأ كل إقامة بسلاسة."),
            back, button(Icons.DOWNLOAD, tr("Export list", "تصدير القائمة"), "btn-outline", () -> toast(tr("Export is not part of this version.", "التصدير ليس جزءًا من هذه النسخة."), false))),
            new HBox(26, all, exp, chk), box(filters, table, footBox),
            lbl(tr("Standard check-in begins at 14:00. Confirm room readiness and verify guest identification before issuing keys.",
                "يبدأ تسجيل الدخول من 14:00. تأكد من جاهزية الغرفة وتحقق من هوية النزيل قبل تسليم المفاتيح."), "muted"));
    }

    private ToggleButton tab(ToggleGroup g, String text, String id) {
        ToggleButton t = new ToggleButton(text);
        t.setToggleGroup(g);
        t.setUserData(id);
        t.getStyleClass().add("tab-btn");
        return t;
    }

    private void apply(FilteredList<Map<String, Object>> f, TextField search, ComboBox<String> st, ToggleGroup tg) {
        String q = search.getText().trim().toLowerCase();
        String tab = tg.getSelectedToggle() == null ? "all" : (String) tg.getSelectedToggle().getUserData();
        f.setPredicate(r -> {
            String s = arrStatus(r);
            if ("exp".equals(tab) && "checked".equals(s)) return false;
            if ("chk".equals(tab) && !"checked".equals(s)) return false;
            if (st.getValue() != null && !st.getValue().isEmpty() && !st.getValue().equals(s)) return false;
            return q.isEmpty() || (str(r.get("full_name")) + code(r) + str(r.get("room_number"))).toLowerCase().contains(q);
        });
    }

    private void viewBooking(Map<String, Object> r) {
        String s = arrStatus(r);
        GridPane g = grid();
        add(g,labelled(tr("Guest", "النزيل"), str(r.get("full_name"))), 0, 0, 1);
        add(g, new VBox(3, lbl(tr("Status", "الحالة"), "cell-small"), pill(s)), 1, 0, 1);
        add(g,labelled(tr("Room", "الغرفة"), r.get("room_number") + " · " + I18n.val(str(r.get("room_type")))), 0, 1, 1);
        add(g,labelled(tr("Stay", "الإقامة"), I18n.range(date(r.get("check_in_date")), date(r.get("check_out_date")))), 1, 1, 1);
        add(g,labelled(tr("Deposit", "الوديعة"), I18n.money(dec(r.get("deposit")))), 0, 2, 1);
        boolean room = "notready".equals(s);
        info(tr("Booking details", "تفاصيل الحجز"), code(r), g,
            room ? tr("Mark room as ready", "تحديد الغرفة كجاهزة") : tr("Record deposit", "تسجيل الوديعة"), () -> {
                Object rid = r.get("room_id"), id = r.get("reservation_id");
                BigDecimal dep = dec(r.get("price")).multiply(new BigDecimal("0.2")).setScale(0, java.math.RoundingMode.HALF_UP);
                async(() -> room ? Dao.update("UPDATE rooms SET status = 'Available' WHERE room_id = ?", rid)
                        : Dao.update("UPDATE reservations SET deposit = ? WHERE reservation_id = ?", dep, id),
                    n -> { toast(room ? tr("Room marked as ready.", "تم تحديد الغرفة كجاهزة.") : tr("Deposit recorded.", "تم تسجيل الوديعة."), false); reload(); },
                    e -> toast(dbError(e), true));
            });
    }

    // ================= departures =================
    private void showDepartures() {
        async(() -> Dao.query(DEP_SQL), this::buildDepartures, e -> toast(dbError(e), true));
    }

    @SuppressWarnings("unchecked")
    private void buildDepartures(List<Map<String, Object>> rows) {
        ObservableList<Map<String, Object>> data = FXCollections.observableArrayList(rows);
        TableView<Map<String, Object>> t = new TableView<>(data);
        autoHeight(t, data, 62);
        t.setPlaceholder(new Label(tr("No departures", "لا توجد مغادرات")));
        t.getColumns().addAll(
            nodeCol(tr("Guest / Reservation", "النزيل / الحجز"), r -> twoLines(str(r.get("full_name")), code(r))),
            nodeCol(tr("Room", "الغرفة"), r -> twoLines(str(r.get("room_number")), I18n.val(str(r.get("room_type"))))),
            textCol(tr("Departure", "المغادرة"), r -> I18n.date(date(r.get("check_out_date"))) + " · 11:00"),
            textCol(tr("Balance", "المتبقي"), r -> "Checked-out".equals(r.get("status")) ? I18n.money(BigDecimal.ZERO) : I18n.money(balance(r))),
            nodeCol(tr("Status", "الحالة"), r -> pill("Checked-out".equals(r.get("status")) ? "out" : "due")),
            nodeCol(tr("Action", "الإجراء"), r -> "Checked-out".equals(r.get("status")) ? lbl("-", "muted")
                : button(tr("Check out", "تسجيل الخروج"), "btn-navy-sm", () -> checkOut(r))));
        VBox foot = new VBox(lbl(tr("Showing 1–" + rows.size() + " of " + rows.size() + " guests", "عرض 1–" + rows.size() + " من " + rows.size() + " نزيل"), "muted"));
        foot.getStyleClass().add("table-foot");
        page(this::showDepartures, pageHeader(tr("Departures", "المغادرات"),
            tr("Settle folios and send guests off with a smooth check-out.", "سوِّ الفواتير وودّع النزلاء بتسجيل خروج سلس."),
            button(Icons.BACK, tr("Overview", "نظرة عامة"), "btn-outline", this::showOverview)), box(t, foot));
    }

    private void checkOut(Map<String, Object> r) {
        GridPane g = grid();
        add(g,labelled(tr("Guest", "النزيل"), str(r.get("full_name"))), 0, 0, 1);
        add(g,labelled(tr("Room", "الغرفة"), str(r.get("room_number"))), 1, 0, 1);
        add(g,labelled(tr("Balance due at check-out", "المتبقي عند الخروج"), I18n.money(balance(r))), 0, 1, 2);
        if (!form(tr("Check out guest", "تسجيل خروج نزيل"), code(r), g, tr("Confirm check-out", "تأكيد تسجيل الخروج"), "btn-navy", null)) return;
        Object id = r.get("reservation_id"), rid = r.get("room_id");
        async(() -> {
            Dao.update("UPDATE reservations SET status = 'Checked-out' WHERE reservation_id = ?", id);
            Dao.update("UPDATE rooms SET status = 'Cleaning' WHERE room_id = ?", rid);
            return Dao.update("UPDATE check_in_out SET check_out_time = NOW() WHERE reservation_id = ? AND check_out_time IS NULL", id);
        }, n -> { toast(tr("Check-out completed successfully.", "تم تسجيل الخروج بنجاح."), false); reload(); }, e -> toast(dbError(e), true));
    }

    // ================= guest check-in (3 steps) =================
    private HBox steps(int done) {
        String[] t = {tr("Reservation & guest", "الحجز والنزيل"), tr("Assign room", "تخصيص الغرفة"), tr("Check-in complete", "اكتمال التسجيل")};
        HBox h = new HBox(22);
        h.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 3; i++) {
            Label n = lbl(done > i ? "✓" : String.valueOf(i + 1), "step-dot");
            if (done > i) n.getStyleClass().add("step-done");
            Label l = lbl(t[i] + (i < 2 ? "  ›" : ""), done > i ? "step-text-done" : "step-text");
            h.getChildren().add(new HBox(8, n, l));
            ((HBox) h.getChildren().get(i)).setAlignment(Pos.CENTER_LEFT);
        }
        h.getStyleClass().add("steps-box");
        return h;
    }

    private void showCheckIn(Map<String, Object> r) {
        async(() -> Dao.query("SELECT room_id, room_number, type FROM rooms WHERE status = 'Available' OR room_id = ? ORDER BY room_number", r.get("room_id")),
            rooms -> buildCheckIn(r, rooms), e -> toast(dbError(e), true));
    }

    private void buildCheckIn(Map<String, Object> r, List<Map<String, Object>> rooms) {
        long n = nights(r);
        BigDecimal rate = dec(r.get("price_per_night")), sub = rate.multiply(BigDecimal.valueOf(n)), tax = sub.multiply(new BigDecimal("0.10")), tot = sub.add(tax);
        BigDecimal dep = dec(r.get("deposit")), remain = tot.subtract(dep).max(BigDecimal.ZERO);

        TextField name = new TextField(str(r.get("full_name")));
        EmailField email = new EmailField(str(r.get("email")));
        TextField phone = new TextField(str(r.get("phone")));
        NationalityField nat = new NationalityField(str(r.get("nationality")));
        ComboBox<String> idType = choice(List.of("Passport", "National ID"), str(r.get("id_type")));
        TextField idNo = new TextField(str(r.get("id_number")));
        for (TextField t : List.of(name, phone, idNo)) t.getStyleClass().add("field");
        ComboBox<Item> room = new ComboBox<>();
        for (Map<String, Object> m : rooms) room.getItems().add(new Item(m.get("room_id"), m.get("room_number") + " · " + I18n.val(str(m.get("type")))));
        room.getItems().stream().filter(i -> num(i.id()) == num(r.get("room_id"))).findFirst().ifPresent(room::setValue);
        room.setMaxWidth(Double.MAX_VALUE);
        room.getStyleClass().add("field-combo");
        TextField occ = new TextField(tr(num(r.get("adults")) + " adults · " + num(r.get("children")) + " children", num(r.get("adults")) + " بالغ · " + num(r.get("children")) + " طفل"));
        occ.setEditable(false);
        occ.getStyleClass().add("field");
        ComboBox<String> keys = new ComboBox<>(FXCollections.observableArrayList("1", "2", "3"));
        keys.setValue("2");
        keys.setMaxWidth(Double.MAX_VALUE);
        keys.getStyleClass().add("field-combo");
        CheckBox verified = new CheckBox(tr("Identity verified · Registration signed · Early check-in approved",
            "تم التحقق من الهوية · توقيع التسجيل · الموافقة على التسجيل المبكر"));
        Label err = lbl("", "error-label");

        GridPane gi = new GridPane();
        gi.setHgap(18);
        gi.setVgap(14);
        for (int i = 0; i < 2; i++) { ColumnConstraints c = new ColumnConstraints(); c.setPercentWidth(50); gi.getColumnConstraints().add(c); }
        add(gi, field(tr("Full name", "الاسم الكامل"), name, true), 0, 0, 1);
        add(gi, field(tr("Email address", "البريد الإلكتروني"), email, true), 1, 0, 1);
        add(gi, field(tr("Phone number", "رقم الهاتف"), phone, true), 0, 1, 1);
        add(gi, field(tr("Nationality", "الجنسية"), nat, true), 1, 1, 1);
        add(gi, field(tr("ID type", "نوع الهوية"), idType, true), 0, 2, 1);
        add(gi, field(tr("Document number", "رقم الوثيقة"), idNo, true), 1, 2, 1);
        GridPane gr = new GridPane();
        gr.setHgap(18);
        for (int i = 0; i < 3; i++) { ColumnConstraints c = new ColumnConstraints(); c.setPercentWidth(33.3); gr.getColumnConstraints().add(c); }
        add(gr, field(tr("Assigned room", "الغرفة المخصصة"), room, true), 0, 0, 1);
        add(gr, field(tr("Occupancy", "الإشغال"), occ, false), 1, 0, 1);
        add(gr, field(tr("Keys to issue", "المفاتيح"), keys, false), 2, 0, 1);
        VBox left = card(tr("Guest information", "بيانات النزيل"), gi, sep(), lbl(tr("Room assignment", "تخصيص الغرفة"), "card-title"), gr, verified, err);

        VBox summary = card(tr("Reservation summary", "ملخص الحجز"), lbl("● " + tr("Confirmed reservation", "حجز مؤكد"), "ok-text"),
            kv(tr("Check-in", "الوصول"), I18n.date(date(r.get("check_in_date"))), false), kv(tr("Check-out", "المغادرة"), I18n.date(date(r.get("check_out_date"))), false),
            kv(tr("Length of stay", "مدة الإقامة"), tr(n + " nights", n + " ليالٍ"), false), kv(tr("Room type", "نوع الغرفة"), I18n.val(str(r.get("room_type"))), false), sep(),
            kv(tr("Room · " + n + " × " + I18n.money(rate), "الغرفة · " + n + " × " + I18n.money(rate)), I18n.money(sub), false),
            kv(tr("Tax · 10%", "الضريبة · 10%"), I18n.money(tax), false), kv(tr("Stay total", "إجمالي الإقامة"), I18n.money(tot), true));
        Label ship = lbl(tr("No payment required at check-in. Incidentals will be added to the guest folio.", "لا يلزم دفع عند التسجيل. ستُضاف المصروفات الإضافية إلى فاتورة النزيل."), "muted");
        ship.setWrapText(true);
        VBox deposit = card(tr("Deposit & payment", "الوديعة والدفع"), kv(tr("Deposit paid", "الوديعة المدفوعة"), I18n.money(dep), false),
            kv(tr("Remaining at check-out", "المتبقي عند الخروج"), I18n.money(remain), true), ship);
        VBox right = new VBox(22, summary, deposit);
        right.setPrefWidth(380);
        HBox cols = new HBox(22, left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        left.setMaxWidth(Double.MAX_VALUE);

        Button complete = button(Icons.CHECK, tr("Complete check-in", "إتمام تسجيل الدخول"), "btn-navy", () -> {
            err.setText("");
            if (name.getText().isBlank()) { err.setText(tr("Required: Full name", "مطلوب: الاسم الكامل")); return; }
            if (!email.isValid()) { err.setText(tr("Please enter a valid email.", "من فضلك أدخل بريدًا إلكترونيًا صحيحًا.")); return; }
            if (phone.getText().isBlank()) { err.setText(tr("Required: Phone number", "مطلوب: رقم الهاتف")); return; }
            if (nat.getCode() == null) { err.setText(tr("Choose a nationality from the list.", "اختر الجنسية من القائمة.")); return; }
            if (idNo.getText().isBlank()) { err.setText(tr("Required: Document number", "مطلوب: رقم الوثيقة")); return; }
            if (room.getValue() == null) { err.setText(tr("Choose a room.", "اختر غرفة.")); return; }
            if (!verified.isSelected()) { err.setText(tr("Please confirm identity verification and registration.", "من فضلك أكّد التحقق من الهوية والتسجيل.")); return; }
            Object gid = r.get("guest_id"), rid = room.getValue().id(), id = r.get("reservation_id");
            Object[] gv = {name.getText().trim(), email.getEmail(), phone.getText().trim(), nat.getCode(), idType.getValue(), idNo.getText().trim(), gid};
            async(() -> {
                Dao.update("UPDATE guests SET full_name=?, email=?, phone=?, nationality=?, id_type=?, id_number=? WHERE guest_id=?", gv);
                Dao.update("UPDATE reservations SET room_id=?, status='Checked-in' WHERE reservation_id=?", rid, id);
                Dao.update("UPDATE rooms SET status='Occupied' WHERE room_id=?", rid);
                Dao.update("INSERT INTO check_in_out (reservation_id, check_in_time) VALUES (?, NOW())", id);
                return Dao.query(BASE + "WHERE r.reservation_id = ?", id).get(0);
            }, row -> showDone(row, Integer.parseInt(keys.getValue()), tot, dep, remain), e -> toast(dbError(e), true));
        });
        Label foot = lbl(tr("Room " + r.get("room_number") + " will be marked occupied once check-in is completed.",
            "ستُحدَّد الغرفة " + r.get("room_number") + " كمشغولة بعد إتمام التسجيل."), "muted");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox bottom = new HBox(10, foot, sp, button(tr("Cancel", "إلغاء"), "btn-outline", this::showArrivals), complete);
        bottom.setAlignment(Pos.CENTER_LEFT);

        page(() -> showCheckIn(r), pageHeader(tr("Guest check-in", "تسجيل دخول نزيل"), code(r) + " · " + r.get("full_name"),
            button(Icons.BACK, tr("Back to arrivals", "العودة للوصولات"), "btn-outline", this::showArrivals)), steps(2), cols, bottom);
    }

    private void showDone(Map<String, Object> r, int keys, BigDecimal tot, BigDecimal dep, BigDecimal remain) {
        long n = nights(r);
        Label welcome = lbl(tr("Welcome to GrandStay, ", "مرحبًا بك في جراند ستاي، ") + str(r.get("full_name")).split(" ")[0] + ".", "done-title");
        VBox titleBox = new VBox(4, welcome, lbl(tr("Reservation ", "الحجز ") + code(r) + tr(" · Checked in on ", " · تم التسجيل في ") + I18n.date(LocalDate.now()) + " " + LocalTime.now().withSecond(0).withNano(0), "muted"));
        StackPane tick = new StackPane(Icons.of(Icons.CHECK, 1.2));
        tick.getStyleClass().add("done-tick");
        tick.setMinSize(52, 52);
        tick.setMaxSize(52, 52);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox top = new HBox(14, tick, titleBox, sp, pill("checked"));
        top.setAlignment(Pos.CENTER_LEFT);

        Label roomNo = lbl(str(r.get("room_number")), "room-big");
        VBox roomCol = new VBox(4, lbl(tr("ASSIGNED ROOM", "الغرفة المخصصة"), "cell-small"), new HBox(10, roomNo, Icons.of(Icons.KEY, 1.2)),
            lbl(I18n.val(str(r.get("room_type"))) + " · " + tr("Floor ", "الطابق ") + r.get("room_floor"), "cell-main"), pill("Occupied"));
        VBox guestCol = new VBox(6, lbl(tr("GUEST DETAILS", "بيانات النزيل"), "cell-small"), lbl(str(r.get("full_name")), "done-name"),
            lbl(str(r.get("email")), "muted"), lbl(str(r.get("phone")), "cell-main"),
            lbl(tr(num(r.get("adults")) + " adults · Identity verified", num(r.get("adults")) + " بالغ · تم التحقق من الهوية"), "muted"));
        VBox stayCol = new VBox(4, lbl(tr("STAY DETAILS", "تفاصيل الإقامة"), "cell-small"),
            kv(tr("Arrival", "الوصول"), I18n.date(date(r.get("check_in_date"))), false), kv(tr("Departure", "المغادرة"), I18n.date(date(r.get("check_out_date"))), false),
            kv(tr("Duration", "المدة"), tr(n + " nights", n + " ليالٍ"), false), kv(tr("Check-out by", "الخروج قبل"), "11:00", false));
        HBox info3 = new HBox(40, roomCol, guestCol, stayCol);
        HBox.setHgrow(stayCol, Priority.ALWAYS);

        HBox money = new HBox(60,
            new VBox(4, lbl(tr("Stay total, including 10% tax", "إجمالي الإقامة شاملًا ضريبة 10%"), "cell-small"), lbl(I18n.money(tot), "money-big")),
            new VBox(4, lbl(tr("Deposit received", "الوديعة المستلمة"), "cell-small"), lbl(I18n.money(dep), "money-big")),
            new VBox(4, lbl(tr("Remaining at check-out, before incidentals", "المتبقي عند الخروج قبل المصروفات"), "cell-small"), lbl(I18n.money(remain), "money-big")));
        Label note = lbl(tr("Room " + r.get("room_number") + " is now occupied. The guest folio is open and " + keys + " key cards are ready to issue.",
            "الغرفة " + r.get("room_number") + " مشغولة الآن. فاتورة النزيل مفتوحة و" + keys + " مفاتيح جاهزة للتسليم."), "note-box");
        note.setMaxWidth(Double.MAX_VALUE);

        Label by = lbl(tr("Processed by ", "تمت المعالجة بواسطة ") + Session.get().displayName(I18n.isArabic()), "muted");
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        VBox doneBox = new VBox(18, top, sep(), info3, sep(), money, note,
            new HBox(10, by, sp2, button(Icons.PRINT, tr("Print registration", "طباعة التسجيل"), "btn-outline", () -> toast(tr("Registration sent to printer (demo).", "تم إرسال التسجيل للطباعة (تجريبي)."), false)),
                button(tr("View guest folio", "عرض فاتورة النزيل"), "btn-outline", () -> toast(tr("Guest folio opened (demo).", "تم فتح فاتورة النزيل (تجريبي)."), false)),
                button(Icons.NEXT, tr("Back to arrivals", "العودة للوصولات"), "btn-navy", this::showArrivals)));
        doneBox.getStyleClass().add("box-pad");
        page(this::showOverview, pageHeader(tr("Check-in complete", "اكتمل تسجيل الدخول"),
            tr("The guest is registered and the room is ready for their stay.", "تم تسجيل النزيل والغرفة جاهزة لإقامته."),
            button(Icons.BACK, tr("Overview", "نظرة عامة"), "btn-outline", this::showOverview)), steps(3), doneBox);
    }
}
