package com.grandstay.reports;

import com.grandstay.db.Dao;
import com.grandstay.ui.Anim;
import com.grandstay.ui.I18n;
import com.grandstay.ui.Icons;
import com.grandstay.ui.Ui;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.chart.*;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

import static com.grandstay.ui.I18n.tr;

/**
 * Reports & Analytics (live data, EGP): KPI cards, revenue trend, revenue by source, room occupancy,
 * reservations / housekeeping / maintenance by status. Refreshes itself when the data changes on any device.
 */
public class ReportsView extends VBox {

    private record Report(Map<String, Long> rooms, Map<String, Long> reservations, Map<String, Long> housekeeping,
                          Map<String, Long> maintenance, Map<LocalDate, BigDecimal> daily, Map<String, BigDecimal> bySource,
                          long guests, long roomCount, long activeReservations, long lowStock,
                          BigDecimal paid, BigDecimal unpaid, BigDecimal refunded) { }

    private final HBox cards = new HBox(16);
    private final HBox cards2 = new HBox(16);
    private final PieChart rooms = new PieChart();
    private final BarChart<String, Number> reservations = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final LineChart<String, Number> revenue = new LineChart<>(new CategoryAxis(), new NumberAxis());
    private final BarChart<String, Number> sources = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final BarChart<String, Number> hk = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final BarChart<String, Number> mt = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final Label message = new Label();

    public ReportsView(ResourceBundle rb, Runnable onBack) {
        setSpacing(22);
        setPadding(new Insets(24, 36, 36, 36));

        rooms.setTitle(tr("Room occupancy by status", "إشغال الغرف حسب الحالة"));
        rooms.setLegendSide(Side.BOTTOM);
        rooms.setLabelsVisible(false);
        revenue.setTitle(tr("Paid revenue, last 14 days (EGP)", "الإيرادات المدفوعة آخر 14 يومًا (جنيه)"));
        revenue.setLegendVisible(false);
        revenue.setCreateSymbols(true);
        sources.setTitle(tr("Revenue by source (EGP)", "الإيرادات حسب المصدر (جنيه)"));
        reservations.setTitle(tr("Reservations by status", "الحجوزات حسب الحالة"));
        hk.setTitle(tr("Housekeeping tasks", "مهام التدبير المنزلي"));
        mt.setTitle(tr("Maintenance requests", "طلبات الصيانة"));
        for (BarChart<String, Number> b : List.of(sources, reservations, hk, mt)) b.setLegendVisible(false);
        for (XYChart<?, ?> c : List.of(revenue, sources, reservations, hk, mt)) { c.setAnimated(false); c.setHorizontalGridLinesVisible(true); c.setVerticalGridLinesVisible(false); }
        rooms.setAnimated(false);

        HBox r1 = new HBox(16, chartBox(revenue), chartBox(rooms));
        HBox r2 = new HBox(16, chartBox(sources), chartBox(reservations));
        HBox r3 = new HBox(16, chartBox(hk), chartBox(mt));
        message.getStyleClass().add("muted");

        getChildren().addAll(Ui.pageHeader(rb.getString("dept.rep.name"),
            tr("Live numbers for the whole hotel. Updates by itself when anyone changes data.",
               "أرقام مباشرة للفندق كله. تتحدث تلقائيًا عندما يغيّر أي شخص البيانات."),
            Ui.button(Icons.UNDO, tr("Refresh", "تحديث"), "btn-outline", this::load)), cards, cards2, r1, r2, r3, message);
        Anim.fadeUp(this, 0);
        load();
        Ui.autoRefresh(this, ReportsView::fingerprint, this::load, 8);
    }

    private static VBox chartBox(Region chart) {
        chart.setPrefHeight(330);
        chart.setMinWidth(0);
        VBox b = new VBox(chart);
        b.getStyleClass().add("box-pad");
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setPrefWidth(10);
        return b;
    }

    /** Cheap change detector for the live refresh. */
    private static Object fingerprint() throws SQLException {
        return Dao.queryRows("SELECT (SELECT COUNT(*) FROM guests), (SELECT COUNT(*) FROM rooms), "
            + "(SELECT GROUP_CONCAT(status ORDER BY room_id) FROM rooms), (SELECT COUNT(*) FROM reservations), "
            + "(SELECT GROUP_CONCAT(status ORDER BY reservation_id) FROM reservations), "
            + "(SELECT COALESCE(SUM(amount),0) FROM invoices), (SELECT GROUP_CONCAT(status ORDER BY invoice_id) FROM invoices), "
            + "(SELECT COUNT(*) FROM restaurant_orders), (SELECT COALESCE(SUM(price),0) FROM restaurant_orders), "
            + "(SELECT COUNT(*) FROM tourism_bookings), (SELECT GROUP_CONCAT(status ORDER BY booking_id) FROM tourism_bookings), "
            + "(SELECT GROUP_CONCAT(status ORDER BY task_id) FROM housekeeping_tasks), "
            + "(SELECT GROUP_CONCAT(status ORDER BY request_id) FROM maintenance_requests), "
            + "(SELECT COALESCE(SUM(quantity),0) FROM inventory_items)")
            .stream().map(r -> Arrays.toString(r)).toList();
    }

    private void load() {
        Ui.async(ReportsView::query, this::show, e -> {
            message.setText(Ui.dbError(e));
            message.setStyle("-fx-text-fill: #D9534F; -fx-font-weight: bold;");
        });
    }

    private static Report query() throws SQLException {
        Map<LocalDate, BigDecimal> daily = new TreeMap<>();
        LocalDate today = LocalDate.now();
        for (int i = 13; i >= 0; i--) daily.put(today.minusDays(i), BigDecimal.ZERO);
        for (Object[] r : Dao.queryRows("SELECT issue_date, SUM(amount) FROM invoices WHERE status = 'Paid' "
                + "AND issue_date >= DATE_SUB(CURDATE(), INTERVAL 13 DAY) GROUP BY issue_date")) {
            daily.put(Ui.date(r[0]), Ui.dec(r[1]));
        }
        Map<String, BigDecimal> src = new LinkedHashMap<>();
        src.put(tr("Rooms & invoices", "الغرف والفواتير"), Ui.dec(Dao.scalar("SELECT COALESCE(SUM(amount),0) FROM invoices WHERE status = 'Paid'")));
        src.put(tr("Restaurant", "المطعم"), Ui.dec(Dao.scalar("SELECT COALESCE(SUM(price),0) FROM restaurant_orders WHERE status IN ('Served','Paid')")));
        src.put(tr("Tourism", "السياحة"), Ui.dec(Dao.scalar("SELECT COALESCE(SUM(price),0) FROM tourism_bookings WHERE status IN ('Booked','Completed')")));
        return new Report(group("rooms"), group("reservations"), group("housekeeping_tasks"), group("maintenance_requests", "priority"),
            daily, src,
            Dao.count("SELECT COUNT(*) FROM guests"), Dao.count("SELECT COUNT(*) FROM rooms"),
            Dao.count("SELECT COUNT(*) FROM reservations WHERE status IN ('Pending','Confirmed','Checked-in')"),
            Dao.count("SELECT COUNT(*) FROM inventory_items WHERE quantity <= min_quantity"),
            Ui.dec(Dao.scalar("SELECT COALESCE(SUM(amount),0) FROM invoices WHERE status = 'Paid'")),
            Ui.dec(Dao.scalar("SELECT COALESCE(SUM(amount),0) FROM invoices WHERE status = 'Unpaid'")),
            Ui.dec(Dao.scalar("SELECT COALESCE(SUM(amount),0) FROM invoices WHERE status = 'Refunded'")));
    }

    private static Map<String, Long> group(String table) throws SQLException { return group(table, "status"); }

    private static Map<String, Long> group(String table, String col) throws SQLException {
        Map<String, Long> m = new LinkedHashMap<>();
        for (Object[] r : Dao.queryRows("SELECT " + col + ", COUNT(*) FROM " + table + " GROUP BY " + col)) {
            m.put(String.valueOf(r[0]), ((Number) r[1]).longValue());
        }
        return m;
    }

    private void show(Report r) {
        message.setText("");
        long occupied = r.rooms().getOrDefault("Occupied", 0L);
        long pct = r.roomCount() == 0 ? 0 : Math.round(occupied * 100.0 / r.roomCount());
        cards.getChildren().setAll(
            Ui.statCard(tr("Total paid", "إجمالي المدفوع"), I18n.money(r.paid()), tr("collected invoices", "فواتير محصّلة"), Icons.WALLET, true),
            Ui.statCard(tr("Unpaid", "غير مدفوع"), I18n.money(r.unpaid()), tr("outstanding", "مستحق"), Icons.CLOCK, false),
            Ui.statCard(tr("Refunded", "مسترد"), I18n.money(r.refunded()), tr("returned to guests", "مُرجع للنزلاء"), Icons.UNDO, false),
            Ui.statCard(tr("Occupancy", "نسبة الإشغال"), pct + "%", occupied + " / " + r.roomCount() + " " + tr("rooms", "غرفة"), Icons.KEY, false));
        cards2.getChildren().setAll(
            Ui.statCard(tr("Guests", "النزلاء"), String.valueOf(r.guests()), "", Icons.GUEST, false),
            Ui.statCard(tr("Active reservations", "الحجوزات النشطة"), String.valueOf(r.activeReservations()), "", Icons.CAL, false),
            Ui.statCard(tr("Low-stock items", "أصناف مخزون منخفض"), String.valueOf(r.lowStock()), "", Icons.BELL, false),
            Ui.statCard(tr("Rooms", "الغرف"), String.valueOf(r.roomCount()), "", Icons.KEY, false));

        rooms.setData(FXCollections.observableArrayList(r.rooms().entrySet().stream()
            .map(e -> new PieChart.Data(I18n.val(e.getKey()) + " (" + e.getValue() + ")", e.getValue())).toList()));

        XYChart.Series<String, Number> line = new XYChart.Series<>();
        r.daily().forEach((d, v) -> line.getData().add(new XYChart.Data<>(String.format("%02d/%02d", d.getDayOfMonth(), d.getMonthValue()), v)));
        revenue.getData().setAll(List.of(line));

        XYChart.Series<String, Number> s = new XYChart.Series<>();
        r.bySource().forEach((k, v) -> s.getData().add(new XYChart.Data<>(k, v)));
        sources.getData().setAll(List.of(s));
        fill(reservations, r.reservations());
        fill(hk, r.housekeeping());
        fill(mt, r.maintenance());
    }

    private static void fill(BarChart<String, Number> chart, Map<String, Long> m) {
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        m.forEach((k, v) -> s.getData().add(new XYChart.Data<>(I18n.val(k), v)));
        chart.getData().setAll(List.of(s));
    }
}
